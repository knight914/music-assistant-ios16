@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
package io.music_assistant.client.ui.compose.home.players

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import io.music_assistant.client.data.model.client.PlayerDataFixtures
import kotlin.test.Test
import kotlin.test.assertTrue

class PlayerLayoutMeasureTest {
    @Test fun productionTransportAndToolsFitNarrowWidthAtLargeFont() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                MaterialTheme {
                    Column(Modifier.width(240.dp).testTag("panel")) {
                        PlayerControls(Modifier.fillMaxWidth().testTag("transport"), PlayerDataFixtures.playerData(), { _, _ -> }, false, 60.dp)
                        Row(Modifier.fillMaxWidth().testTag("tools"), horizontalArrangement = Arrangement.SpaceBetween) {
                            Box(Modifier.size(48.dp).testTag("heart"))
                            PlayerSecondaryControls(PlayerDataFixtures.playerData(), { _, _ -> }, Color.Black)
                            Box(Modifier.size(48.dp).testTag("lyrics"))
                        }
                        Row(Modifier.fillMaxWidth()) {
                            TextButton({}, Modifier.weight(1f).testTag("favorite")) { Text("从本机收藏中移除歌曲") }
                            TextButton({}, Modifier.testTag("stop")) { Text("停止") }
                        }
                    }
                }
            }
        }
        val panel = onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot
        for (tag in listOf("transport", "tools", "heart", "lyrics", "favorite", "stop")) {
            val bounds = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
            assertTrue(bounds.left >= panel.left && bounds.right <= panel.right, "$tag overflows $bounds vs $panel")
            assertTrue(bounds.height >= 48f, "$tag touch height: $bounds")
        }
        val transport = onNodeWithTag("transport").fetchSemanticsNode().boundsInRoot
        val tools = onNodeWithTag("tools").fetchSemanticsNode().boundsInRoot
        assertTrue(tools.top >= transport.bottom, "secondary controls overlap transport")
    }
}
