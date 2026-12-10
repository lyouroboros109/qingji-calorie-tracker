package com.jlsw.calorietracker.ui.food

import com.jlsw.calorietracker.data.local.FoodCatalogItem
import org.junit.Assert.assertEquals
import org.junit.Test

class FoodPortionCalculatorTest {

    @Test
    fun `scales calories and macros accurately from per-100g catalog item`() {
        val rice = FoodCatalogItem(
            id = "rice",
            name = "熟米饭",
            category = "主食谷物",
            kcalPer100g = 116,
            carbsPer100g = 25.9,
            proteinPer100g = 2.6,
            fatPer100g = 0.3,
            defaultUnitLabel = "碗",
            defaultUnitGrams = 180
        )

        val bowl = FoodPortionCalculator.scaleFromPer100g(rice, 180.0)
        assertEquals(180.0, bowl.grams, 0.01)
        assertEquals(209, bowl.kcal)
        assertEquals(46.6, bowl.carbsG, 0.01)
        assertEquals(4.7, bowl.proteinG, 0.01)
        assertEquals(0.5, bowl.fatG, 0.01)
    }

    @Test
    fun `handles zero or negative grams safely`() {
        val item = FoodCatalogItem("x", "牛奶", "豆奶坚果", 65, 4.9, 3.3, 3.6, "盒", 250)
        val zero = FoodPortionCalculator.scaleFromPer100g(item, -20.0)
        assertEquals(0.0, zero.grams, 0.01)
        assertEquals(0, zero.kcal)
    }
}
