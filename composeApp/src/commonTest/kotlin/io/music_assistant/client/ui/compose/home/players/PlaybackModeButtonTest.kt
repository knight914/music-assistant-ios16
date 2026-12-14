@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
package io.music_assistant.client.ui.compose.home.players

import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import io.music_assistant.client.data.model.client.PlayerDataFixtures
import io.music_assistant.client.data.model.client.RepeatMode
import io.music_assistant.client.ui.compose.common.action.PlayerAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaybackModeButtonTest {
    @Test fun targetRepeatRequestsPreserveExactProtocolMode() {
        assertEquals(RepeatMode.ONE, repeatPredecessor(RepeatMode.OFF))
        assertEquals(RepeatMode.OFF, repeatPredecessor(RepeatMode.ALL))
        assertEquals(RepeatMode.ALL, repeatPredecessor(RepeatMode.ONE))
    }

    @Test fun matchingServerStateSendsNoRequest() {
        assertNull(repeatActionFor(RepeatMode.ALL, RepeatMode.ALL))
        assertNull(repeatActionFor(null, RepeatMode.OFF))
        assertNull(shuffleActionFor(current = true, target = true))
        assertEquals(PlayerAction.ToggleShuffle(false), shuffleActionFor(current = false, target = true))
        assertEquals(
            PlayerAction.ToggleRepeatMode(RepeatMode.ONE),
            repeatActionFor(current = RepeatMode.ONE, target = RepeatMode.OFF),
        )
    }

    @Test fun fullPlayerKeepsBothIndependentModeAxesAndHistory() = runComposeUiTest {
        val actions = mutableListOf<PlayerAction>()
        var historyOpened = false
        setContent {
            MaterialTheme {
                PlayerControls(
                    Modifier.width(310.dp),
                    PlayerDataFixtures.playerData(),
                    { _, a -> actions.add(a) },
                    mainButtonSize = 52.dp,
                    fullPlayerMode = true,
                    onOpenHistory = { historyOpened = true },
                )
            }
        }
        onNodeWithContentDescription("Listening history").performClick()
        assertTrue(historyOpened)
        onNodeWithTag("playback-mode-button").assertExists()
    }

    @Test fun sheetExposesEveryModeAndSendsTheExactOne() = runComposeUiTest {
        val shufflePicks = mutableListOf<Boolean>()
        val repeatPicks = mutableListOf<RepeatMode>()
        setContent {
            MaterialTheme {
                PlaybackModeSheetContent(
                    shuffleEnabled = false,
                    repeatMode = RepeatMode.OFF,
                    supported = true,
                    onSelectShuffle = { shufflePicks.add(it) },
                    onSelectRepeat = { repeatPicks.add(it) },
                    onDismiss = {},
                )
            }
        }
        onNodeWithTag("playback-option-shuffle").performClick()
        onNodeWithTag("playback-option-repeat-one").performClick()
        assertEquals(listOf(true), shufflePicks)
        assertEquals(listOf(RepeatMode.ONE), repeatPicks)
    }

    @Test fun unsupportedContentAnnouncesWhyAndBlocksPicks() = runComposeUiTest {
        var picked = false
        setContent {
            MaterialTheme {
                PlaybackModeSheetContent(
                    shuffleEnabled = false,
                    repeatMode = null,
                    supported = false,
                    onSelectShuffle = { picked = true },
                    onSelectRepeat = { picked = true },
                    onDismiss = {},
                )
            }
        }
        onNodeWithTag("playback-option-shuffle").performTouchInput { click() }
        onNodeWithTag("playback-option-repeat-all").performTouchInput { click() }
        assertTrue(!picked)
    }
}
