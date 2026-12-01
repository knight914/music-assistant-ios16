package io.music_assistant.client.data.play

import io.music_assistant.client.data.model.client.QueueOption

/** One queue action, optionally split into sequential wire requests. */
data class PlayRequest(
    val queueOrPlayerId: String,
    val media: List<String>,
    val option: QueueOption,
    val endlessMixMode: Boolean = false,
    /** Server-side "start playback from this item id within [media]" (play-from-here). */
    val startItem: String? = null,
    /** `shuffle=true`: the server shuffles the media before it plays. Only `play` and `replace` honor it. */
    val shuffle: Boolean = false,
    /** `start_from_beginning`: the server ignores the saved resume position of a podcast episode. */
    val startFromBeginning: Boolean = false,
    /** Send explicit shuffle=false instead of inheriting the queue setting. */
    val forceOrdered: Boolean = false,
    /** For a REPLACE, subsequent batches append to the newly started queue. */
    val batchSize: Int? = null,
)
