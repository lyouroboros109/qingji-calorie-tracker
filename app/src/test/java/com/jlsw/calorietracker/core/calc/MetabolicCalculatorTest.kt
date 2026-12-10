package com.jlsw.calorietracker.core.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MetabolicCalculatorTest {

    @Test
    fun `male moderate maintain computes Mifflin-St Jeor BMR TDEE and macros`() {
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
        assertEquals(320, targets.carbTargetG)
        assertEquals(160, targets.proteinTargetG)
        assertEquals(71, targets.fatTargetG)
        assertEquals(2300, targets.waterTargetMl)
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
        assertEquals(1500, targets.waterTargetMl)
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

    @Test
    fun `loss pace applies gentle standard and strict deficits cleanly`() {
        val gentle = MetabolicCalculator.calculateTargets(
            Gender.MALE, 30, 175.0, 75.0, ActivityLevel.MODERATE, GoalMode.LOSE, lossPace = LossPace.GENTLE
        )
        val standard = MetabolicCalculator.calculateTargets(
            Gender.MALE, 30, 175.0, 75.0, ActivityLevel.MODERATE, GoalMode.LOSE, lossPace = LossPace.STANDARD
        )
        val strict = MetabolicCalculator.calculateTargets(
            Gender.MALE, 30, 175.0, 75.0, ActivityLevel.MODERATE, GoalMode.LOSE, lossPace = LossPace.STRICT
        )
        assertEquals(gentle.tdee - 250, gentle.calorieTarget)
        assertEquals(standard.tdee - 400, standard.calorieTarget)
        assertEquals(strict.tdee - 550, strict.calorieTarget)
    }

    @Test
    fun `estimates goal days and computes Chinese adult BMI categories`() {
        // Lose 5 kg at 500 kcal/day -> 5 * 7700 / 500 = 77 days
        assertEquals(77, MetabolicCalculator.estimateGoalDays(65.0, 60.0, dailyDeltaKcal = -500))
        // Already at target -> 0 days
        assertEquals(0, MetabolicCalculator.estimateGoalDays(60.0, 60.0, dailyDeltaKcal = -400))
        // Opposite direction -> null
        assertNull(MetabolicCalculator.estimateGoalDays(65.0, 60.0, dailyDeltaKcal = 300))

        val normal = MetabolicCalculator.calculateBmi(60.0, 170.0)
        assertEquals(20.8, normal.value, 0.1)
        assertEquals(BmiCategory.NORMAL, normal.category)

        assertEquals(BmiCategory.UNDERWEIGHT, MetabolicCalculator.calculateBmi(48.0, 170.0).category)
        assertEquals(BmiCategory.OVERWEIGHT, MetabolicCalculator.calculateBmi(75.0, 170.0).category)
        assertEquals(BmiCategory.OBESE, MetabolicCalculator.calculateBmi(85.0, 170.0).category)
    }
}
