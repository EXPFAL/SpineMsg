package com.expfal.yunayu.ui.util

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SwissHapticsTest {

    @Test
    fun `all haptic tiers match spec timings amplitudes and repeat`() {
        val keyTap = swissHapticPattern(SwissHapticTier.KEY_TAP)
        assertArrayEquals(longArrayOf(10L), keyTap.timings)
        assertArrayEquals(intArrayOf(60), keyTap.amplitudes)
        assertEquals(-1, keyTap.repeat)

        val detent = swissHapticPattern(SwissHapticTier.DETENT)
        assertArrayEquals(longArrayOf(16L), detent.timings)
        assertArrayEquals(intArrayOf(120), detent.amplitudes)
        assertEquals(-1, detent.repeat)

        val saveConfirm = swissHapticPattern(SwissHapticTier.SAVE_CONFIRM)
        assertArrayEquals(longArrayOf(20L, 50L, 30L), saveConfirm.timings)
        assertArrayEquals(intArrayOf(160, 0, 220), saveConfirm.amplitudes)
        assertEquals(-1, saveConfirm.repeat)

        val warning = swissHapticPattern(SwissHapticTier.WARNING)
        assertArrayEquals(longArrayOf(15L, 40L, 15L), warning.timings)
        assertArrayEquals(intArrayOf(255, 0, 255), warning.amplitudes)
        assertEquals(-1, warning.repeat)
    }

    @Test
    fun `every tier has matching timing and amplitude lengths`() {
        SwissHapticTier.entries.forEach { tier ->
            val pattern = swissHapticPattern(tier)
            assertEquals(pattern.timings.size, pattern.amplitudes.size)
            assertEquals(-1, pattern.repeat)
        }
    }
}
