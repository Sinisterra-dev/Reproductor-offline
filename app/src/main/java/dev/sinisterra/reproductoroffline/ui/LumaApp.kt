package dev.sinisterra.reproductoroffline.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil3.compose.AsyncImage
import dev.sinisterra.reproductoroffline.data.Track
import dev.sinisterra.reproductoroffline.data.TrackSort
import dev.sinisterra.reproductoroffline.data.local.HistoryEntity
import dev.sinisterra.reproductoroffline.data.local.PlaylistEntity
import dev.sinisterra.reproductoroffline.data.local.PlaylistTrackEntity
import dev.sinisterra.reproductoroffline.ui.theme.LumaTheme
import kotlinx.coroutines.delay

private val Background = Color(0xFF0B0D0C)
private val CardColor = Color(0xFF171B19)
private val Accent = Color(0xFF8EE6C4)
private val RootRoutes = listOf("home", "songs", "albums", "artists", "playlists")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LumaApp(
    viewModel: MusicViewModel,
    hasAudioAccess: Boolean,
    requestAudioAccess: () -> Unit,
    openAppSettings: () -> Unit,
) {
    LumaTheme {
        if (!hasAudioAccess) {
            AccessScreen(requestAudioAccess, openAppSettings)
            return@LumaTheme
        }
        val navController = rememberNavController()
        val backStack by navController.currentBackStackEntryAsState()
        val route = backStack?.destination?.route ?: "home"
        val tracks by viewModel.tracks.collectAsStateWithLifecycle()
        val playlists by viewModel.playlists.collectAsStateWithLifecycle()
        val playback by viewModel.playback.collectAsStateWithLifecycle()
        val scanning by viewModel.isScanning.collectAsStateWithLifecycle()
        val scanError by viewModel.scanError.collectAsStateWithLifecycle()
        val favorites by viewModel.favorites.collectAsStateWithLifecycle()

        Scaffold(
            containerColor = Background,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = if (route == "player") "NOW PLAYING" else "LUMA",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (route == "player") 2.dp.value.sp else 3.dp.value.sp,
                                color = Accent,
                            )
                            if (route != "player") {
                                Text(
                                    "Your music, your space",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        if (route !in RootRoutes) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        } else {
                            Icon(
                                Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = Accent,
                                modifier = Modifier.padding(start = 16.dp),
                            )
                        }
                    },
                    actions = {
                        if (route in RootRoutes) {
                            IconButton(onClick = viewModel::scanLibrary) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Rescan music")
                            }
                            IconButton(onClick = { navController.navigate("search") }) {
                                Icon(Icons.Filled.Search, contentDescription = "Search")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Background),
                )
            },
            bottomBar = {
                Column {
                    if (playback.title.isNotBlank() && route != "player") {
                        MiniPlayer(playback, onClick = { navController.navigate("player") }, viewModel)
                    }
                    if (route in RootRoutes) {
                        NavigationBar(containerColor = Color(0xFF101311)) {
                            val entries = listOf(
                                Triple("home", "Home", Icons.Filled.Home),
                                Triple("songs", "Songs", Icons.Filled.Audiotrack),
                                Triple("albums", "Albums", Icons.Filled.Album),
                                Triple("artists", "Artists", Icons.Filled.LibraryMusic),
                                Triple("playlists", "Lists", Icons.Filled.PlaylistPlay),
                            )
                            entries.forEach { (destination, label, icon) ->
                                NavigationBarItem(
                                    selected = route == destination,
                                    onClick = {
                                        navController.navigate(destination) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                }
            },
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = "home",
                modifier = Modifier.padding(padding),
            ) {
                composable("home") {
                    HomeScreen(
                        tracks = tracks,
                        favoriteUris = favorites.mapTo(mutableSetOf()) { it.trackUri },
                        history = viewModel.history.collectAsStateWithLifecycle().value,
                        scanning = scanning,
                        error = scanError,
                        onRefresh = viewModel::scanLibrary,
                        onNavigate = { navController.navigate(it) },
                        onPlay = viewModel::playQueue,
                        onFavorite = viewModel::toggleFavorite,
                    )
                }
                composable("songs") {
                    SongsScreen(
                        tracks = viewModel.sortedTracks(tracks),
                        sortOrder = viewModel.sortOrder.collectAsStateWithLifecycle().value,
                        playlists = playlists,
                        isFavorite = viewModel::isFavorite,
                        onSort = viewModel::sort,
                        onPlay = viewModel::playQueue,
                        onFavorite = viewModel::toggleFavorite,
                        onAddToPlaylist = viewModel::addToPlaylist,
                    )
                }
                composable("albums") {
                    GroupedMusicScreen(
                        title = "Albums",
                        tracks = tracks,
                        groupBy = { it.album },
                        onPlay = viewModel::playQueue,
                    )
                }
                composable("artists") {
                    GroupedMusicScreen(
                        title = "Artists",
                        tracks = tracks,
                        groupBy = { it.artist },
                        onPlay = viewModel::playQueue,
                    )
                }
                composable("playlists") {
                    PlaylistsScreen(
                        playlists = playlists,
                        onCreate = viewModel::createPlaylist,
                        onDelete = viewModel::deletePlaylist,
                        onOpen = {
                            viewModel.selectPlaylist(it.id)
                            navController.navigate("playlist/${it.id}")
                        },
                    )
                }
                composable("playlist/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                    val id = it.arguments?.getLong("id") ?: return@composable
                    DisposableEffect(id) {
                        viewModel.selectPlaylist(id)
                        onDispose { viewModel.selectPlaylist(null) }
                    }
                    PlaylistDetailScreen(
                        id = id,
                        playlists = playlists,
                        entries = viewModel.playlistTracks.collectAsStateWithLifecycle().value,
                        tracks = tracks,
                        playlistsAvailable = playlists,
                        viewModel = viewModel,
                        onPlay = viewModel::playQueue,
                        onRemove = viewModel::removeFromPlaylist,
                    )
                }
                composable("search") {
                    SearchScreen(
                        tracks = tracks,
                        playlists = playlists,
                        viewModel = viewModel,
                        onPlay = viewModel::playQueue,
                    )
                }
                composable("favorites") {
                    TrackCollectionScreen(
                        title = "Your favorites",
                        tracks = tracks.filter { it.uri in favorites.map { favorite -> favorite.trackUri }.toSet() },
                        playlists = playlists,
                        viewModel = viewModel,
                        onPlay = viewModel::playQueue,
                    )
                }
                composable("player") {
                    NowPlayingScreen(
                        playback = playback,
                        currentTrack = tracks.firstOrNull { it.uri == playback.currentUri },
                        queue = viewModel.queue.collectAsStateWithLifecycle().value,
                        isFavorite = tracks.firstOrNull { it.uri == playback.currentUri }
                            ?.let(viewModel::isFavorite) ?: false,
                        viewModel = viewModel,
                    )
                }
            }
        }
    }
}

@Composable
private fun AccessScreen(requestAccess: () -> Unit, openSettings: () -> Unit) {
    Surface(color = Background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.MusicNote, null, tint = Accent, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(20.dp))
            Text("Your music, on your terms", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text(
                "Luma needs audio access to find and play music stored on this device. Your library stays on your phone.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            TextButton(onClick = requestAccess) { Text("Allow music access", color = Accent) }
            TextButton(onClick = openSettings) { Text("Open app settings") }
        }
    }
}

@Composable
private fun HomeScreen(
    tracks: List<Track>,
    favoriteUris: Set<String>,
    history: List<HistoryEntity>,
    scanning: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onNavigate: (String) -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onFavorite: (Track) -> Unit,
) {
    val byUri = tracks.associateBy { it.uri }
    val recent = history.mapNotNull { byUri[it.trackUri] }.distinctBy { it.uri }.take(5)
    val favorites = tracks.filter { it.uri in favoriteUris }.take(5)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Good music lives here", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "${tracks.size} ${if (tracks.size == 1) "song" else "songs"} on this device",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickCard("All songs", Icons.Filled.Audiotrack, Modifier.weight(1f)) { onNavigate("songs") }
                QuickCard("Favorites", Icons.Filled.Favorite, Modifier.weight(1f)) { onNavigate("favorites") }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickCard("Albums", Icons.Filled.Album, Modifier.weight(1f)) { onNavigate("albums") }
                QuickCard("Artists", Icons.Filled.LibraryMusic, Modifier.weight(1f)) { onNavigate("artists") }
            }
        }
        if (error != null) item { Text(error, color = MaterialTheme.colorScheme.error) }
        if (scanning) item { Text("Scanning your library…", color = Accent) }
        if (tracks.isEmpty() && !scanning && error == null) {
            item {
                EmptyState(
                    title = "No music found yet",
                    detail = "Add audio files to your device, then scan again.",
                    action = "Scan library",
                    onAction = onRefresh,
                )
            }
        }
        item {
            SectionHeading("Recently played", trailing = if (recent.isEmpty()) null else "See all") {
                onNavigate("songs")
            }
        }
        if (recent.isEmpty()) {
            item { Text("Your listening history will appear here.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(recent) { track ->
                TrackRow(track, favoriteUris.contains(track.uri), onClick = {
                    onPlay(recent, recent.indexOf(track))
                }, onFavorite = { onFavorite(track) })
            }
        }
        item {
            SectionHeading("Made yours", trailing = if (favorites.isEmpty()) null else "See all") {
                onNavigate("favorites")
            }
        }
        if (favorites.isEmpty()) {
            item { Text("Tap the heart on any song to keep it close.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(favorites) { track ->
                TrackRow(track, true, onClick = { onPlay(favorites, favorites.indexOf(track)) }, onFavorite = { onFavorite(track) })
            }
        }
    }
}

@Composable
private fun QuickCard(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = CardColor),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = Accent)
            Spacer(Modifier.width(10.dp))
            Text(title, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SongsScreen(
    tracks: List<Track>,
    sortOrder: TrackSort,
    playlists: List<PlaylistEntity>,
    isFavorite: (Track) -> Boolean,
    onSort: (TrackSort) -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onFavorite: (Track) -> Unit,
    onAddToPlaylist: (Long, Track) -> Unit,
) {
    var showSort by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("${tracks.size} tracks", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Box {
                TextButton(onClick = { showSort = true }) {
                    Icon(Icons.Filled.Tune, null)
                    Text(" ${sortOrder.name.lowercase().replaceFirstChar(Char::uppercase)}")
                }
                androidx.compose.material3.DropdownMenu(expanded = showSort, onDismissRequest = { showSort = false }) {
                    TrackSort.entries.forEach { sort ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(sort.name.lowercase().replaceFirstChar(Char::uppercase)) },
                            onClick = { onSort(sort); showSort = false },
                        )
                    }
                }
            }
        }
        TrackList(
            tracks = tracks,
            playlists = playlists,
            isFavorite = isFavorite,
            onPlay = onPlay,
            onFavorite = onFavorite,
            onAddToPlaylist = onAddToPlaylist,
        )
    }
}

