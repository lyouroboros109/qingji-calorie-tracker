package com.jlsw.calorietracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.jlsw.calorietracker.data.local.dao.BodyMeasurementDao
import com.jlsw.calorietracker.data.local.dao.CustomFoodDao
import com.jlsw.calorietracker.data.local.dao.DailyStepDao
import com.jlsw.calorietracker.data.local.dao.ExerciseDao
import com.jlsw.calorietracker.data.local.dao.FastingDao
import com.jlsw.calorietracker.data.local.dao.MealDao
import com.jlsw.calorietracker.data.local.dao.WaterDao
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

class RoomConverters {
    @TypeConverter
    fun fromMealType(value: MealType): String = value.name

    @TypeConverter
    fun toMealType(value: String): MealType =
        MealType.entries.firstOrNull { it.name == value } ?: MealType.SNACK

    @TypeConverter
    fun fromFastingStatus(value: FastingStatus): String = value.name

    @TypeConverter
    fun toFastingStatus(value: String): FastingStatus =
        FastingStatus.entries.firstOrNull { it.name == value } ?: FastingStatus.COMPLETED
}

@Database(
    entities = [
        MealRecordEntity::class,
        MealItemEntity::class,
        WaterRecordEntity::class,
        ExerciseRecordEntity::class,
        DailyStepEntity::class,
        FastingSessionEntity::class,
        BodyMeasurementEntity::class,
        CustomFoodEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun mealDao(): MealDao
    abstract fun waterDao(): WaterDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun dailyStepDao(): DailyStepDao
    abstract fun fastingDao(): FastingDao
    abstract fun bodyMeasurementDao(): BodyMeasurementDao
    abstract fun customFoodDao(): CustomFoodDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE body_measurements ADD COLUMN bodyFatPct REAL")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_foods (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        kcalPer100g INTEGER NOT NULL,
                        carbsPer100g REAL NOT NULL,
                        proteinPer100g REAL NOT NULL,
                        fatPer100g REAL NOT NULL,
                        defaultUnitLabel TEXT NOT NULL,
                        defaultUnitGrams INTEGER NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun build(context: Context): AppDatabase = Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "calorie_tracker.db"
        )
            .addMigrations(MIGRATION_1_2)
            .build()
    }
}
