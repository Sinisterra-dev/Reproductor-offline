package dev.sinisterra.reproductoroffline.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackSortingTest {
    private val tracks = listOf(
        Track(1, "content://music/1", "Zebra", "Beta", "Second", 240_000, 2),
        Track(2, "content://music/2", "alpha", "Alpha", "First", 120_000, 1),
        Track(3, "content://music/3", "Echo", "alpha", "first", 180_000, 1),
    )

    @Test
    fun sortsByTitleIgnoringCase() {
        assertEquals(listOf("alpha", "Echo", "Zebra"), sortTracks(tracks, TrackSort.TITLE).map { it.title })
    }

    @Test
    fun sortsByArtistThenTitleIgnoringCase() {
        assertEquals(listOf("alpha", "Echo", "Zebra"), sortTracks(tracks, TrackSort.ARTIST).map { it.title })
    }

    @Test
    fun sortsByAlbumAndDuration() {
        assertEquals(listOf("alpha", "Echo", "Zebra"), sortTracks(tracks, TrackSort.ALBUM).map { it.title })
        assertEquals(listOf("alpha", "Echo", "Zebra"), sortTracks(tracks, TrackSort.DURATION).map { it.title })
    }
}
