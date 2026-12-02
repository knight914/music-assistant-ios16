package io.music_assistant.client.ui.compose.home.players

import kotlin.test.Test
import kotlin.test.assertEquals

class SystemVolumePercentTest {
    @Test
    fun convertsSystemOutputToRemoteRowScale() {
        assertEquals(0, systemVolumePercent(0f))
        assertEquals(46, systemVolumePercent(0.46f))
        assertEquals(50, systemVolumePercent(0.5f))
        assertEquals(100, systemVolumePercent(1f))
    }

    @Test
    fun roundsInsteadOfTruncating() {
        assertEquals(46, systemVolumePercent(0.456f))
        assertEquals(45, systemVolumePercent(0.454f))
    }

    @Test
    fun clampsOutOfRangeAndNonFiniteValues() {
        assertEquals(0, systemVolumePercent(-0.1f))
        assertEquals(100, systemVolumePercent(1.1f))
        assertEquals(0, systemVolumePercent(Float.NaN))
        assertEquals(0, systemVolumePercent(Float.NEGATIVE_INFINITY))
        assertEquals(100, systemVolumePercent(Float.POSITIVE_INFINITY))
    }
}
