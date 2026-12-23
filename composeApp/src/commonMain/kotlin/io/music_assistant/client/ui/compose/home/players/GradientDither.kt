package io.music_assistant.client.ui.compose.home.players

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode

/**
 * A tiled white-noise brush, meant to be drawn over a large gradient at ~2 % alpha.
 *
 * An 8-bit vertical gradient across a full screen shows visible steps, and dark mode hides them
 * least: the player background runs from a neutral surface to the artwork's colour, a long ramp
 * with only a few levels between the stops. A sub-percent noise layer breaks those edges up
 * without changing the colour or the layout, which is cheaper and more portable than a shader.
 */
@Composable
internal fun rememberGradientDither(): Brush = remember {
    val size = 64
    val image = ImageBitmap(size, size)
    val canvas = Canvas(image)
    val paint = Paint()
    // Deterministic LCG: the same tile every launch, so the background never shimmers.
    var seed = 0x2545F491
    for (y in 0 until size) {
        for (x in 0 until size) {
            seed = seed * 1103515245 + 12345
            val level = (seed ushr 16) and 0xFF
            paint.color = Color.White.copy(alpha = level / 255f)
            canvas.drawRect(x.toFloat(), y.toFloat(), x + 1f, y + 1f, paint)
        }
    }
    ShaderBrush(ImageShader(image, TileMode.Repeated, TileMode.Repeated))
}
