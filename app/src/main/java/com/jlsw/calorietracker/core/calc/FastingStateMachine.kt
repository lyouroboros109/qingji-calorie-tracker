package com.jlsw.calorietracker.core.calc

enum class FastingPhase(val label: String) {
    IDLE("未开始"),
    FASTING("断食中"),
    TARGET_REACHED("已达成目标"),
    COMPLETED("已完成")
}

data class FastingProgress(
    val phase: FastingPhase,
    val elapsedMs: Long,
    val remainingMs: Long,
    val targetMs: Long,
    val progressFraction: Float,
    val estimatedEndEpochMs: Long
)

object FastingStateMachine {

    private const val HOUR_MS = 3_600_000L

    fun evaluate(
        startEpochMs: Long?,
        targetHours: Int,
        endEpochMs: Long?,
        nowEpochMs: Long
    ): FastingProgress {
        val safeTargetHours = targetHours.coerceIn(1, 72)
        val targetMs = safeTargetHours * HOUR_MS

        if (startEpochMs == null) {
            return FastingProgress(
                phase = FastingPhase.IDLE,
                elapsedMs = 0L,
                remainingMs = targetMs,
                targetMs = targetMs,
                progressFraction = 0f,
                estimatedEndEpochMs = nowEpochMs + targetMs
            )
        }

        val estimatedEnd = startEpochMs + targetMs
        if (endEpochMs != null) {
            val elapsed = (endEpochMs - startEpochMs).coerceAtLeast(0L)
            val fraction = (elapsed.toFloat() / targetMs.toFloat()).coerceIn(0f, 1f)
            return FastingProgress(
                phase = FastingPhase.COMPLETED,
                elapsedMs = elapsed,
                remainingMs = (targetMs - elapsed).coerceAtLeast(0L),
                targetMs = targetMs,
                progressFraction = fraction,
                estimatedEndEpochMs = estimatedEnd
            )
        }

        val elapsed = (nowEpochMs - startEpochMs).coerceAtLeast(0L)
        val remaining = (targetMs - elapsed).coerceAtLeast(0L)
        val fraction = (elapsed.toFloat() / targetMs.toFloat()).coerceIn(0f, 1f)
        val phase = if (elapsed >= targetMs) FastingPhase.TARGET_REACHED else FastingPhase.FASTING

        return FastingProgress(
            phase = phase,
            elapsedMs = elapsed,
            remainingMs = remaining,
            targetMs = targetMs,
            progressFraction = fraction,
            estimatedEndEpochMs = estimatedEnd
        )
    }
}
