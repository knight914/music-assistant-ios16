package io.music_assistant.client.data

import io.music_assistant.client.api.Request
import io.music_assistant.client.data.model.server.ServerMediaItem
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/** Read-only MA playlog, current authenticated user across queues; no local observation or writes. */
object PlaybackHistory {
    fun request() = Request("music/recently_played_items", buildJsonObject {
        put("limit", JsonPrimitive(200))
        put("media_types", JsonArray(listOf(JsonPrimitive("track"))))
        put("fully_played_only", JsonPrimitive(false))
    })

    fun references(rows: List<ServerMediaItem>): List<LocalFavoriteTrack> = rows
        .filter { it.mediaType == "track" && it.available != false && LocalTrackFavorites.safeIdentity(it.provider, it.itemId) }
        .distinctBy { it.provider to it.itemId }
        .take(200)
        .map { LocalFavoriteTrack(it.provider, it.itemId, it.name, it.artists?.joinToString(" · ") { artist -> artist.name }.orEmpty()) }
}
