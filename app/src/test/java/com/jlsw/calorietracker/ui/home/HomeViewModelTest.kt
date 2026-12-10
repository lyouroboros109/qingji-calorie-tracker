package com.jlsw.calorietracker.ui.home

import com.jlsw.calorietracker.core.calc.EquivalentFood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeViewModelTest {

    @Test
    fun `computes remaining calories with exercise deduction enabled`() {
        val summary = HomeDashboardCalculator.compute(
            targetKcal = 1800,
            eatenKcal = 1200,
            burnedKcal = 300,
            includeExerciseInBudget = true,
            equivalentFood = EquivalentFood.RICE_BOWL
        )
        assertEquals(2100, summary.effectiveBudgetKcal)
        assertEquals(900, summary.remainingKcal)
        assertFalse(summary.isOverBudget)
        assertEquals(1200f / 2100f, summary.progressFraction, 0.01f)
        assertEquals("已摄入 ≈ 5.2 碗米饭", summary.equivalentText)
    }

    @Test
    fun `computes remaining calories with exercise deduction disabled`() {
        val summary = HomeDashboardCalculator.compute(
            targetKcal = 1800,
            eatenKcal = 1200,
            burnedKcal = 300,
            includeExerciseInBudget = false,
            equivalentFood = EquivalentFood.MILK_TEA
        )
        assertEquals(1800, summary.effectiveBudgetKcal)
        assertEquals(600, summary.remainingKcal)
        assertFalse(summary.isOverBudget)
        assertEquals("已摄入 ≈ 3.0 杯奶茶", summary.equivalentText)
    }

    @Test
    fun `marks over budget and clamps progress ring at 1f`() {
        val summary = HomeDashboardCalculator.compute(
            targetKcal = 1800,
            eatenKcal = 2150,
            burnedKcal = 50,
            includeExerciseInBudget = true,
            equivalentFood = EquivalentFood.BURGER
        )
        assertEquals(-300, summary.remainingKcal)
        assertTrue(summary.isOverBudget)
        assertEquals(1f, summary.progressFraction, 0.001f)
    }
}
