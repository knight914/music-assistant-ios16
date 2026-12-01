package io.music_assistant.client.ui.compose.home.players

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.music_assistant.client.data.model.client.PlayerDelay
import io.music_assistant.client.ui.HUNDRED
import io.music_assistant.client.ui.ONE
import io.music_assistant.client.ui.TEN
import musicassistantclient.composeapp.generated.resources.Res
import musicassistantclient.composeapp.generated.resources.players_delay_slow_down
import musicassistantclient.composeapp.generated.resources.players_delay_speed_up
import musicassistantclient.composeapp.generated.resources.players_delay_step
import musicassistantclient.composeapp.generated.resources.players_delay_reload
import musicassistantclient.composeapp.generated.resources.players_delay_value
import org.jetbrains.compose.resources.stringResource

private val DELAY_STEPS_MS = listOf(ONE, TEN, HUNDRED)

@Composable
internal fun DelayButtons(delay: PlayerDelay, onAdjust: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.players_delay_value, delay.valueMs), style = MaterialTheme.typography.bodySmall)
        if (delay.requiresReload || !delay.immediateApply) {
            Text(stringResource(Res.string.players_delay_reload), style = MaterialTheme.typography.bodySmall)
        }
        DelayStepRow(
            label = stringResource(Res.string.players_delay_speed_up),
            enabled = delay.canSpeedUp,
            direction = 1,
            onAdjust = onAdjust,
        )
        DelayStepRow(
            label = stringResource(Res.string.players_delay_slow_down),
            enabled = delay.canSlowDown,
            direction = -1,
            onAdjust = onAdjust,
        )
    }
}

@Composable
private fun DelayStepRow(
    label: String,
    enabled: Boolean,
    direction: Int,
    onAdjust: (Int) -> Unit,
) {
    Text(text = label, style = MaterialTheme.typography.labelMedium)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        DELAY_STEPS_MS.forEach { step ->
            OutlinedButton(
                onClick = { onAdjust(direction * step) },
                enabled = enabled,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(Res.string.players_delay_step, step),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
            }
        }
    }
}
