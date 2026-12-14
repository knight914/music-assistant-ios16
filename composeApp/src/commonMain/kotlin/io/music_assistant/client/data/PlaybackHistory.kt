package io.music_assistant.client.data

import io.music_assistant.client.api.Request
import io.music_assistant.client.data.model.client.QueueOption
import io.music_assistant.client.data.play.PlayRequest
import io.music_assistant.client.data.model.server.ServerMediaItem
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/** What the history sheet should say; the UI owns the wording, not the data layer. */
enum class PlaybackHistoryStatus { IDLE, LOADING, UNAVAILABLE, READY }

/** Read-only MA playlog, current authenticated user across queues; no local observation or writes. */
object PlaybackHistory {
    fun request(limit: Int = 0) = Request("music/recently_played_items", buildJsonObject {
        // The installed API has no offset/cursor. Its DB helper omits LIMIT for zero.
        put("limit", JsonPrimitive(limit))
        put("media_types", JsonArray(listOf(JsonPrimitive("track"))))
        put("fully_played_only", JsonPrimitive(false))
    })

    fun playAll(queueId: String, tracks: List<PlaybackHistoryTrack>): PlayRequest? =
        tracks.takeIf { it.isNotEmpty() }?.let {
            PlayRequest(queueId, it.map { track -> track.uri }, QueueOption.REPLACE,
                forceOrdered = true, batchSize = 50)
        }

    fun references(rows: List<ServerMediaItem>, imageUrl: (ServerMediaItem) -> String? = { null }): List<PlaybackHistoryTrack> = rows
        .filter { it.mediaType == "track" && it.available != false && it.isPlayable != false && safeIdentity(it.provider, it.itemId) }
        .distinctBy { it.provider to it.itemId }
        .map { PlaybackHistoryTrack(it.provider, it.itemId, it.name, it.artists?.joinToString(" · ") { artist -> artist.name }.orEmpty(), imageUrl(it)) }
}

/** Transient server history reference, not a local persistence store. */
data class PlaybackHistoryTrack(val provider: String, val itemId: String, val name: String, val artist: String, val imageUrl: String? = null) {
    val uri: String get() = "$provider://track/$itemId"
}

internal fun safeIdentity(provider: String, itemId: String): Boolean =
    Regex("[A-Za-z0-9_-]+").matches(provider) && itemId.isNotBlank() &&
        !itemId.contains("://") && !itemId.contains('?') && !itemId.contains('#')
