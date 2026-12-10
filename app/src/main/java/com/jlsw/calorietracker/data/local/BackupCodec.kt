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
import com.jlsw.calorietracker.data.local.entity.MealItemEntity
import com.jlsw.calorietracker.data.local.entity.MealRecordEntity
import com.jlsw.calorietracker.data.local.entity.WaterRecordEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupProfile(
    val gender: Gender,
    val age: Int,
    val heightCm: Double,
    val currentWeightKg: Double,
    val targetWeightKg: Double,
    val activityLevel: ActivityLevel,
    val goalMode: GoalMode,
    val lossPace: LossPace = LossPace.STANDARD,
    val dailyCalorieTarget: Int,
    val carbRatioPct: Int,
    val proteinRatioPct: Int,
    val fatRatioPct: Int,
    val dailyWaterTargetMl: Int,
    val includeExerciseInBudget: Boolean,
    val customBowlGrams: Int = 180,
    val dailyStepTarget: Int = 8000
)

/**
 * Safe backup container. Intentionally excludes AI API keys and GitHub tokens so exported files never leak secrets.
 */
@Serializable
data class BackupPayload(
    val schemaVersion: Int,
    val exportedAtEpochMs: Long,
    val profile: BackupProfile,
    val mealRecords: List<MealRecordEntity> = emptyList(),
    val mealItems: List<MealItemEntity> = emptyList(),
    val waterRecords: List<WaterRecordEntity> = emptyList(),
    val exerciseRecords: List<ExerciseRecordEntity> = emptyList(),
    val dailySteps: List<DailyStepEntity> = emptyList(),
    val fastingSessions: List<FastingSessionEntity> = emptyList(),
    val bodyMeasurements: List<BodyMeasurementEntity> = emptyList(),
    val customFoods: List<CustomFoodEntity> = emptyList()
)

object BackupCodec {
    const val CURRENT_SCHEMA_VERSION = 2

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(payload: BackupPayload): String = json.encodeToString(payload)

    fun decode(rawJson: String): Result<BackupPayload> = runCatching {
        val parsed = json.decodeFromString<BackupPayload>(rawJson)
        if (parsed.schemaVersion !in 1..CURRENT_SCHEMA_VERSION) {
            throw IllegalArgumentException("不支持的备份文件版本: ${parsed.schemaVersion}")
        }
        parsed
    }
}
