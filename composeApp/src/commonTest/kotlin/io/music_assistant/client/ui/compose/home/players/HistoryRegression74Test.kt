@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
package io.music_assistant.client.ui.compose.home.players

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import io.music_assistant.client.data.PlaybackHistoryTrack
import kotlin.test.*

class HistoryRegression74Test {
    @Test fun titleChangesDoNotResizePanelAndBothPlaybackActionsWork() = runComposeUiTest {
        var long by mutableStateOf(false)
        var playedAll = false
        var played: PlaybackHistoryTrack? = null
        setContent { CompositionLocalProvider(LocalDensity provides Density(1f)) { MaterialTheme {
            PlaybackHistoryDialog(
                tracks = listOf(PlaybackHistoryTrack("library", "1", if (long) "很长的歌曲名称".repeat(20) else "短歌", "歌手")),
                status = "ready", onDismiss = {}, onRefresh = {}, onPlay = { played = it },
                onPlayAll = { playedAll = true },
            )
        } } }
        waitForIdle()
        val before = onNodeWithTag("history-panel").fetchSemanticsNode().boundsInRoot
        runOnIdle { long = true }
        waitForIdle()
        val after = onNodeWithTag("history-panel").fetchSemanticsNode().boundsInRoot
        assertEquals(before.size, after.size)
        onNodeWithTag("history-play-all").assertIsEnabled().performClick()
        runOnIdle { assertTrue(playedAll) }
        onNodeWithText("很长的歌曲名称".repeat(20)).performClick()
        runOnIdle { assertEquals("library://track/1", played?.uri) }
    }
}
