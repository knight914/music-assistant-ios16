@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package io.music_assistant.client.ui.compose.home.players

import androidx.compose.ui.graphics.Color
import kotlinx.cinterop.useContents
import platform.AVFAudio.AVAudioSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SystemMediaVolumeSliderTest {
    @Test
    fun appearanceAssetsMatchRemoteRowDimensions() {
        volumeTrackImage(Color.Red).size.useContents {
            assertEquals(5.0, width)
            assertEquals(4.0, height)
        }
        volumeThumbImage(Color.Red).size.useContents {
            assertEquals(16.0, width)
            assertEquals(16.0, height)
        }
    }

    @Test
    fun observationStartsOnceAndDisposesIdempotently() {
        val values = mutableListOf<Float>()
        val observer = SystemOutputVolumeObserver(AVAudioSession.sharedInstance()) { values.add(it) }
        try {
            observer.start()
            observer.start()
            assertEquals(1, values.size)
            assertTrue(values.single() in 0f..1f)
        } finally {
            observer.dispose()
            observer.dispose()
        }
        // A disposed observer must not re-register or emit another initial value.
        observer.start()
        assertEquals(1, values.size)
    }

    @Test
    fun disposalBeforeRegistrationIsSafe() {
        val observer = SystemOutputVolumeObserver(AVAudioSession.sharedInstance()) {
            error("Disposed observer must not deliver volume")
        }
        observer.dispose()
        observer.start()
        observer.dispose()
    }
}
