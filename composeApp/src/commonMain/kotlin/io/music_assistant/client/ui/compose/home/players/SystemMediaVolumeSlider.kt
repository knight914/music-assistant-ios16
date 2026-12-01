package io.music_assistant.client.ui.compose.home.players

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

internal expect val hasSystemMediaVolumeSlider: Boolean

@Composable
internal expect fun SystemMediaVolumeSlider(modifier: Modifier, tint: Color)
