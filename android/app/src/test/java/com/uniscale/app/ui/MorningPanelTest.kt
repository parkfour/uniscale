package com.uniscale.app.ui

import com.uniscale.app.model.BloodPressureData
import com.uniscale.app.model.SleepData
import com.uniscale.app.model.WeightData
import com.uniscale.app.sync.Dose
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class MorningPanelTest {
    private val now = ZonedDateTime.of(2026, 12, 13, 7, 30, 0, 0, ZoneId.of("America/Chicago"))
    private fun at(h: Int, daysAgo: Long = 0) = now.minusDays(daysAgo).withHour(h).toInstant()
    private fun dose(name: String, slot: String?, taken: Boolean) =
        Dose(name, 1.0, "cap", "", "daily", slot, "", if (taken) "07:00" else null)

    @Test
    fun `window is 04_00 to 10_00 local`() {
        assertFalse(isMorning(3)); assertTrue(isMorning(4)); assertTrue(isMorning(9)); assertFalse(isMorning(10))
    }

    @Test
    fun `today's readings are shown with change and BP level`() {
        val cells = morningCells(
            WeightData(weightKg = 62.4f, weightLb = 137.5f, timestamp = at(7), deviceName = "s"),
            WeightData(weightKg = 62.0f, weightLb = 136.7f, timestamp = at(7, 1), deviceName = "s"),
            "lb",
            BloodPressureData(128, 94, 91, timestamp = at(7), deviceName = "bp"),
            SleepData(date = "2026-12-13", durationSeconds = 4 * 3600 + 40 * 60, deviceSleepScore = 57),
            listOf(dose("Multivitamin", "breakfast", true), dose("D3", "wake", false), dose("Mg", "bed", false)),
            now
        )
        assertEquals(listOf("137.5 lb", "128/94", "4 h 40 m", "1 of 2"), cells.map { it.value })
        assertEquals("+0.8 lb vs last", cells[0].sub)
        assertEquals("${BpLevel.STAGE2.label} · pulse 91", cells[1].sub)
        assertEquals("Next: D3", cells[3].sub)
        assertTrue(cells.none { it.pending })
    }

    @Test
    fun `old readings say not yet today and no doses cell without morning doses`() {
        val cells = morningCells(
            WeightData(weightKg = 62.4f, weightLb = 137.5f, timestamp = at(7, 2), deviceName = "s"), null, "lb",
            null,
            SleepData(date = "2026-12-10", durationSeconds = 3600),
            listOf(dose("Mg", "bed", false)),
            now
        )
        assertEquals(listOf("Not weighed yet today", "Not taken yet today", "No data for last night"), cells.map { it.value })
        assertEquals("Last: 137.5 lb, 2d ago", cells[0].sub)
        assertTrue(cells.all { it.pending })
    }
}
