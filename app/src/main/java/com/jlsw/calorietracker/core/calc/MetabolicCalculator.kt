package com.jlsw.calorietracker.core.calc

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

    fun calculateTargets(
        gender: Gender,
        age: Int,
        heightCm: Double,
        weightKg: Double,
        activity: ActivityLevel,
        goal: GoalMode,
        carbRatioPct: Int = 50,
        proteinRatioPct: Int = 25,
        fatRatioPct: Int = 25
    ): DailyTargets {
        val genderOffset = if (gender == Gender.MALE) 5.0 else -161.0
        val rawBmr = 10.0 * weightKg + 6.25 * heightCm - 5.0 * age + genderOffset
        val rawTdee = rawBmr * activity.factor
        val bmr = rawBmr.roundToInt().coerceAtLeast(800)
        val tdee = rawTdee.roundToInt().coerceAtLeast(1000)

        val safeFloor = if (gender == Gender.MALE) 1400 else 1200
        val calorieTarget = when (goal) {
            GoalMode.LOSE -> max(tdee + goal.deltaKcal, safeFloor)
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
}
