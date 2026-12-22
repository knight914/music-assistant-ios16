package io.music_assistant.client.ui.compose.home.players

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

/** AVAudioSession outputVolume is 0..1; keep the label stable at 0..100. */
internal fun systemVolumePercent(outputVolume: Float): Int =
    if (outputVolume.isNaN()) 0 else (outputVolume.coerceIn(0f, 1f) * 100f).roundToInt()

internal expect val hasSystemMediaVolumeSlider: Boolean

@Composable
internal expect fun SystemMediaVolumeSlider(modifier: Modifier, tint: Color)
