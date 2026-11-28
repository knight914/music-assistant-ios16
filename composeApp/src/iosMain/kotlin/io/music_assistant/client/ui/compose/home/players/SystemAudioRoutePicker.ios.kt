@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
package io.music_assistant.client.ui.compose.home.players

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import platform.UIKit.UIColor
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import platform.AVKit.AVRoutePickerView
import org.jetbrains.compose.resources.stringResource
import musicassistantclient.composeapp.generated.resources.Res
import musicassistantclient.composeapp.generated.resources.cast_airplay

@Composable
actual fun SystemAudioRoutePicker() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        UIKitView(
            factory = {
                AVRoutePickerView().apply {
                    setPrioritizesVideoDevices(false)
                    backgroundColor = UIColor.clearColor
                    opaque = false
                }
            },
            modifier = Modifier.size(48.dp),
            properties = androidx.compose.ui.viewinterop.UIKitInteropProperties(isNativeAccessibilityEnabled = true),
        )
        Text(
            stringResource(Res.string.cast_airplay),
            modifier = Modifier.weight(1f),
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
        )
    }
}
