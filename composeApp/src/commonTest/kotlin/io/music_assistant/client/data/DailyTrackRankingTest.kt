package io.music_assistant.client.data

import io.music_assistant.client.data.DailyRecommendationsState.Basis
import io.music_assistant.client.data.model.server.ProviderMapping
import io.music_assistant.client.data.model.server.ServerMediaItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DailyTrackRankingTest {
    @Test
    fun favorsRecentArtistsAndExcludesPlayedAliasesAndUnavailableTracks() {
        val history = track("remote-id", "Past Song", "Artist", "example")
        val mapped = track("mapped", "Different title", "Other").copy(
            providerMappings = listOf(ProviderMapping("remote-id", "example", "instance")),
        )
        val recording = track("copy", " Past  Song ", "ARTIST")
        val candidate = track("new", "New Song", "Artist")
        val unavailable = track("off", "Offline", "Artist").copy(available = false)
        val result = rankDailyTracks(listOf(history), listOf(
            mapped, recording, candidate, unavailable, track("other", "Other Song", "Unknown"),
        ), 100, 7)
        assertEquals(Basis.PERSONAL, result.basis)
        assertEquals(listOf("new", "other"), result.rows.map { it.itemId })
    }

    @Test
    fun stableAcrossInputOrderButRotatesAcrossDays() {
        val library = (1..60).map { track("$it", "Song $it", "Artist $it") }
        val first = rankDailyTracks(emptyList(), library, 100, 9)
        assertEquals(first, rankDailyTracks(emptyList(), library.reversed(), 100, 9))
        assertNotEquals(first.rows.toSet(), rankDailyTracks(emptyList(), library, 101, 9).rows.toSet())
        assertEquals(Basis.NO_HISTORY, first.basis)
        assertEquals(20, first.rows.size)
    }

    @Test
    fun separatesMissingHistoryFromNoMatchAndCanReturnEmpty() {
        val track = track("1", "One", "Artist")
        assertEquals(Basis.HISTORY_UNAVAILABLE, rankDailyTracks(null, listOf(track), 1, 0).basis)
        val history = listOf(track("2", "Two", "Other"))
        assertEquals(Basis.NO_MATCH, rankDailyTracks(history, listOf(track), 1, 0).basis)
        assertTrue(rankDailyTracks(listOf(track), listOf(track), 1, 0).rows.isEmpty())
    }

    @Test
    fun dedupesRecordingsAndMakesSpaceForDifferentArtists() {
        val sameArtist = (1..6).map { track("$it", "Song $it", "Artist") }
        val duplicate = track("copy", "SONG 1", "artist", "other")
        val different = track("other", "Other song", "Other")
        val all = sameArtist + duplicate + different
        val result = rankDailyTracks(emptyList(), all, 1, 0)
        assertEquals(7, result.rows.size)
        assertTrue(different in rankDailyTracks(emptyList(), all, 1, 0, limit = 4).rows)
    }

    private fun track(id: String, title: String, artist: String, provider: String = "library") =
        ServerMediaItem(id, provider, title, mediaType = "track", artists = listOf(
            ServerMediaItem(artist, provider, artist, mediaType = "artist"),
        ))
}
