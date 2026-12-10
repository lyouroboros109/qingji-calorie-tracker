package com.jlsw.calorietracker.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import kotlinx.serialization.Serializable

@Serializable
enum class MealType(val label: String) {
    BREAKFAST("早餐"),
    LUNCH("午餐"),
    DINNER("晚餐"),
    SNACK("加餐")
}

@Serializable
enum class FastingStatus {
    ACTIVE,
    COMPLETED,
    CANCELLED
}

@Serializable
enum class AiProtocol(val label: String) {
    OPENAI_COMPATIBLE("OpenAI 兼容接口"),
    GEMINI_NATIVE("Google Gemini 原生接口")
}

@Serializable
@Entity(
    tableName = "meal_records",
    indices = [Index(value = ["date"])]
)
data class MealRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: String,
    val mealType: MealType,
    val photoPath: String? = null,
    val note: String = "",
    val createdAtEpochMs: Long
)

@Serializable
@Entity(
    tableName = "meal_items",
    foreignKeys = [
        ForeignKey(
            entity = MealRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["mealRecordId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["mealRecordId"])]
)
data class MealItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mealRecordId: Long,
    val name: String,
    val grams: Double,
    val kcal: Int,
    val carbsG: Double,
    val proteinG: Double,
    val fatG: Double,
    val portionHint: String = "",
    val confidence: Float = 1.0f
)

data class MealWithItems(
    @Embedded val meal: MealRecordEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "mealRecordId"
    )
    val items: List<MealItemEntity>
)

@Serializable
@Entity(
    tableName = "water_records",
    indices = [Index(value = ["date"])]
)
data class WaterRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: String,
    val drinkName: String,
    val amountMl: Int,
    val createdAtEpochMs: Long
)

@Serializable
@Entity(
    tableName = "exercise_records",
    indices = [Index(value = ["date"])]
)
data class ExerciseRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: String,
    val name: String,
    val durationMinutes: Int,
    val burnedKcal: Int,
    val createdAtEpochMs: Long
)

@Serializable
@Entity(tableName = "daily_steps")
data class DailyStepEntity(
    @PrimaryKey val date: String,
    val steps: Int,
    val burnedKcal: Int,
    val lastSensorTotal: Long,
    val updatedAtEpochMs: Long
)

@Serializable
@Entity(tableName = "fasting_sessions")
data class FastingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val planName: String,
    val targetHours: Int,
    val startEpochMs: Long,
    val endEpochMs: Long? = null,
    val status: FastingStatus
)

@Serializable
@Entity(
    tableName = "body_measurements",
    indices = [Index(value = ["date"])]
)
data class BodyMeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: String,
    val recordedAtEpochMs: Long,
    val weightKg: Double? = null,
    val waistCm: Double? = null,
    val hipCm: Double? = null,
    val chestCm: Double? = null,
    val thighCm: Double? = null,
    val armCm: Double? = null,
    val bodyFatPct: Double? = null
)

@Serializable
@Entity(tableName = "custom_foods")
data class CustomFoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: String,
    val kcalPer100g: Int,
    val carbsPer100g: Double,
    val proteinPer100g: Double,
    val fatPer100g: Double,
    val defaultUnitLabel: String = "份",
    val defaultUnitGrams: Int = 100,
    val createdAtEpochMs: Long
)
