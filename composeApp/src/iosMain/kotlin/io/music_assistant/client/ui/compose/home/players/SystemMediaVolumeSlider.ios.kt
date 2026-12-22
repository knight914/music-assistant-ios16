@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package io.music_assistant.client.ui.compose.home.players

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import io.music_assistant.client.ui.inactive
import io.music_assistant.client.ui.compose.common.icons.VolumeIcon
import io.music_assistant.client.ui.compose.common.icons.VolumeMutedIcon
import io.music_assistant.client.interop.volume.MAOutputVolumeObservingProtocol
import io.music_assistant.client.interop.volume.MAReadOutputVolume
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CValue
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRect
import platform.AVFAudio.AVAudioSession
import platform.CoreGraphics.CGRectIsEmpty
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.*
import platform.MediaPlayer.MPVolumeView
import platform.UIKit.*
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

internal actual val hasSystemMediaVolumeSlider: Boolean = true

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun SystemMediaVolumeSlider(modifier: Modifier, tint: Color) {
    val session = remember { AVAudioSession.sharedInstance() }
    val minimumTrack = remember(tint) { volumeTrackImage(tint) }
    val maximumTrack = remember(tint) { volumeTrackImage(tint.inactive()) }
    val thumb = remember(tint) { volumeThumbImage(tint) }
    var volume by remember(session) { mutableStateOf(systemVolumePercent(MAReadOutputVolume(session))) }
    DisposableEffect(session) {
        val observer = SystemOutputVolumeObserver(session) { volume = systemVolumePercent(it) }
        observer.start()
        onDispose { observer.dispose() }
    }

    // Match the remote-player row. The speaker is an indicator, not a fake mute
    // button: AVAudioSession exposes no public system-volume setter/mute API.
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = if (volume == 0) VolumeMutedIcon else VolumeIcon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = tint,
        )
        UIKitView(
            factory = ::createSystemMediaVolumeView,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            update = { view ->
                view.backgroundColor = UIColor.clearColor
                view.opaque = false
                view.tintColor = tint.toUIColor()
                // Public MPVolumeView appearance APIs only. No UISlider subview
                // lookup or programmatic writes to the system volume.
                for (state in listOf(UIControlStateNormal, UIControlStateHighlighted, UIControlStateDisabled)) {
                    view.setMinimumVolumeSliderImage(minimumTrack, forState = state)
                    view.setMaximumVolumeSliderImage(maximumTrack, forState = state)
                    view.setVolumeThumbImage(thumb, forState = state)
                }
            },
            properties = systemMediaVolumeInteropProperties(),
        )
        VolumeValue(volume = volume, style = MaterialTheme.typography.bodyMedium, color = tint)
    }
}

/** Keep Compose's player background intact underneath the transparent native slider. */
@OptIn(ExperimentalComposeUiApi::class)
internal fun systemMediaVolumeInteropProperties(): UIKitInteropProperties = UIKitInteropProperties(
    // Native slider owns drags, not the horizontal player pager.
    interactionMode = UIKitInteropInteractionMode.NonCooperative,
    isNativeAccessibilityEnabled = true,
    // Compose 1.12's default underlay clears a rectangular hole in the Metal
    // canvas, exposing the UIKit host even when MPVolumeView itself is clear.
    // Overlay placement skips that cut-out; it is not a native background color.
    placedAsOverlay = true,
)

/**
 * Pure transformation of the actual superclass rect: preserve native x/width/height
 * and center only y in row-local bounds (including a nonzero bounds origin).
 * An empty native rect means no slider geometry is available; return it unchanged,
 * not a fabricated slider or an empty rect relocated to an apparent row center.
 * This proves geometry only, not native thumb/track rendering or route availability.
 */
internal fun centerNativeVolumeSliderRect(
    bounds: CValue<CGRect>,
    nativeRect: CValue<CGRect>,
): CValue<CGRect> {
    if (CGRectIsEmpty(nativeRect)) return nativeRect
    val rowMidY = bounds.useContents { origin.y + size.height / 2.0 }
    return nativeRect.useContents {
        CGRectMake(origin.x, rowMidY - size.height / 2.0, size.width, size.height)
    }
}

