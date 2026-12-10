package com.jlsw.calorietracker.data.local

import com.jlsw.calorietracker.core.calc.ActivityLevel
import com.jlsw.calorietracker.core.calc.Gender
import com.jlsw.calorietracker.core.calc.GoalMode
import com.jlsw.calorietracker.data.local.entity.BodyMeasurementEntity
import com.jlsw.calorietracker.data.local.entity.DailyStepEntity
import com.jlsw.calorietracker.data.local.entity.ExerciseRecordEntity
import com.jlsw.calorietracker.data.local.entity.FastingSessionEntity
import com.jlsw.calorietracker.data.local.entity.FastingStatus
import com.jlsw.calorietracker.data.local.entity.MealItemEntity
import com.jlsw.calorietracker.data.local.entity.MealRecordEntity
import com.jlsw.calorietracker.data.local.entity.MealType
import com.jlsw.calorietracker.data.local.entity.WaterRecordEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    @Test
    fun `round trip preserves all seven tables and profile without leaking api key`() {
        val payload = BackupPayload(
            schemaVersion = BackupCodec.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMs = 1_765_339_200_000L,
            profile = BackupProfile(
                gender = Gender.FEMALE,
                age = 27,
                heightCm = 165.0,
                currentWeightKg = 56.5,
                targetWeightKg = 52.0,
                activityLevel = ActivityLevel.LIGHT,
                goalMode = GoalMode.LOSE,
                dailyCalorieTarget = 1450,
                carbRatioPct = 50,
                proteinRatioPct = 25,
                fatRatioPct = 25,
                dailyWaterTargetMl = 1850,
                includeExerciseInBudget = true
            ),
            mealRecords = listOf(
                MealRecordEntity(
                    id = 1L,
                    date = "2026-12-10",
                    mealType = MealType.LUNCH,
                    photoPath = "/tmp/thumb.jpg",
                    note = "少油",
                    createdAtEpochMs = 1_765_339_000_000L
                )
            ),
            mealItems = listOf(
                MealItemEntity(
                    id = 10L,
                    mealRecordId = 1L,
                    name = "白米饭",
                    grams = 150.0,
                    kcal = 174,
                    carbsG = 38.8,
                    proteinG = 3.9,
                    fatG = 0.4,
                    portionHint = "约半碗",
                    confidence = 0.9f
                )
            ),
            waterRecords = listOf(
                WaterRecordEntity(1L, "2026-12-10", "白开水", 250, 1_765_339_000_000L)
            ),
            exerciseRecords = listOf(
                ExerciseRecordEntity(1L, "2026-12-10", "慢跑", 30, 240, 1_765_339_000_000L)
            ),
            dailySteps = listOf(
                DailyStepEntity("2026-12-10", 6500, 202, 42_000L, 1_765_339_000_000L)
            ),
            fastingSessions = listOf(
                FastingSessionEntity(1L, "16:8", 16, 1_765_280_000_000L, null, FastingStatus.ACTIVE)
            ),
            bodyMeasurements = listOf(
                BodyMeasurementEntity(1L, "2026-12-10", 1_765_339_000_000L, 56.5, 68.0, 92.0, 84.0, 50.0, 25.0)
            )
        )

        val json = BackupCodec.encode(payload)
        assertFalse(json.contains("apiKey", ignoreCase = true))
        assertFalse(json.contains("aiApiKey", ignoreCase = true))

        val decoded = BackupCodec.decode(json).getOrThrow()
        assertEquals(payload, decoded)
    }

    @Test
    fun `rejects malformed json and unsupported schema version`() {
        assertTrue(BackupCodec.decode("{not-valid-json").isFailure)
        val unsupported = """{"schemaVersion": 99, "exportedAtEpochMs": 0}"""
        assertTrue(BackupCodec.decode(unsupported).isFailure)
    }
}
