package io.music_assistant.client.data.model.client

/** Playback compensation in server milliseconds. UI deltas are positive for earlier playback. */
data class PlayerDelay(
    val valueMs: Int,
    val range: IntRange,
    val higherPlaysEarlier: Boolean = true,
    val requiresReload: Boolean = false,
    val immediateApply: Boolean = true,
) {
    val canSpeedUp: Boolean get() = if (higherPlaysEarlier) valueMs < range.last else valueMs > range.first
    val canSlowDown: Boolean get() = if (higherPlaysEarlier) valueMs > range.first else valueMs < range.last

    /** Positive means speed up, independent of the server protocol's sign convention. */
    fun adjustedValue(deltaMs: Int): Int =
        (valueMs.toLong() + deltaMs.toLong() * if (higherPlaysEarlier) 1 else -1)
            .coerceIn(range.first.toLong(), range.last.toLong()).toInt()
}
