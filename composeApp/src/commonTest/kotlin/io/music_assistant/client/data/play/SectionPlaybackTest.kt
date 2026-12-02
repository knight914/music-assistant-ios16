package io.music_assistant.client.data.play

import io.music_assistant.client.data.model.client.AppMediaItemFixtures
import io.music_assistant.client.data.model.client.QueueOption
import io.music_assistant.client.data.model.client.items.RadioStation
import io.music_assistant.client.data.model.client.items.RecommendationFolder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SectionPlaybackTest {
    @Test
    fun preservesDisplayedOrderAndDuplicatesWithoutPlayingNavigationRows() {
        val a = AppMediaItemFixtures.track(itemId = "a").copy(uri = "test://track/a")
        val b = AppMediaItemFixtures.track(itemId = "b").copy(uri = "test://track/b")
        val folder = RecommendationFolder(
            itemId = "folder", provider = "test", name = "Folder", uri = "test://folder/folder",
            images = emptyMap(), items = listOf(a),
        )
        val parent = folder.copy(name = "..", isPlayable = true)
        val playableFolder = folder.copy(isPlayable = true)
        val blocked = a.copy(uri = "test://track/blocked", isPlayable = false)

        val media = listOf(b, parent, folder, blocked, a.copy(uri = " "), a, b, playableFolder)
            .sectionPlayableUris()
        val request = assertNotNull(sectionPlayRequest("selected-queue", media))

        assertEquals(listOf(b.uri, a.uri, b.uri, playableFolder.uri), request.media)
        assertEquals("selected-queue", request.queueOrPlayerId)
        assertEquals(QueueOption.REPLACE, request.option)
        assertTrue(request.forceOrdered)
    }

    @Test
    fun dynamicStationsAndPlaylistsStayInTheSameRequestAsSourceUris() {
        val station = RadioStation(
            itemId = "station", provider = "test", name = "Station", providerMappings = null,
            metadata = null, favorite = null, uri = "test://radio/station", images = emptyMap(),
            version = null, isPlayable = true, isDynamic = true,
        )
        val playlist = AppMediaItemFixtures.playlist(itemId = "mix")
            .copy(uri = "test://playlist/mix", isDynamic = true)
        val media = listOf(station, playlist).sectionPlayableUris()
        val request = assertNotNull(sectionPlayRequest("player", media))

        assertEquals(listOf(station.uri, playlist.uri), request.media)
        assertFalse(request.endlessMixMode)
        assertEquals(listOf(request), request.batches().toList())
    }

    @Test
    fun emptyPlayableListDoesNotReplaceTheQueue() {
        val media = listOf(AppMediaItemFixtures.track()).sectionPlayableUris()
        assertNull(sectionPlayRequest("queue", media))
    }
}
