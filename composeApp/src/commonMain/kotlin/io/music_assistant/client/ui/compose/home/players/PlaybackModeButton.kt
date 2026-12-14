// Compose layout values (sizes, alphas, animation durations) are visual design tokens.
@file:Suppress("MagicNumber")

package io.music_assistant.client.ui.compose.home.players

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.music_assistant.client.data.model.client.PlayerData
import io.music_assistant.client.data.model.client.RepeatMode
import io.music_assistant.client.data.model.client.items.AudioSource
import io.music_assistant.client.data.model.client.items.isLongFormSpokenContent
import io.music_assistant.client.ui.compose.common.action.PlayerAction
import io.music_assistant.client.ui.compose.common.icons.ShuffleOffIcon
import io.music_assistant.client.ui.compose.common.icons.ShuffleOnIcon
import musicassistantclient.composeapp.generated.resources.Res
import musicassistantclient.composeapp.generated.resources.cd_playback_mode
import musicassistantclient.composeapp.generated.resources.cd_playback_mode_close
import musicassistantclient.composeapp.generated.resources.playback_mode_in_order
import musicassistantclient.composeapp.generated.resources.playback_mode_order
import musicassistantclient.composeapp.generated.resources.playback_mode_repeat
import musicassistantclient.composeapp.generated.resources.playback_mode_repeat_all
import musicassistantclient.composeapp.generated.resources.playback_mode_repeat_off
import musicassistantclient.composeapp.generated.resources.playback_mode_repeat_one
import musicassistantclient.composeapp.generated.resources.playback_mode_shuffle
import musicassistantclient.composeapp.generated.resources.playback_mode_title
import musicassistantclient.composeapp.generated.resources.playback_mode_unsupported
import org.jetbrains.compose.resources.stringResource

/**
 * One round button that opens the two independent server axes (shuffle, repeat) as a native
 * bottom sheet instead of cycling through values with a tap: every mode is visible at once,
 * a tap lands exactly on the requested mode, and the sheet closes itself afterwards.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlaybackModeButton(
    data: PlayerData,
    action: (PlayerData, PlayerAction) -> Unit,
    tint: Color,
    size: Dp,
) {
    var open by remember { mutableStateOf(false) }
    val queue = data.queueInfo
    val supported = queue != null && !queue.currentItem?.track.isLongFormSpokenContent &&
        queue.currentItem?.track !is AudioSource && !queue.isDynamicPlaylist
    IconButton(
        modifier = Modifier.size(size).testTag("playback-mode-button"),
        onClick = { open = true },
    ) {
        Icon(
            imageVector = if (queue?.shuffleEnabled == true) ShuffleOnIcon else ShuffleOffIcon,
            contentDescription = stringResource(Res.string.cd_playback_mode),
            tint = tint,
            modifier = Modifier.size(size - 12.dp),
        )
    }
    if (open) {
        ModalBottomSheet(
            onDismissRequest = { open = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            scrimColor = Color.Black.copy(alpha = 0.25f),
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        ) {
            PlaybackModeSheetContent(
                shuffleEnabled = queue?.shuffleEnabled == true,
                repeatMode = queue?.repeatMode,
                supported = supported,
                onSelectShuffle = { target ->
                    if (queue != null) {
                        shuffleActionFor(queue.shuffleEnabled, target)?.let { action(data, it) }
                    }
                    open = false
                },
                onSelectRepeat = { target ->
                    queue?.let { repeatActionFor(it.repeatMode, target)?.let { act -> action(data, act) } }
                    open = false
                },
                onDismiss = { open = false },
            )
        }
    }
}

/**
 * The sheet body. Kept separate from the modal host so it can be rendered (and asserted) in a
 * plain compose test without a window.
 */
@Composable
internal fun PlaybackModeSheetContent(
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode?,
    supported: Boolean,
    onSelectShuffle: (Boolean) -> Unit,
    onSelectRepeat: (RepeatMode) -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .testTag("playback-mode-sheet"),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.playback_mode_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(Res.string.cd_playback_mode_close),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (!supported) {
            Text(
                text = stringResource(Res.string.playback_mode_unsupported),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
            )
        }
        ModeGroupHeader(stringResource(Res.string.playback_mode_order))
        ModeRow(
            label = stringResource(Res.string.playback_mode_in_order),
            selected = !shuffleEnabled,
            enabled = supported,
            tag = "playback-option-in-order",
        ) { onSelectShuffle(false) }
        ModeRow(
            label = stringResource(Res.string.playback_mode_shuffle),
            selected = shuffleEnabled,
            enabled = supported,
            tag = "playback-option-shuffle",
        ) { onSelectShuffle(true) }

        ModeGroupHeader(stringResource(Res.string.playback_mode_repeat))
        listOf(
            RepeatMode.OFF to Res.string.playback_mode_repeat_off,
            RepeatMode.ALL to Res.string.playback_mode_repeat_all,
            RepeatMode.ONE to Res.string.playback_mode_repeat_one,
        ).forEach { (mode, label) ->
            ModeRow(
                label = stringResource(label),
                selected = repeatMode == mode,
                enabled = supported && repeatMode != null,
                tag = "playback-option-repeat-${mode.serverValue}",
            ) { onSelectRepeat(mode) }
        }
    }
}

@Composable
private fun ModeGroupHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
    )
}

/** A full-row option with a trailing check mark — the iOS action-sheet rhythm, not radio dots. */
@Composable
private fun ModeRow(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent,
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            },
        )
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** ToggleRepeatMode carries the current state; choose the predecessor to request an exact target. */
internal fun repeatPredecessor(target: RepeatMode): RepeatMode = when (target) {
    RepeatMode.OFF -> RepeatMode.ONE
    RepeatMode.ALL -> RepeatMode.OFF
    RepeatMode.ONE -> RepeatMode.ALL
}

/** Null when the server state already matches [target], so a no-op tap sends nothing. */
internal fun repeatActionFor(current: RepeatMode?, target: RepeatMode): PlayerAction.ToggleRepeatMode? =
    if (current == null || current == target) null else PlayerAction.ToggleRepeatMode(repeatPredecessor(target))

/** Null when the server state already matches [target]. */
internal fun shuffleActionFor(current: Boolean, target: Boolean): PlayerAction.ToggleShuffle? =
    if (current == target) null else PlayerAction.ToggleShuffle(current)
