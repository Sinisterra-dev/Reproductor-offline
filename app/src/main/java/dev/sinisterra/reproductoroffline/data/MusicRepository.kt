package dev.sinisterra.reproductoroffline.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import dev.sinisterra.reproductoroffline.data.local.FavoriteEntity
import dev.sinisterra.reproductoroffline.data.local.HistoryEntity
import dev.sinisterra.reproductoroffline.data.local.MusicDao
import dev.sinisterra.reproductoroffline.data.local.PlaylistEntity
import dev.sinisterra.reproductoroffline.data.local.PlaylistTrackEntity
import dev.sinisterra.reproductoroffline.data.local.UserPreferenceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class MusicRepository(
    private val context: Context,
    private val dao: MusicDao,
) {
    val favorites: Flow<List<FavoriteEntity>> = dao.observeFavorites()
    val playlists: Flow<List<PlaylistEntity>> = dao.observePlaylists()
    val history: Flow<List<HistoryEntity>> = dao.observeHistory()

    suspend fun scanLibrary(): List<Track> = withContext(Dispatchers.IO) {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
        )
        val tracks = mutableListOf<Track>()
        context.contentResolver.query(
            collection,
            projection,
            "${MediaStore.Audio.Media.IS_MUSIC} != 0",
            null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                tracks += Track(
                    id = id,
                    uri = ContentUris.withAppendedId(collection, id).toString(),
                    title = cursor.getString(titleColumn).orEmpty().ifBlank { "Unknown title" },
                    artist = cursor.getString(artistColumn).orEmpty().ifBlank { "Unknown artist" },
                    album = cursor.getString(albumColumn).orEmpty().ifBlank { "Unknown album" },
                    durationMs = cursor.getLong(durationColumn),
                    albumId = cursor.getLong(albumIdColumn),
                    fileType = cursor.getString(nameColumn)
                        .orEmpty()
                        .substringAfterLast('.', "")
                        .uppercase(),
                )
            }
        }
        tracks.distinctBy { it.uri }
    }

    suspend fun toggleFavorite(track: Track) {
        if (dao.isFavorite(track.uri)) {
            dao.removeFavorite(track.uri)
        } else {
            dao.addFavorite(
                FavoriteEntity(
                    trackUri = track.uri,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    durationMs = track.durationMs,
                    albumId = track.albumId,
                ),
            )
        }
    }

    suspend fun createPlaylist(name: String) {
        val cleanName = name.trim()
        if (cleanName.isNotEmpty()) dao.createPlaylist(PlaylistEntity(name = cleanName))
    }

    suspend fun deletePlaylist(id: Long) {
        dao.clearPlaylist(id)
        dao.deletePlaylist(id)
    }

    fun playlistTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>> =
        dao.observePlaylistTracks(playlistId)

    suspend fun addToPlaylist(playlistId: Long, track: Track) {
        dao.addPlaylistTrack(
            PlaylistTrackEntity(
                playlistId = playlistId,
                trackUri = track.uri,
                title = track.title,
                artist = track.artist,
                album = track.album,
                durationMs = track.durationMs,
                albumId = track.albumId,
            ),
        )
    }

    suspend fun removeFromPlaylist(playlistId: Long, trackUri: String) {
        dao.removePlaylistTrack(playlistId, trackUri)
    }

    suspend fun clearPlaylist(playlistId: Long) = dao.clearPlaylist(playlistId)

    suspend fun recordPlay(track: Track) {
        dao.recordPlay(
            HistoryEntity(
                trackUri = track.uri,
                title = track.title,
                artist = track.artist,
                album = track.album,
                durationMs = track.durationMs,
                albumId = track.albumId,
            ),
        )
    }

    suspend fun sortPreference(): String? = dao.getPreference("track_sort")?.value

    suspend fun saveSortPreference(sort: TrackSort) {
        dao.savePreference(UserPreferenceEntity(key = "track_sort", value = sort.name))
    }
}
