package com.jlsw.calorietracker.core.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetabolicCalculatorTest {

    @Test
    fun `male moderate maintain computes Mifflin-St Jeor BMR TDEE and macros`() {
        // BMR = 10*70 + 6.25*175 - 5*30 + 5 = 700 + 1093.75 - 150 + 5 = 1648.75 -> 1649
        // TDEE = 1648.75 * 1.55 = 2555.5625 -> 2556
        val targets = MetabolicCalculator.calculateTargets(
            gender = Gender.MALE,
            age = 30,
            heightCm = 175.0,
            weightKg = 70.0,
            activity = ActivityLevel.MODERATE,
            goal = GoalMode.MAINTAIN
        )
        assertEquals(1649, targets.bmr)
        assertEquals(2556, targets.tdee)
        assertEquals(2556, targets.calorieTarget)
        assertEquals(320, targets.carbTargetG)    // 2556 * 0.50 / 4 = 319.5 -> 320
        assertEquals(160, targets.proteinTargetG) // 2556 * 0.25 / 4 = 159.75 -> 160
        assertEquals(71, targets.fatTargetG)      // 2556 * 0.25 / 9 = 71.0 -> 71
        assertEquals(2300, targets.waterTargetMl) // 70 * 33 = 2310 -> rounded to nearest 50 = 2300
    }

    @Test
    fun `female weight loss respects safe 1200 kcal floor`() {
        val targets = MetabolicCalculator.calculateTargets(
            gender = Gender.FEMALE,
            age = 28,
            heightCm = 155.0,
            weightKg = 45.0,
            activity = ActivityLevel.SEDENTARY,
            goal = GoalMode.LOSE
        )
        assertEquals(1200, targets.calorieTarget)
        assertEquals(1500, targets.waterTargetMl) // 45*33=1485 -> clamped to 1500
    }

    @Test
    fun `male weight loss respects safe 1400 kcal floor`() {
        val targets = MetabolicCalculator.calculateTargets(
            gender = Gender.MALE,
            age = 40,
            heightCm = 160.0,
            weightKg = 52.0,
            activity = ActivityLevel.SEDENTARY,
            goal = GoalMode.LOSE
        )
        assertTrue(targets.tdee - 400 < 1400)
        assertEquals(1400, targets.calorieTarget)
    }

    @Test
    fun `heavy weight clamps water target at 3500 ml and gain adds 300 kcal`() {
        val targets = MetabolicCalculator.calculateTargets(
            gender = Gender.MALE,
            age = 25,
            heightCm = 185.0,
            weightKg = 115.0,
            activity = ActivityLevel.ACTIVE,
            goal = GoalMode.GAIN
        )
        assertEquals(targets.tdee + 300, targets.calorieTarget)
        assertEquals(3500, targets.waterTargetMl)
    }
}
