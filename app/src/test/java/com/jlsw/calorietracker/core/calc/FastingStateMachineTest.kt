package com.jlsw.calorietracker.core.calc

import org.junit.Assert.assertEquals
import org.junit.Test

class FastingStateMachineTest {

    private val hourMs = 3_600_000L

    @Test
    fun `returns IDLE when no active start timestamp`() {
        val state = FastingStateMachine.evaluate(
            startEpochMs = null,
            targetHours = 16,
            endEpochMs = null,
            nowEpochMs = 1_000_000L
        )
        assertEquals(FastingPhase.IDLE, state.phase)
        assertEquals(0f, state.progressFraction, 0.001f)
    }

    @Test
    fun `tracks FASTING progress and remaining time accurately`() {
        val start = 1_000_000L
        val state = FastingStateMachine.evaluate(
            startEpochMs = start,
            targetHours = 16,
            endEpochMs = null,
            nowEpochMs = start + 8 * hourMs
        )
        assertEquals(FastingPhase.FASTING, state.phase)
        assertEquals(8 * hourMs, state.elapsedMs)
        assertEquals(8 * hourMs, state.remainingMs)
        assertEquals(0.5f, state.progressFraction, 0.001f)
        assertEquals(start + 16 * hourMs, state.estimatedEndEpochMs)
    }

    @Test
    fun `transitions to TARGET_REACHED once target hours elapsed`() {
        val start = 1_000_000L
        val state = FastingStateMachine.evaluate(
            startEpochMs = start,
            targetHours = 16,
            endEpochMs = null,
            nowEpochMs = start + 18 * hourMs
        )
        assertEquals(FastingPhase.TARGET_REACHED, state.phase)
        assertEquals(18 * hourMs, state.elapsedMs)
        assertEquals(0L, state.remainingMs)
        assertEquals(1f, state.progressFraction, 0.001f)
    }

    @Test
    fun `returns COMPLETED when endEpochMs is recorded`() {
        val start = 1_000_000L
        val end = start + 16 * hourMs
        val state = FastingStateMachine.evaluate(
            startEpochMs = start,
            targetHours = 16,
            endEpochMs = end,
            nowEpochMs = end + 2 * hourMs
        )
        assertEquals(FastingPhase.COMPLETED, state.phase)
        assertEquals(16 * hourMs, state.elapsedMs)
        assertEquals(0L, state.remainingMs)
        assertEquals(1f, state.progressFraction, 0.001f)
    }

    @Test
    fun `maps elapsed fasting hours to four metabolic stages`() {
        assertEquals(FastingMetabolicStage.DIGESTING, FastingStateMachine.metabolicStage(2 * hourMs))
        assertEquals(FastingMetabolicStage.BLOOD_SUGAR_DROP, FastingStateMachine.metabolicStage(8 * hourMs))
        assertEquals(FastingMetabolicStage.FAT_BURNING, FastingStateMachine.metabolicStage(14 * hourMs))
        assertEquals(FastingMetabolicStage.DEEP_AUTOPHAGY, FastingStateMachine.metabolicStage(17 * hourMs))
    }
}
