@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
package io.music_assistant.client.ui.compose.home.players

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.music_assistant.client.data.model.client.PlayerDataFixtures
import io.music_assistant.client.data.model.client.PlayerType
import io.music_assistant.client.ui.compose.common.PlayerColors
import kotlin.test.Test
import kotlin.test.assertTrue

/** Actual production FullPlayerItem (artwork/title/seek/transport), not just arithmetic helpers. */
class FullPlayerLayoutMeasureTest {
    @Test fun phonePage() = measure(393, 700, 1f, false)
    @Test fun remotePageShortLargeText() = measure(320, 500, 2f, false)
    @Test fun groupPage() = measure(358, 660, 1.3f, true)
    private fun measure(width: Int, height: Int, scale: Float, group: Boolean) = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                MaterialTheme {
                    Box(Modifier.width(width.dp).height(height.dp)) {
                        FullPlayerItem(
                            modifier = Modifier.fillMaxSize(),
                            item = PlayerDataFixtures.playerData(playerType = if (group) PlayerType.GROUP else PlayerType.PLAYER),
                            colors = PlayerColors(Color.Gray, Color.Black),
                            playerAction = { _, _ -> }, onFavoriteChange = { _, _ -> },
                            livePositionFlow = null, lyricsAvailable = true,
                        )
                    }
                }
            }
        }
        // Small-height/accessibility page scrolls: bring actual transport into view first.
        if (height < 600 || scale > 1.3f) onNodeWithTag("seven-key-panel").performScrollTo()
        val controls = onNodeWithTag("seven-key-panel").fetchSemanticsNode().boundsInRoot
        assertTrue(controls.left >= 0 && controls.right <= width, "production full player overflows width: $controls")
        val heart = onNodeWithTag("server-heart").fetchSemanticsNode().boundsInRoot
        val transport = onNodeWithTag("main-transport").fetchSemanticsNode().boundsInRoot
        val lyrics = onNodeWithTag("lyrics-slot").fetchSemanticsNode().boundsInRoot
        assertTrue(heart.right <= transport.left && transport.right <= lyrics.left, "production seven-key overlap")
    }
}