/**
 * MPVolumeView still owns the slider, thumb, gestures and system-volume writes.
 * Headless simulators may supply an empty superclass rect; no fallback is created.
 * Rendered centering must also be validated on a device with a real volume route.
 */
private class RowCenteredVolumeView : MPVolumeView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0)) {
    override fun volumeSliderRectForBounds(bounds: CValue<CGRect>): CValue<CGRect> =
        centerNativeVolumeSliderRect(bounds, super.volumeSliderRectForBounds(bounds))
}

internal fun createSystemMediaVolumeView(): MPVolumeView =
    RowCenteredVolumeView().apply {
        // Route selection remains in the existing AirPlay picker.
        showsRouteButton = false
        backgroundColor = UIColor.clearColor
        opaque = false
    }

/** Owns exactly one KVO registration. Callback delivery is main-thread-only. */
internal class SystemOutputVolumeObserver internal constructor(
    private val source: NSObject,
    private val readVolume: () -> Float,
    private val enqueueDelivery: (() -> Unit) -> Unit,
    private var onVolume: ((Float) -> Unit)?,
) : NSObject(), MAOutputVolumeObservingProtocol {
    // Production always uses the real session and asynchronous main delivery.
    // Tests substitute only the source/getter/scheduler, not KVO registration
    // or Objective-C selector dispatch. This avoids pumping unrelated UIKit work.
    constructor(session: AVAudioSession, onVolume: (Float) -> Unit) : this(
        source = session,
        readVolume = { MAReadOutputVolume(session) },
        enqueueDelivery = { delivery -> dispatch_async(dispatch_get_main_queue()) { delivery() } },
        onVolume = onVolume,
    )

    private var observing = false

    fun start() {
        if (observing || onVolume == null) return
        observing = true
        source.addObserver(this, forKeyPath = OUTPUT_VOLUME, options = 0u, context = null)
        // Read after registration so a change between first render and effect
        // startup is not lost. Never change category, route or session activity.
        onVolume?.invoke(readVolume())
    }

    fun dispose() {
        // Invalidate before removal: queued main-thread deliveries become no-ops.
        onVolume = null
        if (!observing) return
        observing = false
        source.removeObserver(this, forKeyPath = OUTPUT_VOLUME)
    }

    override fun observeValueForKeyPath(
        keyPath: String?,
        ofObject: Any?,
        change: Map<Any?, *>?,
        context: COpaquePointer?,
    ) {
        if (keyPath == OUTPUT_VOLUME) {
            // KVO may arrive off-main. Read current value at delivery rather than
            // replaying stale snapshots when hardware keys are pressed rapidly.
            enqueueDelivery {
                if (observing) onVolume?.invoke(readVolume())
            }
        }
        // This final observer owns only outputVolume. NSObject's category
        // implementation is not a Kotlin super member; no other keys register here.
    }

}

private const val OUTPUT_VOLUME = "outputVolume"

private fun Color.toUIColor(): UIColor {
    val srgb = convert(ColorSpaces.Srgb)
    return UIColor(
        red = srgb.red.toDouble(), green = srgb.green.toDouble(),
        blue = srgb.blue.toDouble(), alpha = srgb.alpha.toDouble(),
    )
}

// Small resizable, transparent images reproduce the remote row's 4 pt track
// and 16 pt circular thumb while preserving MPVolumeView's native interaction.
private fun transparentImageRenderer(width: Double, height: Double): UIGraphicsImageRenderer =
    UIGraphicsImageRenderer(
        size = CGSizeMake(width, height),
        format = UIGraphicsImageRendererFormat.defaultFormat().apply { opaque = false },
    )

internal fun volumeTrackImage(color: Color): UIImage =
    transparentImageRenderer(5.0, 4.0).imageWithActions {
        color.toUIColor().setFill()
        UIBezierPath.bezierPathWithRoundedRect(CGRectMake(0.0, 0.0, 5.0, 4.0), cornerRadius = 2.0).fill()
    }.resizableImageWithCapInsets(UIEdgeInsetsMake(0.0, 2.0, 0.0, 2.0))

internal fun volumeThumbImage(color: Color): UIImage =
    transparentImageRenderer(16.0, 16.0).imageWithActions {
        color.toUIColor().setFill()
        UIBezierPath.bezierPathWithOvalInRect(CGRectMake(0.0, 0.0, 16.0, 16.0)).fill()
    }
