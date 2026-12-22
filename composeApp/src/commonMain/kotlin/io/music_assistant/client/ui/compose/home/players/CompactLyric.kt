package io.music_assistant.client.ui.compose.home.players

import io.music_assistant.client.data.model.client.Lyrics

/**
 * The line under the compact player's title: the last timestamp at or before the clock.
 *
 * Same rule as the lyrics sheet, including the user's [offsetMs]. Plain, unsynchronised text is
 * never presented as if it were timed, so the caller falls back to the chapter or media subtitle.
 */
internal fun compactLyric(lyrics: Lyrics?, positionSec: Double, offsetMs: Int = 0): String? =
    (lyrics as? Lyrics.Synced)?.lines?.lastOrNull {
        it.timeMs <= (positionSec * 1000).toLong() + offsetMs
    }?.text?.takeIf { it.isNotBlank() }
