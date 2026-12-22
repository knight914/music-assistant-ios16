package io.music_assistant.client.ui.compose.home.players

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.music_assistant.client.data.model.client.Lyrics
import io.music_assistant.client.data.model.client.items.Track
import io.music_assistant.client.ui.compose.home.HomeScreenViewModel

/**
 * The lyric line that belongs to [positionSec] for the compact player's subtitle.
 *
 * Reuses the shared [LyricsRepository] path: lyrics are requested once per track and the line is
 * chosen with the same "last timestamp <= position" rule as the lyrics panel. Returns null for
 * plain/absent lyrics so the caller keeps the chapter or media subtitle instead.
 */
@Composable
internal fun rememberMiniLyric(
    track: Track?,
    positionSec: Double,
    homeScreenViewModel: HomeScreenViewModel,
): String? {
    if (track == null) return null
    LaunchedEffect(track) { homeScreenViewModel.loadTrackLyrics(track) }
    val state by homeScreenViewModel.trackLyrics(track).collectAsStateWithLifecycle()
    val synced = state.dataOrNull as? Lyrics.Synced ?: return null
    val ms = (positionSec * 1000).toLong()
    return synced.lines.lastOrNull { it.timeMs <= ms }?.text?.takeIf { it.isNotBlank() }
}
