package com.jlsw.calorietracker.core.calc

import kotlin.math.roundToInt

data class StepDeltaResult(
    val steps: Int,
    val burnedKcal: Int,
    val lastSensorTotal: Long
)

object StepCalorieCalculator {

    private const val STEP_KCAL_FACTOR = 0.00055

    fun computeStepKcal(steps: Int, weightKg: Double): Int {
        if (steps <= 0 || weightKg <= 0.0) return 0
        return (steps * weightKg * STEP_KCAL_FACTOR).roundToInt()
    }

    fun applyReading(
        existingDate: String?,
        todayDate: String,
        existingSteps: Int,
        lastSensorTotal: Long?,
        currentSensorTotal: Long,
        weightKg: Double
    ): StepDeltaResult {
        val safeCurrent = currentSensorTotal.coerceAtLeast(0L)
        if (existingDate != todayDate || lastSensorTotal == null) {
            return StepDeltaResult(
                steps = 0,
                burnedKcal = 0,
                lastSensorTotal = safeCurrent
            )
        }

        val delta = if (safeCurrent >= lastSensorTotal) {
            safeCurrent - lastSensorTotal
        } else {
            // Device reboot reset hardware step counter
            safeCurrent
        }
        val updatedSteps = (existingSteps.coerceAtLeast(0) + delta.toInt()).coerceAtLeast(0)
        return StepDeltaResult(
            steps = updatedSteps,
            burnedKcal = computeStepKcal(updatedSteps, weightKg),
            lastSensorTotal = safeCurrent
        )
    }
}
