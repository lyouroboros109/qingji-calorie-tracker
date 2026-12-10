package com.jlsw.calorietracker.core.calc

import java.util.Locale

enum class EquivalentFood(
    val label: String,
    val unit: String,
    val kcalPerUnit: Double
) {
    RICE_BOWL("米饭", "碗米饭", 230.0),
    MILK_TEA("奶茶", "杯奶茶", 400.0),
    BURGER("汉堡", "个汉堡", 500.0),
    STEAMED_BUN("馒头", "个馒头", 220.0)
}

object FoodEquivalents {

    fun convert(kcal: Int, food: EquivalentFood): Double {
        if (kcal <= 0) return 0.0
        return kcal / food.kcalPerUnit
    }

    fun format(kcal: Int, food: EquivalentFood): String {
        val count = convert(kcal, food)
        return String.format(Locale.US, "≈ %.1f %s", count, food.unit)
    }
}
