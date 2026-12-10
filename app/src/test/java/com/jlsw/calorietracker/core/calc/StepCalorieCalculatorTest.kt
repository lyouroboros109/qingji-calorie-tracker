package com.jlsw.calorietracker.core.calc

import org.junit.Assert.assertEquals
import org.junit.Test

class StepCalorieCalculatorTest {

    @Test
    fun `computes step calories using weight based formula`() {
        // 10000 * 65 * 0.00055 = 357.5 -> 358
        assertEquals(358, StepCalorieCalculator.computeStepKcal(10_000, 65.0))
        assertEquals(0, StepCalorieCalculator.computeStepKcal(0, 65.0))
    }

    @Test
    fun `first reading on new day establishes baseline with zero steps`() {
        val result = StepCalorieCalculator.applyReading(
            existingDate = null,
            todayDate = "2026-12-10",
            existingSteps = 0,
            lastSensorTotal = null,
            currentSensorTotal = 15_000L,
            weightKg = 65.0
        )
        assertEquals(0, result.steps)
        assertEquals(0, result.burnedKcal)
        assertEquals(15_000L, result.lastSensorTotal)
    }

    @Test
    fun `same day increments steps normally and handles device reboot`() {
        val normal = StepCalorieCalculator.applyReading(
            existingDate = "2026-12-10",
            todayDate = "2026-12-10",
            existingSteps = 1_000,
            lastSensorTotal = 16_000L,
            currentSensorTotal = 18_500L,
            weightKg = 60.0
        )
        assertEquals(3_500, normal.steps)
        assertEquals(18_500L, normal.lastSensorTotal)

        // Device rebooted: sensor total dropped below lastSensorTotal to 800
        val rebooted = StepCalorieCalculator.applyReading(
            existingDate = "2026-12-10",
            todayDate = "2026-12-10",
            existingSteps = 3_500,
            lastSensorTotal = 18_500L,
            currentSensorTotal = 800L,
            weightKg = 60.0
        )
        assertEquals(4_300, rebooted.steps)
        assertEquals(800L, rebooted.lastSensorTotal)
    }

    @Test
    fun `crossing into new day resets today steps to zero with fresh baseline`() {
        val nextDay = StepCalorieCalculator.applyReading(
            existingDate = "2026-12-09",
            todayDate = "2026-12-10",
            existingSteps = 8_200,
            lastSensorTotal = 25_000L,
            currentSensorTotal = 32_000L,
            weightKg = 65.0
        )
        assertEquals(0, nextDay.steps)
        assertEquals(32_000L, nextDay.lastSensorTotal)
    }
}
