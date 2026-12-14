package com.uniscale.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BpLevelTest {
    @Test
    fun `AHA bands, highest band wins`() {
        assertEquals(BpLevel.NORMAL, bpLevel(115, 75))
        assertEquals(BpLevel.ELEVATED, bpLevel(125, 75))
        assertEquals(BpLevel.STAGE1, bpLevel(128, 84))   // diastolic alone lifts it
        assertEquals(BpLevel.STAGE2, bpLevel(128, 94))
        assertEquals(BpLevel.STAGE2, bpLevel(145, 70))
        assertEquals(BpLevel.LOW, bpLevel(88, 58))
    }

    @Test
    fun `resting HR in the 40s is not flagged`() {
        assertFalse(restingHrOutOfRange(45))
        assertFalse(restingHrOutOfRange(69))
        assertTrue(restingHrOutOfRange(38))
        assertTrue(restingHrOutOfRange(105))
    }
}
