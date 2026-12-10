package com.jlsw.calorietracker.core.calc

enum class FastingPhase(val label: String) {
    IDLE("未开始"),
    FASTING("断食中"),
    TARGET_REACHED("已达成目标"),
    COMPLETED("已完成")
}

enum class FastingMetabolicStage(
    val title: String,
    val hourRange: String,
    val description: String
) {
    DIGESTING("消化吸收期", "0~4 小时", "食物消化吸收中，血糖上升并分泌胰岛素储存能量。"),
    BLOOD_SUGAR_DROP("血糖平稳期", "4~12 小时", "血糖与胰岛素逐步回落，身体开始动用肝糖原供能。"),
    FAT_BURNING("脂肪燃烧期", "12~16 小时", "肝糖原趋于耗尽，身体切换至脂肪分解供能模式。"),
    DEEP_AUTOPHAGY("深度燃脂与自噬期", "16 小时+", "脂肪燃烧效率更高，细胞逐步激活清理与修复机制。")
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

    fun metabolicStage(elapsedMs: Long): FastingMetabolicStage {
        val hours = (elapsedMs.coerceAtLeast(0L)) / HOUR_MS.toDouble()
        return when {
            hours < 4.0 -> FastingMetabolicStage.DIGESTING
            hours < 12.0 -> FastingMetabolicStage.BLOOD_SUGAR_DROP
            hours < 16.0 -> FastingMetabolicStage.FAT_BURNING
            else -> FastingMetabolicStage.DEEP_AUTOPHAGY
        }
    }
}
