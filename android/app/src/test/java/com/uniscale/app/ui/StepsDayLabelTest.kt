package com.uniscale.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StepsDayLabelTest {
    @Test
    fun `names the day when the watch data is not today's`() {
        val today = LocalDate.of(2026, 12, 13)
        assertEquals("steps today", stepsDayLabel(today, today))
        assertEquals("steps yesterday", stepsDayLabel(today.minusDays(1), today))
        assertEquals("steps on Nov 6", stepsDayLabel(LocalDate.of(2026, 11, 6), today))
    }
}
