package io.music_assistant.client.data.play

import io.music_assistant.client.data.model.client.QueueOption
import io.music_assistant.client.data.model.client.items.AppMediaItem
import io.music_assistant.client.data.model.client.items.RecommendationFolder

/** Keep displayed order and repeated entries; don't descend into navigation-only folders. */
internal fun List<AppMediaItem>.sectionPlayableUris(): List<String> = mapNotNull { item ->
    if (!item.isPlayable || (item is RecommendationFolder && item.isParentLink)) null
    else item.mediaUri?.takeIf { it.isNotBlank() }
}

internal fun sectionPlayRequest(queueId: String, media: List<String>): PlayRequest? {
    if (media.isEmpty()) return null
    // Keep station and dynamic playlist URIs intact in one request. The server owns their
    // track generation and mixing; these sources aren't fixed tracklists or radio-mode seeds.
    return PlayRequest(
        queueOrPlayerId = queueId,
        media = media,
        option = QueueOption.REPLACE,
        forceOrdered = true,
    )
}
