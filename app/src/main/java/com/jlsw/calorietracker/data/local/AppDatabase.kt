package com.jlsw.calorietracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.jlsw.calorietracker.data.local.dao.BodyMeasurementDao
import com.jlsw.calorietracker.data.local.dao.DailyStepDao
import com.jlsw.calorietracker.data.local.dao.ExerciseDao
import com.jlsw.calorietracker.data.local.dao.FastingDao
import com.jlsw.calorietracker.data.local.dao.MealDao
import com.jlsw.calorietracker.data.local.dao.WaterDao
import com.jlsw.calorietracker.data.local.entity.BodyMeasurementEntity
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
        BodyMeasurementEntity::class
    ],
    version = 1,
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

    companion object {
        fun build(context: Context): AppDatabase = Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "calorie_tracker.db"
        ).build()
    }
}
