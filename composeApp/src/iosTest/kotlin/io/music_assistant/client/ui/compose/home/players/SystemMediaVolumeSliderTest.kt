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
    fun pureGeometryCentersNonemptyNativeRectWithoutChangingNativeInsetsOrSize() {
        // Explicit input/expected tuples, not MPVolumeView availability assumptions.
        // Bounds x/y need not be zero; native x is already in bounds coordinates.
        data class Case(val bounds: List<Double>, val native: List<Double>, val expected: List<Double>)
        val cases = listOf(
            Case(listOf(0.0, 0.0, 200.0, 36.0), listOf(8.0, 2.0, 180.0, 20.0), listOf(8.0, 8.0, 180.0, 20.0)),
            Case(listOf(0.0, 0.0, 320.0, 48.0), listOf(12.0, -3.0, 284.0, 16.0), listOf(12.0, 16.0, 284.0, 16.0)),
            Case(listOf(0.0, 0.0, 160.0, 36.0), listOf(3.0, 10.0, 150.0, 24.0), listOf(3.0, 6.0, 150.0, 24.0)),
            Case(listOf(40.0, 70.0, 200.0, 60.0), listOf(47.0, 71.0, 178.0, 18.0), listOf(47.0, 91.0, 178.0, 18.0)),
            Case(listOf(-30.0, -20.0, 120.0, 35.0), listOf(-25.0, 9.0, 111.0, 15.0), listOf(-25.0, -10.0, 111.0, 15.0)),
            Case(listOf(2.5, 7.25, 101.5, 37.5), listOf(6.25, 0.0, 91.0, 15.5), listOf(6.25, 18.25, 91.0, 15.5)),
            // Taller native geometry is centered, not clamped or rescaled.
            Case(listOf(0.0, 5.0, 100.0, 10.0), listOf(4.0, 0.0, 92.0, 20.0), listOf(4.0, 0.0, 92.0, 20.0)),
        )
        for ((bounds, native, expected) in cases) {
            val result = centerNativeVolumeSliderRect(bounds.toRect(), native.toRect())
            assertRectFields(expected, result)
            result.useContents {
                assertEquals(bounds[1] + bounds[3] / 2.0, origin.y + size.height / 2.0, 0.000001)
            }
            // Repeated layout must not accumulate offsets.
            assertRectFields(expected, centerNativeVolumeSliderRect(bounds.toRect(), result))
        }
    }

    @Test
    fun pureGeometryLeavesEmptyNativeRectsUnchangedInsteadOfInventingSlider() {
        val bounds = platform.CoreGraphics.CGRectMake(40.0, 70.0, 200.0, 60.0)
        for (empty in listOf(
            listOf(0.0, 0.0, 0.0, 0.0),
            listOf(7.0, 9.0, 0.0, 16.0),
            listOf(-3.0, -5.0, 80.0, 0.0),
            listOf(4.0, 6.0, 0.0, 0.0),
        )) {
            val result = centerNativeVolumeSliderRect(bounds, empty.toRect())
            assertRectFields(empty, result)
            assertTrue(platform.CoreGraphics.CGRectIsEmpty(result), "No native rect must remain no slider")
        }
    }

    @Test
    fun productionLayoutHookAppliesGeometryPolicyToActualSuperclassResponse() = onMainThread {
        // This is hook wiring/empty-response policy coverage, NOT a rendered
        // slider/track/thumb test. Both views can return EMPTY in headless iOS.
        // Compare every field unconditionally: do not skip if native is absent,
        // assert a synthetic slider, or claim a native rendered-center pass.
        val view = createSystemMediaVolumeView()
        val reference = platform.MediaPlayer.MPVolumeView(
            frame = platform.CoreGraphics.CGRectMake(0.0, 0.0, 0.0, 0.0),
        ).apply { showsRouteButton = false }
        for ((width, height) in listOf(200.0 to 36.0, 320.0 to 48.0, 160.0 to 36.0)) {
            val bounds = platform.CoreGraphics.CGRectMake(0.0, 0.0, width, height)
            view.setFrame(bounds)
            reference.setFrame(bounds)
            val nativeRect = reference.volumeSliderRectForBounds(bounds)
            val expected = centerNativeVolumeSliderRect(bounds, nativeRect)
            val actual = view.volumeSliderRectForBounds(bounds)
            assertRectFields(expected.useContents { listOf(origin.x, origin.y, size.width, size.height) }, actual)
            assertEquals(platform.CoreGraphics.CGRectIsEmpty(nativeRect), platform.CoreGraphics.CGRectIsEmpty(actual),
                "Production must not fabricate geometry when the superclass returns EMPTY")
        }
    }

    private fun List<Double>.toRect() = platform.CoreGraphics.CGRectMake(this[0], this[1], this[2], this[3])

    private fun assertRectFields(expected: List<Double>, actual: kotlinx.cinterop.CValue<platform.CoreGraphics.CGRect>) {
        actual.useContents {
            assertEquals(expected[0], origin.x, 0.000001, "x / native horizontal inset")
            assertEquals(expected[1], origin.y, 0.000001, "y")
            assertEquals(expected[2], size.width, 0.000001, "width")
            assertEquals(expected[3], size.height, 0.000001, "height")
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
