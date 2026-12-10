package com.jlsw.calorietracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.jlsw.calorietracker.data.local.entity.BodyMeasurementEntity
import com.jlsw.calorietracker.data.local.entity.CustomFoodEntity
import com.jlsw.calorietracker.data.local.entity.DailyStepEntity
import com.jlsw.calorietracker.data.local.entity.ExerciseRecordEntity
import com.jlsw.calorietracker.data.local.entity.FastingSessionEntity
import com.jlsw.calorietracker.data.local.entity.FastingStatus
import com.jlsw.calorietracker.data.local.entity.MealItemEntity
import com.jlsw.calorietracker.data.local.entity.MealRecordEntity
import com.jlsw.calorietracker.data.local.entity.MealWithItems
import com.jlsw.calorietracker.data.local.entity.WaterRecordEntity
import kotlinx.coroutines.flow.Flow

data class DailyKcalTotal(
    val date: String,
    val totalKcal: Int
)

@Dao
interface MealDao {
    @Transaction
    @Query("SELECT * FROM meal_records WHERE date = :date ORDER BY createdAtEpochMs ASC")
    fun observeMealsByDate(date: String): Flow<List<MealWithItems>>

    @Query(
        """
        SELECT mr.date AS date, COALESCE(SUM(mi.kcal), 0) AS totalKcal
        FROM meal_records mr
        LEFT JOIN meal_items mi ON mr.id = mi.mealRecordId
        WHERE mr.date BETWEEN :fromDate AND :toDate
        GROUP BY mr.date
        """
    )
    fun observeDailyKcalBetween(fromDate: String, toDate: String): Flow<List<DailyKcalTotal>>

    @Query("SELECT * FROM meal_items ORDER BY id DESC LIMIT :limit")
    fun observeRecentItems(limit: Int = 40): Flow<List<MealItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealRecord(record: MealRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealRecords(records: List<MealRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealItems(items: List<MealItemEntity>)

    @Update
    suspend fun updateMealItem(item: MealItemEntity)

    @Query("DELETE FROM meal_items WHERE id = :itemId")
    suspend fun deleteMealItemById(itemId: Long)

    @Query("SELECT COUNT(*) FROM meal_items WHERE mealRecordId = :mealRecordId")
    suspend fun countItemsForMeal(mealRecordId: Long): Int

    @Query("SELECT * FROM meal_records WHERE id = :mealRecordId")
    suspend fun getMealRecordById(mealRecordId: Long): MealRecordEntity?

    @Query("DELETE FROM meal_records WHERE id = :mealRecordId")
    suspend fun deleteMealRecordById(mealRecordId: Long)

    @Query("SELECT * FROM meal_records ORDER BY id ASC")
    suspend fun getAllMealRecords(): List<MealRecordEntity>

    @Query("SELECT * FROM meal_items ORDER BY id ASC")
    suspend fun getAllMealItems(): List<MealItemEntity>

    @Query("DELETE FROM meal_records")
    suspend fun deleteAllMeals()
}

@Dao
interface WaterDao {
    @Query("SELECT * FROM water_records WHERE date = :date ORDER BY createdAtEpochMs DESC")
    fun observeWaterByDate(date: String): Flow<List<WaterRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: WaterRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<WaterRecordEntity>)

    @Query("DELETE FROM water_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM water_records ORDER BY id ASC")
    suspend fun getAll(): List<WaterRecordEntity>

    @Query("DELETE FROM water_records")
    suspend fun deleteAll()
}

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercise_records WHERE date = :date ORDER BY createdAtEpochMs DESC")
    fun observeExercisesByDate(date: String): Flow<List<ExerciseRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: ExerciseRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<ExerciseRecordEntity>)

    @Query("DELETE FROM exercise_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM exercise_records ORDER BY id ASC")
    suspend fun getAll(): List<ExerciseRecordEntity>

    @Query("DELETE FROM exercise_records")
    suspend fun deleteAll()
}

@Dao
interface DailyStepDao {
    @Query("SELECT * FROM daily_steps WHERE date = :date")
    fun observeByDate(date: String): Flow<DailyStepEntity?>

    @Query("SELECT * FROM daily_steps ORDER BY date DESC LIMIT 1")
    suspend fun getLatest(): DailyStepEntity?

    @Query("SELECT * FROM daily_steps WHERE date = :date")
    suspend fun getByDate(date: String): DailyStepEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DailyStepEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<DailyStepEntity>)

    @Query("SELECT * FROM daily_steps ORDER BY date ASC")
    suspend fun getAll(): List<DailyStepEntity>

    @Query("DELETE FROM daily_steps")
    suspend fun deleteAll()
}

@Dao
interface FastingDao {
    @Query("SELECT * FROM fasting_sessions WHERE status = :activeStatus ORDER BY startEpochMs DESC LIMIT 1")
    fun observeActiveSession(activeStatus: FastingStatus = FastingStatus.ACTIVE): Flow<FastingSessionEntity?>

    @Query("SELECT * FROM fasting_sessions WHERE status != :activeStatus ORDER BY startEpochMs DESC LIMIT 20")
    fun observeHistory(activeStatus: FastingStatus = FastingStatus.ACTIVE): Flow<List<FastingSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: FastingSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<FastingSessionEntity>)

    @Update
    suspend fun update(session: FastingSessionEntity)

    @Query("SELECT * FROM fasting_sessions ORDER BY id ASC")
    suspend fun getAll(): List<FastingSessionEntity>

    @Query("DELETE FROM fasting_sessions")
    suspend fun deleteAll()
}

@Dao
interface BodyMeasurementDao {
    @Query("SELECT * FROM body_measurements ORDER BY recordedAtEpochMs DESC")
    fun observeAll(): Flow<List<BodyMeasurementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: BodyMeasurementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<BodyMeasurementEntity>)

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM body_measurements ORDER BY id ASC")
    suspend fun getAll(): List<BodyMeasurementEntity>

    @Query("DELETE FROM body_measurements")
    suspend fun deleteAll()
}

@Dao
interface CustomFoodDao {
    @Query("SELECT * FROM custom_foods ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<CustomFoodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(food: CustomFoodEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(foods: List<CustomFoodEntity>)

    @Query("DELETE FROM custom_foods WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM custom_foods ORDER BY id ASC")
    suspend fun getAll(): List<CustomFoodEntity>

    @Query("DELETE FROM custom_foods")
    suspend fun deleteAll()
}
