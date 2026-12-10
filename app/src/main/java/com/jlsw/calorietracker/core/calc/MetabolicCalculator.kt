package com.jlsw.calorietracker.core.calc

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

enum class Gender(val label: String) {
    MALE("男"),
    FEMALE("女")
}

enum class ActivityLevel(val factor: Double, val label: String) {
    SEDENTARY(1.2, "久坐少动"),
    LIGHT(1.375, "轻度活动"),
    MODERATE(1.55, "中度活动"),
    ACTIVE(1.725, "高度活跃")
}

enum class GoalMode(val deltaKcal: Int, val label: String) {
    LOSE(-400, "减脂"),
    MAINTAIN(0, "维持"),
    GAIN(300, "增肌")
}

enum class LossPace(val deficitKcal: Int, val label: String, val weeklyKgHint: String) {
    GENTLE(250, "佛系减脂", "约 0.25kg/周"),
    STANDARD(400, "标准减脂", "约 0.4kg/周"),
    STRICT(550, "严格减脂", "约 0.55kg/周")
}

enum class BmiCategory(val label: String) {
    UNDERWEIGHT("偏瘦"),
    NORMAL("正常"),
    OVERWEIGHT("超重"),
    OBESE("肥胖")
}

data class BmiResult(
    val value: Double,
    val category: BmiCategory
)

data class DailyTargets(
    val bmr: Int,
    val tdee: Int,
    val calorieTarget: Int,
    val carbTargetG: Int,
    val proteinTargetG: Int,
    val fatTargetG: Int,
    val waterTargetMl: Int
)

object MetabolicCalculator {

    private const val KCAL_PER_KG_FAT = 7700.0

    fun calculateTargets(
        gender: Gender,
        age: Int,
        heightCm: Double,
        weightKg: Double,
        activity: ActivityLevel,
        goal: GoalMode,
        carbRatioPct: Int = 50,
        proteinRatioPct: Int = 25,
        fatRatioPct: Int = 25,
        lossPace: LossPace = LossPace.STANDARD
    ): DailyTargets {
        val genderOffset = if (gender == Gender.MALE) 5.0 else -161.0
        val rawBmr = 10.0 * weightKg + 6.25 * heightCm - 5.0 * age + genderOffset
        val rawTdee = rawBmr * activity.factor
        val bmr = rawBmr.roundToInt().coerceAtLeast(800)
        val tdee = rawTdee.roundToInt().coerceAtLeast(1000)

        val safeFloor = if (gender == Gender.MALE) 1400 else 1200
        val calorieTarget = when (goal) {
            GoalMode.LOSE -> max(tdee - lossPace.deficitKcal, safeFloor)
            GoalMode.MAINTAIN -> tdee
            GoalMode.GAIN -> tdee + goal.deltaKcal
        }

        val (carbG, proteinG, fatG) = calculateMacroTargets(
            calorieTarget = calorieTarget,
            carbRatioPct = carbRatioPct,
            proteinRatioPct = proteinRatioPct,
            fatRatioPct = fatRatioPct
        )

        val rawWater = (weightKg * 33.0).roundToInt()
        val roundedWater = ((rawWater + 25) / 50) * 50
        val waterTargetMl = roundedWater.coerceIn(1500, 3500)

        return DailyTargets(
            bmr = bmr,
            tdee = tdee,
            calorieTarget = calorieTarget,
            carbTargetG = carbG,
            proteinTargetG = proteinG,
            fatTargetG = fatG,
            waterTargetMl = waterTargetMl
        )
    }

    fun calculateMacroTargets(
        calorieTarget: Int,
        carbRatioPct: Int = 50,
        proteinRatioPct: Int = 25,
        fatRatioPct: Int = 25
    ): Triple<Int, Int, Int> {
        val totalPct = (carbRatioPct + proteinRatioPct + fatRatioPct).coerceAtLeast(1)
        val carbG = ((calorieTarget * carbRatioPct / totalPct.toDouble()) / 4.0).roundToInt()
        val proteinG = ((calorieTarget * proteinRatioPct / totalPct.toDouble()) / 4.0).roundToInt()
        val fatG = ((calorieTarget * fatRatioPct / totalPct.toDouble()) / 9.0).roundToInt()
        return Triple(carbG, proteinG, fatG)
    }

    /**
     * Estimates days needed to move from currentWeightKg to targetWeightKg given dailyDeltaKcal
     * (negative for deficit / weight loss, positive for surplus / weight gain).
     */
    fun estimateGoalDays(
        currentWeightKg: Double,
        targetWeightKg: Double,
        dailyDeltaKcal: Int
    ): Int? {
        val diffKg = targetWeightKg - currentWeightKg
        if (abs(diffKg) < 0.05) return 0
        if (dailyDeltaKcal == 0) return null
        // Direction mismatch (want to lose weight but surplus, or vice versa)
        if ((diffKg < 0 && dailyDeltaKcal > 0) || (diffKg > 0 && dailyDeltaKcal < 0)) return null
        val totalKcalNeeded = abs(diffKg) * KCAL_PER_KG_FAT
        return ceil(totalKcalNeeded / abs(dailyDeltaKcal).toDouble()).toInt().coerceAtLeast(1)
    }

    /**
     * Chinese adult BMI classification (WS/T 428-2013):
     * < 18.5 underweight, 18.5~23.9 normal, 24.0~27.9 overweight, >= 28.0 obese.
     */
    fun calculateBmi(weightKg: Double, heightCm: Double): BmiResult {
        val hMeters = (heightCm / 100.0).coerceAtLeast(0.5)
        val raw = weightKg / (hMeters * hMeters)
        val rounded = (raw * 10.0).roundToInt() / 10.0
        val cat = when {
            rounded < 18.5 -> BmiCategory.UNDERWEIGHT
            rounded < 24.0 -> BmiCategory.NORMAL
            rounded < 28.0 -> BmiCategory.OVERWEIGHT
            else -> BmiCategory.OBESE
        }
        return BmiResult(value = rounded, category = cat)
    }
}
