package com.jlsw.calorietracker.core.calc

import kotlin.math.abs
import kotlin.math.roundToInt

data class NutritionSnapshot(
    val grams: Double,
    val kcal: Int,
    val carbsG: Double,
    val proteinG: Double,
    val fatG: Double,
    val adjustedBySanityCheck: Boolean = false,
    val sanityNote: String? = null
)

object NutritionSanityChecker {

    private const val MAX_KCAL_PER_GRAM = 9.0
    private const val MACRO_DEVIATION_THRESHOLD = 0.25

    fun sanitize(
        grams: Double,
        kcal: Int,
        carbsG: Double,
        proteinG: Double,
        fatG: Double
    ): NutritionSnapshot {
        val cleanGrams = grams.coerceAtLeast(0.0)
        var cleanKcal = kcal.coerceAtLeast(0)
        var cleanCarbs = carbsG.coerceAtLeast(0.0)
        var cleanProtein = proteinG.coerceAtLeast(0.0)
        var cleanFat = fatG.coerceAtLeast(0.0)
        var adjusted = false
        val notes = mutableListOf<String>()

        // 1. Macro energy balance check: 4*C + 4*P + 9*F
        val macroKcal = 4.0 * cleanCarbs + 4.0 * cleanProtein + 9.0 * cleanFat
        if (macroKcal > 0.0) {
            val deviation = abs(cleanKcal - macroKcal) / macroKcal
            if (deviation > MACRO_DEVIATION_THRESHOLD) {
                cleanKcal = macroKcal.roundToInt()
                adjusted = true
                notes += "已按三大营养素能量守恒校正热量"
            }
        }

        // 2. Physical energy density ceiling: pure fat is ~9 kcal/g
        if (cleanGrams > 0.0) {
            val maxPossibleKcal = cleanGrams * MAX_KCAL_PER_GRAM
            if (cleanKcal > maxPossibleKcal) {
                val scale = maxPossibleKcal / cleanKcal.toDouble()
                cleanKcal = maxPossibleKcal.roundToInt()
                cleanCarbs = round1(cleanCarbs * scale)
                cleanProtein = round1(cleanProtein * scale)
                cleanFat = round1(cleanFat * scale)
                adjusted = true
                notes += "热量密度超出物理上限，已自动修正，请复核克重"
            }
        }

        return NutritionSnapshot(
            grams = round1(cleanGrams),
            kcal = cleanKcal,
            carbsG = round1(cleanCarbs),
            proteinG = round1(cleanProtein),
            fatG = round1(cleanFat),
            adjustedBySanityCheck = adjusted,
            sanityNote = notes.takeIf { it.isNotEmpty() }?.joinToString("；")
        )
    }

    fun scaleByGrams(base: NutritionSnapshot, newGrams: Double): NutritionSnapshot {
        val targetGrams = newGrams.coerceAtLeast(0.0)
        if (base.grams <= 0.0) {
            return base.copy(grams = round1(targetGrams))
        }
        val ratio = targetGrams / base.grams
        return NutritionSnapshot(
            grams = round1(targetGrams),
            kcal = (base.kcal * ratio).roundToInt(),
            carbsG = round1(base.carbsG * ratio),
            proteinG = round1(base.proteinG * ratio),
            fatG = round1(base.fatG * ratio),
            adjustedBySanityCheck = base.adjustedBySanityCheck,
            sanityNote = base.sanityNote
        )
    }

    fun scaleByMultiplier(base: NutritionSnapshot, multiplier: Double): NutritionSnapshot {
        val safeMult = multiplier.coerceAtLeast(0.0)
        return NutritionSnapshot(
            grams = if (base.grams > 0.0) round1(base.grams * safeMult) else 0.0,
            kcal = (base.kcal * safeMult).roundToInt(),
            carbsG = round1(base.carbsG * safeMult),
            proteinG = round1(base.proteinG * safeMult),
            fatG = round1(base.fatG * safeMult),
            adjustedBySanityCheck = base.adjustedBySanityCheck,
            sanityNote = base.sanityNote
        )
    }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0
}
