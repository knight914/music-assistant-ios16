@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package io.music_assistant.client.ui.compose.home.players

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import platform.CoreGraphics.CGRectMake
import platform.MediaPlayer.MPVolumeView
import platform.UIKit.UIColor

internal actual val hasSystemMediaVolumeSlider: Boolean = true

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun SystemMediaVolumeSlider(modifier: Modifier, tint: Color) {
    UIKitView(
        factory = {
            MPVolumeView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0)).apply {
                // Route selection remains in the existing AirPlay picker.
                showsRouteButton = false
            }
        },
        modifier = modifier,
        update = { view ->
            val srgb = tint.convert(ColorSpaces.Srgb)
            view.tintColor = UIColor(
                red = srgb.red.toDouble(),
                green = srgb.green.toDouble(),
                blue = srgb.blue.toDouble(),
                alpha = srgb.alpha.toDouble(),
            )
        },
        properties = UIKitInteropProperties(
            // Give slider drags to UIKit rather than the horizontal player pager.
            interactionMode = UIKitInteropInteractionMode.NonCooperative,
            isNativeAccessibilityEnabled = true,
        ),
    )
}
