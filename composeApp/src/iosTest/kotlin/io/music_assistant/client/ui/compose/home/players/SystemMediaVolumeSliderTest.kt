@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package io.music_assistant.client.ui.compose.home.players

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import io.music_assistant.client.interop.volume.MADeliverOutputVolumeNotification
import kotlinx.cinterop.useContents
import platform.AVFAudio.AVAudioSession
import platform.Foundation.*
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SystemMediaVolumeSliderTest {
    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun transparentSliderUsesOverlayWithoutChangingNativeInteraction() {
        // A clear MPVolumeView alone cannot fix an underlay's rectangular
        // Metal cut-out. Check the actual properties passed to UIKitView too.
        val properties = systemMediaVolumeInteropProperties()
        assertTrue(properties.placedAsOverlay, "Do not clear a hole in the Compose player background")
        assertEquals(UIKitInteropInteractionMode.NonCooperative, properties.interactionMode)
        assertTrue(properties.isNativeAccessibilityEnabled)

        val view = createSystemMediaVolumeView()
        assertEquals(platform.UIKit.UIColor.clearColor, view.backgroundColor)
        assertEquals(false, view.opaque)
        assertEquals(false, view.showsRouteButton)
        assertTrue(view.showsVolumeSlider, "Keep the native system-volume slider")
    }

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
    fun objectiveCDispatchDeliversAndDisposeDropsQueuedNotification() {
        val session = AVAudioSession.sharedInstance()
        val values = mutableListOf<Float>()
        val observer = SystemOutputVolumeObserver(session) { values.add(it) }
        try {
            observer.start()
            // Exercise the formal protocol's Objective-C selector, not Kotlin dispatch.
            MADeliverOutputVolumeNotification(observer, session)
            drainMainQueue()
            assertTrue(values.size >= 2)
            assertTrue(values.all { it in 0f..1f })

            val countBeforeKvo = values.size
            session.willChangeValueForKey("outputVolume")
            session.didChangeValueForKey("outputVolume")
            drainMainQueue()
            assertTrue(values.size > countBeforeKvo, "Registered KVO observer did not receive the change")

            MADeliverOutputVolumeNotification(observer, session)
            observer.dispose()
            val countAtDisposal = values.size
            drainMainQueue()
            assertEquals(countAtDisposal, values.size)

            // After removal, a real KVO notification must not reach this observer.
            session.willChangeValueForKey("outputVolume")
            session.didChangeValueForKey("outputVolume")
            drainMainQueue()
            assertEquals(countAtDisposal, values.size)
        } finally {
            observer.dispose()
        }
    }

    private fun drainMainQueue() {
        var drained = false
        dispatch_async(dispatch_get_main_queue()) { drained = true }
        val deadline = NSDate.dateWithTimeIntervalSinceNow(2.0)
        while (!drained && deadline.timeIntervalSinceNow > 0.0) {
            NSRunLoop.mainRunLoop.runMode(NSDefaultRunLoopMode, beforeDate = deadline)
        }
        assertTrue(drained, "Main queue did not drain before the test deadline")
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
