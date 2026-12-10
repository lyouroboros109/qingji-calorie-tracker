package com.jlsw.calorietracker.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SevenDayStripBuilderTest {

    @Test
    fun `builds 7 consecutive days ending today with progress fractions and selection`() {
        val today = LocalDate.of(2026, 12, 10) // Thursday
        val selected = LocalDate.of(2026, 12, 8).toString()
        val kcalMap = mapOf(
            "2026-12-08" to 1200,
            "2026-12-10" to 2100
        )

        val strip = SevenDayStripBuilder.build(
            today = today,
            selectedDate = selected,
            kcalByDate = kcalMap,
            targetKcal = 1800
        )

        assertEquals(7, strip.size)
        assertEquals("2026-12-04", strip.first().date)
        assertEquals("2026-12-10", strip.last().date)
        assertEquals("四", strip.last().weekdayLabel)
        assertEquals(10, strip.last().dayOfMonth)
        assertTrue(strip.last().isToday)
        assertFalse(strip.last().isSelected)
        assertTrue(strip.last().isOverBudget)
        assertEquals(1f, strip.last().progressFraction, 0.001f)

        val dec8 = strip.first { it.date == "2026-12-08" }
        assertTrue(dec8.isSelected)
        assertFalse(dec8.isToday)
        assertFalse(dec8.isOverBudget)
        assertEquals(1200f / 1800f, dec8.progressFraction, 0.01f)

        val emptyDay = strip.first { it.date == "2026-12-05" }
        assertEquals(0, emptyDay.eatenKcal)
        assertEquals(0f, emptyDay.progressFraction, 0.001f)
    }
}
