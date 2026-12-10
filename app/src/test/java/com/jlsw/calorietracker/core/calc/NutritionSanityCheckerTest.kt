package com.jlsw.calorietracker.core.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionSanityCheckerTest {

    @Test
    fun `leaves consistent meal item unchanged`() {
        // 4*46.6 + 4*4.7 + 9*0.5 = 186.4 + 18.8 + 4.5 = 209.7 vs 209 (within 25%)
        val result = NutritionSanityChecker.sanitize(
            grams = 180.0,
            kcal = 209,
            carbsG = 46.6,
            proteinG = 4.7,
            fatG = 0.5
        )
        assertEquals(209, result.kcal)
        assertFalse(result.adjustedBySanityCheck)
    }

    @Test
    fun `reconciles kcal when macro energy differs by more than 25 percent`() {
        // macroKcal = 4*10 + 4*15 + 9*8 = 40 + 60 + 72 = 172 vs reported 600
        val result = NutritionSanityChecker.sanitize(
            grams = 150.0,
            kcal = 600,
            carbsG = 10.0,
            proteinG = 15.0,
            fatG = 8.0
        )
        assertEquals(172, result.kcal)
        assertTrue(result.adjustedBySanityCheck)
        assertNotNull(result.sanityNote)
    }

    @Test
    fun `clamps kcal exceeding physical 9 kcal per gram fat ceiling`() {
        val result = NutritionSanityChecker.sanitize(
            grams = 100.0,
            kcal = 1350,
            carbsG = 0.0,
            proteinG = 0.0,
            fatG = 150.0
        )
        assertEquals(900, result.kcal)
        assertTrue(result.fatG <= 100.1)
        assertTrue(result.adjustedBySanityCheck)
    }

    @Test
    fun `keeps zero calorie beverage intact without divide by zero`() {
        val result = NutritionSanityChecker.sanitize(
            grams = 500.0,
            kcal = 0,
            carbsG = 0.0,
            proteinG = 0.0,
            fatG = 0.0
        )
        assertEquals(0, result.kcal)
        assertFalse(result.adjustedBySanityCheck)
    }

    @Test
    fun `scales nutrition linearly by grams and falls back to multiplier when grams is zero`() {
        val base = NutritionSnapshot(
            grams = 200.0,
            kcal = 300,
            carbsG = 40.0,
            proteinG = 20.0,
            fatG = 6.0
        )
        val half = NutritionSanityChecker.scaleByGrams(base, 100.0)
        assertEquals(100.0, half.grams, 0.01)
        assertEquals(150, half.kcal)
        assertEquals(20.0, half.carbsG, 0.01)
        assertEquals(10.0, half.proteinG, 0.01)
        assertEquals(3.0, half.fatG, 0.01)

        val gramless = NutritionSnapshot(
            grams = 0.0,
            kcal = 200,
            carbsG = 20.0,
            proteinG = 10.0,
            fatG = 8.0
        )
        val oneHalf = NutritionSanityChecker.scaleByMultiplier(gramless, 1.5)
        assertEquals(0.0, oneHalf.grams, 0.01)
        assertEquals(300, oneHalf.kcal)
        assertEquals(30.0, oneHalf.carbsG, 0.01)
    }
}
