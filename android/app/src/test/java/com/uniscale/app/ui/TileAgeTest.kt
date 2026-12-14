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

class PlainWordingTest {
    @org.junit.Test
    fun `sleep shows hours and minutes`() {
        org.junit.Assert.assertEquals("4 h 40 m", hoursMinutes(4 * 3600L + 40 * 60))
        org.junit.Assert.assertEquals("7 h 0 m", hoursMinutes(7 * 3600L + 10))
    }

    @org.junit.Test
    fun `term search sends only the term`() {
        org.junit.Assert.assertEquals("https://www.google.com/search?q=heart+rate+variability+HRV", termSearchUrl("heart rate variability HRV"))
    }
}
