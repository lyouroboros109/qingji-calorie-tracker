package com.jlsw.calorietracker.core.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseMetCalculatorTest {

    @Test
    fun `computes dynamic kcal from MET weight and duration`() {
        // Running MET 7.0, 60kg, 30 min -> 7.0 * 60 * 0.5 * 1.05 = 220.5 -> 221
        val kcal = ExerciseMetCalculator.computeKcal(met = 7.0, weightKg = 60.0, durationMinutes = 30)
        assertEquals(221, kcal)
        assertEquals(0, ExerciseMetCalculator.computeKcal(7.0, 60.0, 0))
    }

    @Test
    fun `provides at least 18 built in exercises`() {
        assertTrue(ExerciseMetCalculator.PRESETS.size >= 18)
        assertTrue(ExerciseMetCalculator.PRESETS.any { it.name == "慢跑" && it.met > 6.0 })
    }
}
