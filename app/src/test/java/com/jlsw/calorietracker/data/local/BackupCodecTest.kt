package com.jlsw.calorietracker.data.local

import com.jlsw.calorietracker.core.calc.ActivityLevel
import com.jlsw.calorietracker.core.calc.Gender
import com.jlsw.calorietracker.core.calc.GoalMode
import com.jlsw.calorietracker.core.calc.LossPace
import com.jlsw.calorietracker.data.local.entity.BodyMeasurementEntity
import com.jlsw.calorietracker.data.local.entity.CustomFoodEntity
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
    fun `v2 round trip preserves all eight tables including customFoods and bodyFat without leaking keys`() {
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
                lossPace = LossPace.STANDARD,
                dailyCalorieTarget = 1450,
                carbRatioPct = 50,
                proteinRatioPct = 25,
                fatRatioPct = 25,
                dailyWaterTargetMl = 1850,
                includeExerciseInBudget = true,
                customBowlGrams = 175,
                dailyStepTarget = 9000
            ),
            mealRecords = listOf(
                MealRecordEntity(1L, "2026-12-10", MealType.LUNCH, "/tmp/thumb.jpg", "少油", 1_765_339_000_000L)
            ),
            mealItems = listOf(
                MealItemEntity(10L, 1L, "白米饭", 150.0, 174, 38.8, 3.9, 0.4, "约半碗", 0.9f)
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
                BodyMeasurementEntity(1L, "2026-12-10", 1_765_339_000_000L, 56.5, 68.0, 92.0, 84.0, 50.0, 25.0, bodyFatPct = 23.4)
            ),
            customFoods = listOf(
                CustomFoodEntity(1L, "自制燕麦碗", "主食谷物", 145, 22.0, 6.5, 3.2, "碗", 220, 1_765_339_000_000L)
            )
        )

        val json = BackupCodec.encode(payload)
        assertFalse(json.contains("apiKey", ignoreCase = true))
        assertFalse(json.contains("githubToken", ignoreCase = true))

        val decoded = BackupCodec.decode(json).getOrThrow()
        assertEquals(payload, decoded)
    }

    @Test
    fun `decodes legacy v1 backup seamlessly with defaults for new fields`() {
        val v1Json = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMs": 1765339200000,
              "profile": {
                "gender": "MALE",
                "age": 30,
                "heightCm": 175.0,
                "currentWeightKg": 70.0,
                "targetWeightKg": 65.0,
                "activityLevel": "MODERATE",
                "goalMode": "LOSE",
                "dailyCalorieTarget": 1900,
                "carbRatioPct": 50,
                "proteinRatioPct": 25,
                "fatRatioPct": 25,
                "dailyWaterTargetMl": 2300,
                "includeExerciseInBudget": true
              }
            }
        """.trimIndent()
        val decoded = BackupCodec.decode(v1Json).getOrThrow()
        assertEquals(1900, decoded.profile.dailyCalorieTarget)
        assertEquals(180, decoded.profile.customBowlGrams)
        assertTrue(decoded.customFoods.isEmpty())
    }

    @Test
    fun `rejects malformed json and unsupported schema version`() {
        assertTrue(BackupCodec.decode("{not-valid-json").isFailure)
        val unsupported = """{"schemaVersion": 99, "exportedAtEpochMs": 0}"""
        assertTrue(BackupCodec.decode(unsupported).isFailure)
    }
}
