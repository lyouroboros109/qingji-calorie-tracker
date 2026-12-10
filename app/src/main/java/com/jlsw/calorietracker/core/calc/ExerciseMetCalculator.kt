package com.jlsw.calorietracker.core.calc

import kotlin.math.roundToInt

data class ExerciseMetPreset(
    val name: String,
    val met: Double,
    val defaultMinutes: Int
)

object ExerciseMetCalculator {

    val PRESETS: List<ExerciseMetPreset> = listOf(
        ExerciseMetPreset("散步", 3.3, 30),
        ExerciseMetPreset("快走", 4.5, 30),
        ExerciseMetPreset("慢跑", 7.0, 30),
        ExerciseMetPreset("跑步", 9.8, 30),
        ExerciseMetPreset("骑行", 6.8, 30),
        ExerciseMetPreset("动感单车", 8.5, 30),
        ExerciseMetPreset("跳绳", 11.0, 15),
        ExerciseMetPreset("游泳", 7.0, 30),
        ExerciseMetPreset("力量训练", 5.0, 40),
        ExerciseMetPreset("HIIT燃脂", 8.5, 20),
        ExerciseMetPreset("瑜伽", 3.0, 30),
        ExerciseMetPreset("普拉提", 3.5, 30),
        ExerciseMetPreset("羽毛球", 5.5, 40),
        ExerciseMetPreset("篮球", 6.5, 40),
        ExerciseMetPreset("乒乓球", 4.0, 30),
        ExerciseMetPreset("爬楼梯", 8.0, 15),
        ExerciseMetPreset("椭圆机", 5.0, 30),
        ExerciseMetPreset("健身操/帕梅拉", 6.5, 25),
        ExerciseMetPreset("家务整理", 3.0, 30)
    )

    /**
     * Standard ACSM MET calorie formula: MET * weight(kg) * hours * 1.05.
     */
    fun computeKcal(met: Double, weightKg: Double, durationMinutes: Int): Int {
        if (met <= 0.0 || weightKg <= 0.0 || durationMinutes <= 0) return 0
        val hours = durationMinutes / 60.0
        return (met * weightKg * hours * 1.05).roundToInt().coerceAtLeast(1)
    }
}
