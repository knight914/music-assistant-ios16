package io.music_assistant.client.data

import io.music_assistant.client.api.Answer
import io.music_assistant.client.data.model.server.ServerMediaItem
import io.music_assistant.client.data.model.client.QueueOption
import io.music_assistant.client.data.play.batches
import io.music_assistant.client.utils.myJson
import kotlinx.serialization.json.*
import kotlin.test.*

class PlaybackHistoryTest {
    @Test fun requestMatchesInstalledReadOnlyContract() {
        val request = PlaybackHistory.request()
        assertEquals("music/recently_played_items", request.command)
        assertEquals(0, request.args!!["limit"]!!.jsonPrimitive.int)
        assertEquals(false, request.args!!["fully_played_only"]!!.jsonPrimitive.boolean)
        assertEquals("track", request.args!!["media_types"]!!.jsonArray.single().jsonPrimitive.content)
        assertFalse(request.args!!.containsKey("offset"))
        assertFalse(request.args!!.containsKey("userid")) // authenticated user, never another user
        assertFalse(request.args!!.containsKey("queue_id")) // explicit all-device default
    }
    @Test fun historyRequestCanBeBoundedForDailyRecommendations() {
        assertEquals(200, PlaybackHistory.request(limit = 200).args!!["limit"]!!.jsonPrimitive.int)
    }
    @Test fun historyRequestCanBeBoundedForDailyRecommendations() {
        assertEquals(200, PlaybackHistory.request(limit = 200).args!!["limit"]!!.jsonPrimitive.int)
    }
    @Test fun realItemMappingShapeDoesNotRequireFullTrackOrPersistStreamUri() {
        val answer = Answer(myJson.parseToJsonElement("""{"result":[{"item_id":"42","provider":"library","media_type":"track","name":"Song","image":null,"available":true},{"item_id":"42","provider":"library","media_type":"track","name":"Song"},{"item_id":"9","provider":"library","media_type":"album","name":"Album"},{"item_id":"x?token=secret","provider":"https","media_type":"track","name":"Unsafe"}]}""").jsonObject)
        val rows = answer.resultAs<List<ServerMediaItem>>()!!
        val tracks = PlaybackHistory.references(rows)
        assertEquals(1, tracks.size)
        assertEquals("library://track/42", tracks.single().uri)
        assertFalse(tracks.toString().contains("secret"))
    }
    @Test fun malformedHistoryIsNotSuccessfulEmptyHistory() {
        val answer = Answer(myJson.parseToJsonElement("""{"result":{"error":"denied"}}""").jsonObject)
        assertNull(answer.resultAs<List<ServerMediaItem>>())
    }
    @Test fun unavailableTracksExcludedWithoutTruncatingOrReordering() {
        val rows = (0..250).map { ServerMediaItem(it.toString(), "library", "Song", mediaType = "track") }
        assertEquals(rows.map { it.itemId }, PlaybackHistory.references(rows).map { it.itemId })
        assertTrue(PlaybackHistory.references(listOf(
            rows[0].copy(available = false), rows[1].copy(isPlayable = false),
        )).isEmpty())
    }
    @Test fun playAllReplacesThenAppendsInServerOrderOnSameQueue() {
        val tracks = (0..120).map { PlaybackHistoryTrack("library", it.toString(), "Song", "") }
        val batches = PlaybackHistory.playAll("chosen", tracks)!!.batches().toList()
        assertEquals(listOf(50, 50, 21), batches.map { it.media.size })
        assertEquals(listOf(QueueOption.REPLACE, QueueOption.ADD, QueueOption.ADD), batches.map { it.option })
        assertTrue(batches.all { it.queueOrPlayerId == "chosen" })
        assertTrue(batches.first().forceOrdered)
        assertEquals(tracks.map { it.uri }, batches.flatMap { it.media })
        assertNull(PlaybackHistory.playAll("chosen", emptyList()))
    }
}