@Composable
private fun TrackList(
    tracks: List<Track>,
    playlists: List<PlaylistEntity>,
    isFavorite: (Track) -> Boolean,
    onPlay: (List<Track>, Int) -> Unit,
    onFavorite: (Track) -> Unit,
    onAddToPlaylist: (Long, Track) -> Unit,
    removeFromPlaylist: ((String) -> Unit)? = null,
) {
    if (tracks.isEmpty()) {
        EmptyState("Nothing here", "Music on this device will appear here.")
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        items(tracks, key = { it.uri }) { track ->
            TrackRow(
                track = track,
                favorite = isFavorite(track),
                playlists = playlists,
                onClick = { onPlay(tracks, tracks.indexOf(track)) },
                onFavorite = { onFavorite(track) },
                onAddToPlaylist = { onAddToPlaylist(it, track) },
                onRemove = removeFromPlaylist?.let { { it(track.uri) } },
            )
        }
    }
}

@Composable
private fun TrackRow(
    track: Track,
    favorite: Boolean,
    playlists: List<PlaylistEntity> = emptyList(),
    onClick: () -> Unit,
    onFavorite: () -> Unit = {},
    onAddToPlaylist: (Long) -> Unit = {},
    onRemove: (() -> Unit)? = null,
) {
    var showMenu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(track.artworkUri, Modifier.size(52.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, maxLines = 1, fontWeight = FontWeight.Medium)
            Text(
                "${track.artist} · ${track.album}",
                maxLines = 1,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onFavorite) {
            Icon(
                if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = if (favorite) "Remove favorite" else "Add favorite",
                tint = if (favorite) Accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More options")
            }
            androidx.compose.material3.DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                if (playlists.isNotEmpty()) {
                    playlists.forEach { playlist ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Add to ${playlist.name}") },
                            leadingIcon = { Icon(Icons.Filled.PlaylistAdd, null) },
                            onClick = { onAddToPlaylist(playlist.id); showMenu = false },
                        )
                    }
                }
                if (onRemove != null) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("Remove from playlist") },
                        onClick = { onRemove(); showMenu = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupedMusicScreen(
    title: String,
    tracks: List<Track>,
    groupBy: (Track) -> String,
    onPlay: (List<Track>, Int) -> Unit,
) {
    val groups = tracks.groupBy(groupBy).toSortedMap(String.CASE_INSENSITIVE_ORDER)
    if (groups.isEmpty()) {
        EmptyState("No $title yet", "Your local music will be organized here.")
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    ) {
        items(groups.entries.toList(), key = { it.key }) { (name, songs) ->
            val first = songs.first()
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onPlay(songs, 0) }.padding(vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(first.artworkUri, Modifier.size(64.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(
                        "${if (title == "Albums") first.artist else songs.size.toString() + " songs"} · ${songs.size} tracks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { onPlay(songs, 0) }) { Icon(Icons.Filled.PlayArrow, "Play $name", tint = Accent) }
            }
        }
    }
}

@Composable
private fun PlaylistsScreen(
    playlists: List<PlaylistEntity>,
    onCreate: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onOpen: (PlaylistEntity) -> Unit,
) {
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Your playlists", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { creating = true }) { Icon(Icons.Filled.PlaylistAdd, null); Text(" New") }
        }
        if (playlists.isEmpty()) {
            EmptyState("Make it yours", "Create a playlist for every mood.", "Create playlist") { creating = true }
        } else {
            LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)) {
                items(playlists, key = { it.id }) { playlist ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpen(playlist) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = CardColor,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(58.dp),
                        ) {
                            Icon(Icons.Filled.PlaylistPlay, null, tint = Accent, modifier = Modifier.padding(16.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Text(playlist.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = { onDelete(playlist.id) }) {
                            Icon(Icons.Filled.MoreVert, "Delete ${playlist.name}")
                        }
                    }
                }
            }
        }
    }
    if (creating) {
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text("New playlist") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { onCreate(name); name = ""; creating = false },
                    enabled = name.isNotBlank(),
                ) { Text("Create", color = Accent) }
            },
            dismissButton = { TextButton(onClick = { creating = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun PlaylistDetailScreen(
    id: Long,
    playlists: List<PlaylistEntity>,
    entries: List<PlaylistTrackEntity>,
    tracks: List<Track>,
    playlistsAvailable: List<PlaylistEntity>,
    viewModel: MusicViewModel,
    onPlay: (List<Track>, Int) -> Unit,
    onRemove: (String) -> Unit,
) {
    val playlist = playlists.firstOrNull { it.id == id }
    val library = tracks.associateBy { it.uri }
    val items = entries.mapNotNull { library[it.trackUri] }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text(playlist?.name ?: "Playlist", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${items.size} tracks", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { onPlay(items, 0) }, enabled = items.isNotEmpty()) {
                Icon(Icons.Filled.PlayArrow, "Play playlist", tint = Accent)
            }
        }
        if (items.isEmpty()) {
            EmptyState("This playlist is empty", "Add songs from your library using the more menu.")
        } else {
            TrackList(
                tracks = items,
                playlists = playlistsAvailable,
                isFavorite = viewModel::isFavorite,
                onPlay = onPlay,
                onFavorite = viewModel::toggleFavorite,
                onAddToPlaylist = viewModel::addToPlaylist,
                removeFromPlaylist = onRemove,
            )
        }
    }
}

@Composable
private fun SearchScreen(
    tracks: List<Track>,
    playlists: List<PlaylistEntity>,
    viewModel: MusicViewModel,
    onPlay: (List<Track>, Int) -> Unit,
) {
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filtered = remember(tracks, query) {
        if (query.isBlank()) emptyList() else tracks.filter {
            it.title.contains(query, true) || it.artist.contains(query, true) || it.album.contains(query, true)
        }
    }
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = viewModel::search,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            label = { Text("Songs, artists, albums") },
            singleLine = true,
        )
        TrackList(
            tracks = filtered,
            playlists = playlists,
            isFavorite = viewModel::isFavorite,
            onPlay = onPlay,
            onFavorite = viewModel::toggleFavorite,
            onAddToPlaylist = viewModel::addToPlaylist,
        )
    }
}

