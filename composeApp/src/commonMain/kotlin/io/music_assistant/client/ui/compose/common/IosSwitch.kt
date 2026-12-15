// Compose design tokens (control geometry) — read alongside the drawing code.
@file:Suppress("MagicNumber")

package io.music_assistant.client.ui.compose.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** iOS system green for an on switch. */
private val IosSwitchOn = Color(0xFF34C759)
private val TRACK_WIDTH = 51.dp
private val TRACK_HEIGHT = 31.dp
private val KNOB_SIZE = 27.dp
private val KNOB_INSET = 2.dp

/**
 * A UISwitch-shaped toggle: 51×31 capsule, white 27 dp knob, system green when on.
 *
 * Semantics stay a switch ([Role.Switch]) so the existing tests and VoiceOver keep working;
 * only the drawing differs from Material's M3 Switch.
 */
@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) IosSwitchOn else MaterialTheme.colorScheme.surfaceVariant,
        label = "ios-switch-track",
    )
    val knobOffset by animateDpAsState(
        targetValue = if (checked) TRACK_WIDTH - KNOB_SIZE - KNOB_INSET else KNOB_INSET,
        label = "ios-switch-knob",
    )
    Box(
        modifier = modifier
            .size(TRACK_WIDTH, TRACK_HEIGHT)
            .clip(CircleShape)
            .background(trackColor)
            .alpha(if (enabled) 1f else 0.5f)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { onCheckedChange?.invoke(it) },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = knobOffset)
                .size(KNOB_SIZE)
                .shadow(elevation = 1.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}
