package dev.sinisterra.reproductoroffline.ui

import android.app.Application
import android.content.ComponentName
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import dev.sinisterra.reproductoroffline.MusicApplication
import dev.sinisterra.reproductoroffline.data.Track
import dev.sinisterra.reproductoroffline.data.TrackSort
import dev.sinisterra.reproductoroffline.data.local.FavoriteEntity
import dev.sinisterra.reproductoroffline.data.local.HistoryEntity
import dev.sinisterra.reproductoroffline.data.local.PlaylistEntity
import dev.sinisterra.reproductoroffline.data.local.PlaylistTrackEntity
import dev.sinisterra.reproductoroffline.data.sortTracks
import dev.sinisterra.reproductoroffline.playback.MusicPlaybackService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlaybackState(
    val currentUri: String? = null,
    val title: String = "",
    val artist: String = "",
    val durationMs: Long = 0,
    val positionMs: Long = 0,
    val isPlaying: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val error: String? = null,
)

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as MusicApplication).musicRepository
    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks.asStateFlow()
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()
    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError.asStateFlow()
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    private val _sortOrder = MutableStateFlow(TrackSort.TITLE)
    val sortOrder: StateFlow<TrackSort> = _sortOrder.asStateFlow()
    val favorites: StateFlow<List<FavoriteEntity>> =
        repository.favorites.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val playlists: StateFlow<List<PlaylistEntity>> =
        repository.playlists.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val history: StateFlow<List<HistoryEntity>> =
        repository.history.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val _selectedPlaylistId = MutableStateFlow<Long?>(null)
    private val _playlistTracks = MutableStateFlow<List<PlaylistTrackEntity>>(emptyList())
    val playlistTracks: StateFlow<List<PlaylistTrackEntity>> = _playlistTracks.asStateFlow()
    private val _playback = MutableStateFlow(PlaybackState())
    val playback: StateFlow<PlaybackState> = _playback.asStateFlow()
    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    val queue: StateFlow<List<Track>> = _queue.asStateFlow()

    private var controller: MediaController? = null
    private var pendingQueue: Pair<List<Track>, Int>? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var lastRecordedUri: String? = null
    private var observingLibrary = false
    private val libraryObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            scanLibrary()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val playlistTrackFlow = _selectedPlaylistId.flatMapLatest { id ->
        if (id == null) kotlinx.coroutines.flow.flowOf(emptyList())
        else repository.playlistTracks(id)
    }

    init {
        viewModelScope.launch {
            playlistTrackFlow.collect { _playlistTracks.value = it }
        }
        viewModelScope.launch {
            _sortOrder.value = repository.sortPreference()
                ?.let { value -> TrackSort.entries.firstOrNull { it.name == value } }
                ?: TrackSort.TITLE
        }
        connectPlayer()
    }

    fun scanLibrary() {
        if (_isScanning.value) return
        _isScanning.value = true
        _scanError.value = null
        if (!observingLibrary) {
            getApplication<Application>().contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                libraryObserver,
            )
            observingLibrary = true
        }
        viewModelScope.launch {
            try {
                _tracks.value = repository.scanLibrary()
            } catch (_: SecurityException) {
                _scanError.value = "Music access was denied. Allow audio access to scan your library."
            } catch (_: Exception) {
                _scanError.value = "The music library could not be read. Please try again."
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun search(query: String) {
        _searchQuery.value = query
    }

    fun sort(sort: TrackSort) {
        _sortOrder.value = sort
        viewModelScope.launch { repository.saveSortPreference(sort) }
    }

    fun sortedTracks(source: List<Track> = _tracks.value): List<Track> =
        sortTracks(source, _sortOrder.value)

    fun toggleFavorite(track: Track) {
        viewModelScope.launch { repository.toggleFavorite(track) }
    }

    fun isFavorite(track: Track): Boolean =
        favorites.value.any { it.trackUri == track.uri }

    fun createPlaylist(name: String) {
        viewModelScope.launch { repository.createPlaylist(name) }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch { repository.deletePlaylist(id) }
    }

    fun selectPlaylist(id: Long?) {
        _selectedPlaylistId.value = id
    }

    fun addToPlaylist(id: Long, track: Track) {
        viewModelScope.launch { repository.addToPlaylist(id, track) }
    }

    fun removeFromPlaylist(trackUri: String) {
        _selectedPlaylistId.value?.let { id ->
            viewModelScope.launch { repository.removeFromPlaylist(id, trackUri) }
        }
    }

    fun playQueue(queue: List<Track>, startIndex: Int = 0) {
        if (queue.isEmpty()) return
        val safeIndex = startIndex.coerceIn(queue.indices)
        _queue.value = queue
        _playback.value = _playback.value.copy(error = null)
        val activeController = controller
        if (activeController == null) {
            pendingQueue = queue to safeIndex
            return
        }
        activeController.setMediaItems(queue.map(::mediaItem), safeIndex, 0L)
        activeController.prepare()
        activeController.play()
    }

    fun playPlaylist() {
        val availableUris = _tracks.value.associateBy { it.uri }
        val queue = _playlistTracks.value.mapNotNull { availableUris[it.trackUri] }
        playQueue(queue)
    }

    fun togglePlayPause() {
        controller?.let { if (it.isPlaying) it.pause() else it.play() }
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
    }

    fun refreshPosition() {
        controller?.let { player ->
            _playback.value = _playback.value.copy(
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.takeIf { it > 0 } ?: 0L,
            )
        }
    }

    fun skipNext() {
        controller?.seekToNextMediaItem()
    }

    fun skipPrevious() {
        controller?.seekToPreviousMediaItem()
    }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    fun cycleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    override fun onCleared() {
        if (observingLibrary) {
            getApplication<Application>().contentResolver.unregisterContentObserver(libraryObserver)
        }
        controller?.removeListener(playerListener)
        controllerFuture?.let(MediaController::releaseFuture)
        controller = null
        super.onCleared()
    }

    private fun connectPlayer() {
        val context = getApplication<Application>()
        val token = SessionToken(context, ComponentName(context, MusicPlaybackService::class.java))
        controllerFuture = MediaController.Builder(context, token).buildAsync().also { future ->
            future.addListener({
                runCatching { future.get() }.onSuccess { mediaController ->
                    controller = mediaController
                    mediaController.addListener(playerListener)
                    pendingQueue?.let { (queue, index) ->
                        pendingQueue = null
                        playQueue(queue, index)
                    }
                    updatePlayback(mediaController)
                }
            }, context.mainExecutor)
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            updatePlayback(player)
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            _playback.value = _playback.value.copy(
                error = "This audio file could not be played on this device.",
            )
        }
    }

    private fun updatePlayback(player: Player) {
        val metadata = player.mediaMetadata
        val mediaTitle = metadata.title?.toString().orEmpty()
        val currentUri = player.currentMediaItem?.localConfiguration?.uri
        if (currentUri != null && currentUri.toString() != lastRecordedUri) {
            lastRecordedUri = currentUri.toString()
            _tracks.value.firstOrNull { it.uri == currentUri.toString() }?.let { track ->
                viewModelScope.launch { repository.recordPlay(track) }
            }
        }
        _playback.value = PlaybackState(
            currentUri = currentUri?.toString(),
            title = mediaTitle,
            artist = metadata.artist?.toString().orEmpty(),
            durationMs = player.duration.takeIf { it > 0 } ?: 0L,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            isPlaying = player.isPlaying,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            error = if (mediaTitle.isBlank()) null else _playback.value.error,
        )
    }

    private fun mediaItem(track: Track): MediaItem = MediaItem.Builder()
        .setUri(track.uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setAlbumTitle(track.album)
                .setArtworkUri(Uri.parse(track.artworkUri))
                .build(),
        )
        .build()
}