@Composable
private fun TrackCollectionScreen(
    title: String,
    tracks: List<Track>,
    playlists: List<PlaylistEntity>,
    viewModel: MusicViewModel,
    onPlay: (List<Track>, Int) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(20.dp))
        TrackList(
            tracks = tracks,
            playlists = playlists,
            isFavorite = viewModel::isFavorite,
            onPlay = onPlay,
            onFavorite = viewModel::toggleFavorite,
            onAddToPlaylist = viewModel::addToPlaylist,
        )
    }
}

@Composable
private fun NowPlayingScreen(
    playback: PlaybackState,
    currentTrack: Track?,
    queue: List<Track>,
    isFavorite: Boolean,
    viewModel: MusicViewModel,
) {
    var sliderValue by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    LaunchedEffect(playback.isPlaying) {
        while (playback.isPlaying) {
            viewModel.refreshPosition()
            delay(500)
        }
    }
    LaunchedEffect(playback.positionMs, dragging) {
        if (!dragging) sliderValue = playback.positionMs.toFloat()
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Artwork(
            currentTrack?.artworkUri,
            Modifier.fillMaxWidth().weight(1f, fill = false).height(280.dp),
            large = true,
        )
        Column(Modifier.fillMaxWidth().padding(top = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(playback.title.ifBlank { "Nothing playing" }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(
                        playback.artist.ifBlank { "Choose a song from your library" },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    currentTrack?.let {
                        Text(it.album, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = { currentTrack?.let(viewModel::toggleFavorite) }, enabled = currentTrack != null) {
                    Icon(
                        if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) Accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Column(Modifier.fillMaxWidth()) {
            Slider(
                value = sliderValue.coerceIn(0f, playback.durationMs.coerceAtLeast(1L).toFloat()),
                onValueChange = { dragging = true; sliderValue = it },
                onValueChangeFinished = { viewModel.seekTo(sliderValue.toLong()); dragging = false },
                valueRange = 0f..playback.durationMs.coerceAtLeast(1L).toFloat(),
                enabled = playback.durationMs > 0,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(sliderValue.toLong()), style = MaterialTheme.typography.labelSmall)
                Text(formatTime(playback.durationMs), style = MaterialTheme.typography.labelSmall)
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = viewModel::toggleShuffle) {
                Icon(Icons.Filled.Shuffle, "Shuffle", tint = if (playback.shuffleEnabled) Accent else Color.LightGray)
            }
            IconButton(onClick = viewModel::skipPrevious) { Icon(Icons.Filled.SkipPrevious, "Previous", modifier = Modifier.size(32.dp)) }
            Surface(color = Accent, shape = CircleShape) {
                IconButton(onClick = viewModel::togglePlayPause, modifier = Modifier.size(68.dp)) {
                    Icon(
                        if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        if (playback.isPlaying) "Pause" else "Play",
                        tint = Color(0xFF003829),
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
            IconButton(onClick = viewModel::skipNext) { Icon(Icons.Filled.SkipNext, "Next", modifier = Modifier.size(32.dp)) }
            IconButton(onClick = viewModel::cycleRepeat) {
                Icon(
                    if (playback.repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                    "Repeat",
                    tint = if (playback.repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF) Accent else Color.LightGray,
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextButton(onClick = { showQueue = true }) {
                Icon(Icons.Filled.PlaylistPlay, null)
                Text("  Playing next")
            }
        }
        playback.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
    if (showQueue) {
        AlertDialog(
            onDismissRequest = { showQueue = false },
            title = { Text("Playing next") },
            text = {
                Column {
                    if (queue.isEmpty()) Text("Your queue is empty.")
                    else queue.take(12).forEach { track ->
                        Text(
                            "${track.title} · ${track.artist}",
                            modifier = Modifier.fillMaxWidth().clickable {
                                viewModel.playQueue(queue, queue.indexOf(track))
                                showQueue = false
                            }.padding(vertical = 8.dp),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showQueue = false }) { Text("Done") } },
        )
    }
}

@Composable
private fun MiniPlayer(playback: PlaybackState, onClick: () -> Unit, viewModel: MusicViewModel) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF202522)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(null, Modifier.size(42.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(playback.title, maxLines = 1, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(playback.artist, maxLines = 1, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = viewModel::skipPrevious) { Icon(Icons.Filled.SkipPrevious, "Previous") }
        IconButton(onClick = viewModel::togglePlayPause) {
            Icon(if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Toggle playback", tint = Accent)
        }
        IconButton(onClick = viewModel::skipNext) { Icon(Icons.Filled.SkipNext, "Next") }
    }
}

@Composable
private fun Artwork(uri: String?, modifier: Modifier = Modifier, large: Boolean = false) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(if (large) 20.dp else 10.dp)).background(Color(0xFF222A25)),
        contentAlignment = Alignment.Center,
    ) {
        if (uri != null) {
            AsyncImage(
                model = uri,
                contentDescription = "Album artwork",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Icon(Icons.Filled.MusicNote, null, tint = Accent.copy(alpha = 0.8f), modifier = Modifier.size(if (large) 72.dp else 26.dp))
        }
    }
}

@Composable
private fun SectionHeading(title: String, trailing: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (trailing != null) TextButton(onClick = onClick) { Text(trailing, color = Accent) }
    }
}

@Composable
private fun EmptyState(
    title: String,
    detail: String,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Filled.MusicNote, null, tint = Accent, modifier = Modifier.size(38.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (action != null) TextButton(onClick = onAction) { Text(action, color = Accent) }
    }
}

private fun formatTime(timeMs: Long): String {
    val totalSeconds = timeMs.coerceAtLeast(0L) / 1_000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
