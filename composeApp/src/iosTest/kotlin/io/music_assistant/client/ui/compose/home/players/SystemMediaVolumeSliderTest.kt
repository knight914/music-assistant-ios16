@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package io.music_assistant.client.ui.compose.home.players

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import io.music_assistant.client.interop.volume.MADeliverOutputVolumeNotification
import io.music_assistant.client.interop.volume.MAOutputVolumeSourceProtocol
import kotlinx.cinterop.autoreleasepool
import kotlinx.cinterop.useContents
import platform.AVFAudio.AVAudioSession
import platform.Foundation.*
import platform.darwin.NSObject
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_sync
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SystemMediaVolumeSliderTest {
    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun transparentSliderUsesOverlayWithoutChangingNativeInteraction() = onMainThread {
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
    fun nativeTrackAndThumbStayCenteredInVolumeRowAfterResize() = onMainThread {
        val view = createSystemMediaVolumeView()
        val row = platform.UIKit.UIView()
        row.addSubview(view)
        val reference = platform.MediaPlayer.MPVolumeView(
            frame = platform.CoreGraphics.CGRectMake(0.0, 0.0, 0.0, 0.0),
        ).apply { showsRouteButton = false }
        try {
            view.setMinimumVolumeSliderImage(volumeTrackImage(Color.Red), platform.UIKit.UIControlStateNormal)
            view.setMaximumVolumeSliderImage(volumeTrackImage(Color.Gray), platform.UIKit.UIControlStateNormal)
            view.setVolumeThumbImage(volumeThumbImage(Color.Red), platform.UIKit.UIControlStateNormal)

            // Read native geometry only. Never set a native slider's frame/value
            // or depend on private class names: MPVolumeView owns all mutations.
            fun sliders(parent: platform.UIKit.UIView): List<platform.UIKit.UISlider> =
                parent.subviews.filterIsInstance<platform.UIKit.UIView>().flatMap {
                    if (it is platform.UIKit.UISlider) listOf(it) else sliders(it)
                }

            for ((width, height) in listOf(200.0 to 36.0, 320.0 to 48.0, 160.0 to 36.0)) {
                row.setFrame(platform.CoreGraphics.CGRectMake(0.0, 0.0, width, height))
                view.setFrame(row.bounds)
                view.setNeedsLayout()
                row.layoutIfNeeded()
                view.layoutIfNeeded()
                val expectedCenter = row.bounds.useContents { origin.y + size.height / 2.0 }
                val rect = view.volumeSliderRectForBounds(view.bounds)
                val defaultRect = reference.volumeSliderRectForBounds(view.bounds)
                assertEquals(defaultRect.useContents { origin.x }, rect.useContents { origin.x })
                assertEquals(defaultRect.useContents { size.width }, rect.useContents { size.width })
                assertEquals(defaultRect.useContents { size.height }, rect.useContents { size.height })
                assertEquals(expectedCenter, rect.useContents { origin.y + size.height / 2.0 }, 0.5)

                val slider = sliders(view).single()
                slider.layoutIfNeeded()
                val track = slider.trackRectForBounds(slider.bounds)
                val thumb = slider.thumbRectForBounds(slider.bounds, trackRect = track, value = slider.value)
                for ((name, nativeRect) in listOf("track" to track, "thumb" to thumb)) {
                    val rowRect = row.convertRect(nativeRect, fromView = slider)
                    assertEquals(expectedCenter, rowRect.useContents { origin.y + size.height / 2.0 }, 0.5,
                        "Native $name must share the speaker/value row center at ${width}x$height")
                }
            }
        } finally {
            view.removeFromSuperview()
        }
    }

    @Test
    fun appearanceAssetsMatchRemoteRowDimensions() = onMainThread {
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
    fun observationStartsOnceAndDisposesIdempotently() = onMainThread {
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
    fun objectiveCDispatchDeliversAndDisposeDropsQueuedNotification() = onMainThread {
        val source = TestOutputVolumeSource()
        assertEquals(0.25f, (source.valueForKey("outputVolume") as NSNumber).floatValue,
            "The fixture must expose a real Objective-C getter to Foundation KVC")
        val deliveries = mutableListOf<() -> Unit>()
        val values = mutableListOf<Float>()
        val observer = SystemOutputVolumeObserver(
            source = source,
            readVolume = { source.outputVolume() },
            enqueueDelivery = { deliveries.add(it) },
            onVolume = { values.add(it) },
        )
        fun deliverPending() {
            val pending = deliveries.toList()
            deliveries.clear()
            pending.forEach { it() }
        }
        try {
            observer.start()
            assertEquals(listOf(0.25f), values)
            // Exercise the actual ObjC selector, not a direct Kotlin callback.
            MADeliverOutputVolumeNotification(observer, source)
            assertEquals(1, deliveries.size)
            assertEquals(1, values.size, "Selector delivery must remain asynchronous")
            deliverPending()
            assertEquals(listOf(0.25f, 0.25f), values)

            // Foundation really registers and calls the ObjC selector. Only the
            // test-owned object is changed; never synthesize session-wide KVO.
            source.changeVolume(0.5f)
            assertEquals(1, deliveries.size, "Registered KVO observer did not receive the change")
            source.changeVolume(0.75f)
            assertEquals(2, deliveries.size)
            deliverPending()
            assertEquals(listOf(0.25f, 0.25f, 0.75f, 0.75f), values,
                "Queued callbacks must read the latest value, not stale snapshots")

            source.changeVolume(0.9f)
            MADeliverOutputVolumeNotification(observer, source)
            assertEquals(2, deliveries.size, "Queue both real KVO and selector delivery before disposal")
            observer.dispose()
            val countAtDisposal = values.size
            deliverPending()
            assertEquals(countAtDisposal, values.size)

            source.changeVolume(0.1f)
            assertTrue(deliveries.isEmpty(), "Removal must unregister KVO, not just mute callbacks")
            observer.start()
            assertEquals(countAtDisposal, values.size)
        } finally {
            observer.dispose()
        }
    }

    // No nested main RunLoop and no dispatch_sync to the current main thread.
    // Capture failures inside the native block so assertions reach kotlin.test
    // rather than escaping an Objective-C/dispatch boundary.
    private fun onMainThread(block: () -> Unit) {
        if (NSThread.isMainThread) {
            autoreleasepool { block() }
        } else {
            var failure: Throwable? = null
            dispatch_sync(dispatch_get_main_queue()) {
                try {
                    autoreleasepool { block() }
                } catch (caught: Throwable) {
                    failure = caught
                }
            }
            failure?.let { throw it }
        }
    }

    @Test
    fun disposalBeforeRegistrationIsSafe() = onMainThread {
        val observer = SystemOutputVolumeObserver(AVAudioSession.sharedInstance()) {
            error("Disposed observer must not deliver volume")
        }
        observer.dispose()
        observer.start()
        observer.dispose()
    }
}

// The formal protocol exports a real Objective-C getter for Foundation KVC.
// A Kotlin-only property would not exercise that interoperability boundary.
private class TestOutputVolumeSource : NSObject(), MAOutputVolumeSourceProtocol {
    private var value = 0.25f

    override fun outputVolume(): Float = value

    fun changeVolume(newValue: Float) {
        willChangeValueForKey("outputVolume")
        value = newValue
        didChangeValueForKey("outputVolume")
    }
}
