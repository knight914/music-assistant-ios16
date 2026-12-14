package io.music_assistant.client.ui.compose.home.players

import kotlin.test.Test
import kotlin.test.assertEquals

class LyricsSeekTest {
    @Test fun tapSeeksToTheLineStart() {
        assertEquals(40.0, lyricSeekSeconds(40_000L, offsetMs = 0))
    }

    @Test fun theGlobalOffsetShiftsTheSeekBack() {
        // The sheet renders line times shifted by +500 ms, so the audio timeline is 500 ms earlier.
        assertEquals(39.5, lyricSeekSeconds(40_000L, offsetMs = 500))
    }

    @Test fun aLeadingLineNeverSeeksBeforeZero() {
        assertEquals(0.0, lyricSeekSeconds(300L, offsetMs = 2_000))
    }
}
