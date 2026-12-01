package io.music_assistant.client.ui.compose.home.players

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

internal actual val hasSystemMediaVolumeSlider: Boolean = false

@Composable
internal actual fun SystemMediaVolumeSlider(modifier: Modifier, tint: Color) = Unit
