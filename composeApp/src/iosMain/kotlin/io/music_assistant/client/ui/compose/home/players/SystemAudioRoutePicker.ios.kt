@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
package io.music_assistant.client.ui.compose.home.players

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Row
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
    Row {
        UIKitView(factory = { AVRoutePickerView().apply { setPrioritizesVideoDevices(false) } }, modifier = Modifier.size(48.dp))
        Text(stringResource(Res.string.cast_airplay))
    }
}
