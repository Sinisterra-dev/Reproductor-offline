package dev.sinisterra.reproductoroffline.data

data class Track(
    val id: Long,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val albumId: Long,
    val fileType: String = "",
) {
    val artworkUri: String
        get() = "content://media/external/audio/albumart/$albumId"
}

enum class TrackSort {
    TITLE,
    ARTIST,
    ALBUM,
    DURATION,
}

fun sortTracks(tracks: List<Track>, sort: TrackSort): List<Track> = when (sort) {
    TrackSort.TITLE -> tracks.sortedBy { it.title.lowercase() }
    TrackSort.ARTIST -> tracks.sortedWith(compareBy<Track> { it.artist.lowercase() }.thenBy { it.title.lowercase() })
    TrackSort.ALBUM -> tracks.sortedWith(compareBy<Track> { it.album.lowercase() }.thenBy { it.title.lowercase() })
    TrackSort.DURATION -> tracks.sortedBy { it.durationMs }
}
