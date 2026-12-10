package com.jlsw.calorietracker.core.calc

import org.junit.Assert.assertEquals
import org.junit.Test

class FoodEquivalentsTest {

    @Test
    fun `converts kcal to rice bowls and milk teas accurately`() {
        assertEquals(2.0, FoodEquivalents.convert(460, EquivalentFood.RICE_BOWL), 0.01)
        assertEquals("≈ 2.0 碗米饭", FoodEquivalents.format(460, EquivalentFood.RICE_BOWL))
        assertEquals(1.0, FoodEquivalents.convert(400, EquivalentFood.MILK_TEA), 0.01)
        assertEquals("≈ 1.0 杯奶茶", FoodEquivalents.format(400, EquivalentFood.MILK_TEA))
        assertEquals("≈ 1.5 个汉堡", FoodEquivalents.format(750, EquivalentFood.BURGER))
        assertEquals("≈ 1.0 个馒头", FoodEquivalents.format(220, EquivalentFood.STEAMED_BUN))
    }

    @Test
    fun `negative kcal clamps to zero`() {
        assertEquals(0.0, FoodEquivalents.convert(-150, EquivalentFood.RICE_BOWL), 0.001)
        assertEquals("≈ 0.0 碗米饭", FoodEquivalents.format(-150, EquivalentFood.RICE_BOWL))
    }
}
