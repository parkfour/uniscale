package com.uniscale.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.LocalDate

class TileAgeTest {
    @Test
    fun `age label steps from minutes to hours to days`() {
        assertEquals("just now", ageLabel(Duration.ofSeconds(30)))
        assertEquals("59m ago", ageLabel(Duration.ofMinutes(59)))
        assertEquals("47h ago", ageLabel(Duration.ofHours(47)))
        assertEquals("2d ago", ageLabel(Duration.ofHours(48)))
        assertEquals("just now", ageLabel(Duration.ofMinutes(-5)))  // clock skew never shows a negative age
    }

    @Test
    fun `day age counts calendar days`() {
        val today = LocalDate.of(2026, 12, 13)
        assertEquals("today", dayAge("2026-12-13", today))
        assertEquals("yesterday", dayAge("2026-12-12", today))
        assertEquals("37d ago", dayAge("2026-11-06", today))
        assertNull(dayAge("", today))
    }
}
