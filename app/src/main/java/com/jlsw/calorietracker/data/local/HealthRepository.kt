package com.jlsw.calorietracker.data.local

import androidx.room.withTransaction
import com.jlsw.calorietracker.core.calc.StepCalorieCalculator
import com.jlsw.calorietracker.data.local.entity.BodyMeasurementEntity
import com.jlsw.calorietracker.data.local.entity.CustomFoodEntity
import com.jlsw.calorietracker.data.local.entity.DailyStepEntity
import com.jlsw.calorietracker.data.local.entity.ExerciseRecordEntity
import com.jlsw.calorietracker.data.local.entity.FastingSessionEntity
import com.jlsw.calorietracker.data.local.entity.FastingStatus
import com.jlsw.calorietracker.data.local.entity.MealItemEntity
import com.jlsw.calorietracker.data.local.entity.MealRecordEntity
import com.jlsw.calorietracker.data.local.entity.MealType
import com.jlsw.calorietracker.data.local.entity.MealWithItems
import com.jlsw.calorietracker.data.local.entity.WaterRecordEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.time.LocalDate

object DateUtils {
    fun todayDate(): String = LocalDate.now().toString()
}

class HealthRepository(
    private val db: AppDatabase,
    private val prefs: UserPreferencesRepository
) {
    val profileFlow: Flow<UserProfilePrefs> = prefs.profileFlow
    val aiConfigFlow: Flow<AiConfigPrefs> = prefs.aiConfigFlow
    val updateConfigFlow: Flow<UpdateConfigPrefs> = prefs.updateConfigFlow

    suspend fun getProfileOnce(): UserProfilePrefs = prefs.getProfileOnce()
    suspend fun getAiConfigOnce(): AiConfigPrefs = prefs.getAiConfigOnce()
    suspend fun getUpdateConfigOnce(): UpdateConfigPrefs = prefs.getUpdateConfigOnce()
    suspend fun saveProfile(profile: UserProfilePrefs) = prefs.saveProfile(profile)
    suspend fun updateThemeMode(mode: AppThemeMode) = prefs.updateThemeMode(mode)
    suspend fun saveAiConfig(config: AiConfigPrefs) = prefs.saveAiConfig(config)
    suspend fun saveUpdateConfig(config: UpdateConfigPrefs) = prefs.saveUpdateConfig(config)

    // Meals
    fun observeMealsByDate(date: String): Flow<List<MealWithItems>> =
        db.mealDao().observeMealsByDate(date)

    fun observeDailyKcalBetween(fromDate: String, toDate: String): Flow<Map<String, Int>> =
        db.mealDao().observeDailyKcalBetween(fromDate, toDate).map { list ->
            list.associate { it.date to it.totalKcal }
        }

    suspend fun saveMeal(
        date: String,
        mealType: MealType,
        photoPath: String?,
        note: String,
        items: List<MealItemEntity>
    ): Long {
        if (items.isEmpty()) return -1L
        return db.withTransaction {
            val mealId = db.mealDao().insertMealRecord(
                MealRecordEntity(
                    date = date,
                    mealType = mealType,
                    photoPath = photoPath,
                    note = note,
                    createdAtEpochMs = System.currentTimeMillis()
                )
            )
            db.mealDao().insertMealItems(items.map { it.copy(id = 0L, mealRecordId = mealId) })
            mealId
        }
    }

    suspend fun updateMealItem(item: MealItemEntity) {
        db.mealDao().updateMealItem(item)
    }

    suspend fun deleteMealItem(item: MealItemEntity) {
        var orphanPhoto: String? = null
        db.withTransaction {
            db.mealDao().deleteMealItemById(item.id)
            if (db.mealDao().countItemsForMeal(item.mealRecordId) == 0) {
                orphanPhoto = db.mealDao().getMealRecordById(item.mealRecordId)?.photoPath
                db.mealDao().deleteMealRecordById(item.mealRecordId)
            }
        }
        orphanPhoto?.let { path ->
            runCatching { File(path).delete() }
        }
    }

    // Water
    fun observeWaterByDate(date: String): Flow<List<WaterRecordEntity>> =
        db.waterDao().observeWaterByDate(date)

    suspend fun addWater(date: String, drinkName: String, amountMl: Int) {
        if (amountMl <= 0) return
        db.waterDao().insert(
            WaterRecordEntity(
                date = date,
                drinkName = drinkName,
                amountMl = amountMl,
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteWater(id: Long) = db.waterDao().deleteById(id)

    // Exercises & Steps
    fun observeExercisesByDate(date: String): Flow<List<ExerciseRecordEntity>> =
        db.exerciseDao().observeExercisesByDate(date)

    suspend fun addExercise(date: String, name: String, durationMinutes: Int, burnedKcal: Int) {
        if (burnedKcal <= 0) return
        db.exerciseDao().insert(
            ExerciseRecordEntity(
                date = date,
                name = name.ifBlank { "运动" },
                durationMinutes = durationMinutes.coerceAtLeast(1),
                burnedKcal = burnedKcal,
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteExercise(id: Long) = db.exerciseDao().deleteById(id)

    fun observeStepsByDate(date: String): Flow<DailyStepEntity?> =
        db.dailyStepDao().observeByDate(date)

    suspend fun applyHardwareStepSensorReading(sensorTotal: Long) {
        val today = DateUtils.todayDate()
        val weight = prefs.getProfileOnce().currentWeightKg
        val latest = db.dailyStepDao().getByDate(today) ?: db.dailyStepDao().getLatest()
        val updated = StepCalorieCalculator.applyReading(
            existingDate = latest?.date,
            todayDate = today,
            existingSteps = latest?.steps ?: 0,
            lastSensorTotal = latest?.lastSensorTotal,
            currentSensorTotal = sensorTotal,
            weightKg = weight
        )
        db.dailyStepDao().upsert(
            DailyStepEntity(
                date = today,
                steps = updated.steps,
                burnedKcal = updated.burnedKcal,
                lastSensorTotal = updated.lastSensorTotal,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun setManualSteps(date: String, steps: Int) {
        val cleanSteps = steps.coerceAtLeast(0)
        val weight = prefs.getProfileOnce().currentWeightKg
        val existing = db.dailyStepDao().getByDate(date)
        db.dailyStepDao().upsert(
            DailyStepEntity(
                date = date,
                steps = cleanSteps,
                burnedKcal = StepCalorieCalculator.computeStepKcal(cleanSteps, weight),
                lastSensorTotal = existing?.lastSensorTotal ?: 0L,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    // Fasting
    fun observeActiveFasting(): Flow<FastingSessionEntity?> = db.fastingDao().observeActiveSession()
    fun observeFastingHistory(): Flow<List<FastingSessionEntity>> = db.fastingDao().observeHistory()

    suspend fun startFasting(planName: String, targetHours: Int, nowEpochMs: Long = System.currentTimeMillis()): Long {
        return db.fastingDao().insert(
            FastingSessionEntity(
                planName = planName,
                targetHours = targetHours.coerceIn(1, 72),
                startEpochMs = nowEpochMs,
                endEpochMs = null,
                status = FastingStatus.ACTIVE
            )
        )
    }

    suspend fun updateFastingStartTime(session: FastingSessionEntity, newStartEpochMs: Long) {
        val cappedStart = newStartEpochMs.coerceAtMost(System.currentTimeMillis())
        db.fastingDao().update(session.copy(startEpochMs = cappedStart))
    }

    suspend fun finishFasting(session: FastingSessionEntity, nowEpochMs: Long = System.currentTimeMillis()) {
        val elapsedMs = (nowEpochMs - session.startEpochMs).coerceAtLeast(0L)
        val targetMs = session.targetHours * 3_600_000L
        val status = if (elapsedMs >= targetMs) FastingStatus.COMPLETED else FastingStatus.CANCELLED
        db.fastingDao().update(
            session.copy(
                endEpochMs = nowEpochMs,
                status = status
            )
        )
    }

    // Body Measurements
    fun observeBodyMeasurements(): Flow<List<BodyMeasurementEntity>> =
        db.bodyMeasurementDao().observeAll()

    suspend fun recordBodyMeasurement(entry: BodyMeasurementEntity) {
        db.bodyMeasurementDao().insert(entry)
        entry.weightKg?.let { newWeight ->
            if (newWeight > 0.0) {
                prefs.updateCurrentWeight(newWeight)
            }
        }
    }

    suspend fun deleteBodyMeasurement(id: Long) = db.bodyMeasurementDao().deleteById(id)

    // Custom foods
    fun observeCustomFoods(): Flow<List<CustomFoodEntity>> = db.customFoodDao().observeAll()
    suspend fun saveCustomFood(entity: CustomFoodEntity) = db.customFoodDao().upsert(entity)
    suspend fun deleteCustomFood(id: Long) = db.customFoodDao().deleteById(id)

    // Safe JSON Backup (v2, excludes AI API Key & GitHub Token)
    suspend fun exportBackupJson(): String {
        val profile = prefs.getProfileOnce()
        val payload = BackupPayload(
            schemaVersion = BackupCodec.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMs = System.currentTimeMillis(),
            profile = BackupProfile(
                gender = profile.gender,
                age = profile.age,
                heightCm = profile.heightCm,
                currentWeightKg = profile.currentWeightKg,
                targetWeightKg = profile.targetWeightKg,
                activityLevel = profile.activityLevel,
                goalMode = profile.goalMode,
                lossPace = profile.lossPace,
                dailyCalorieTarget = profile.dailyCalorieTarget,
                carbRatioPct = profile.carbRatioPct,
                proteinRatioPct = profile.proteinRatioPct,
                fatRatioPct = profile.fatRatioPct,
                dailyWaterTargetMl = profile.dailyWaterTargetMl,
                includeExerciseInBudget = profile.includeExerciseInBudget,
                customBowlGrams = profile.customBowlGrams,
                dailyStepTarget = profile.dailyStepTarget
            ),
            mealRecords = db.mealDao().getAllMealRecords(),
            mealItems = db.mealDao().getAllMealItems(),
            waterRecords = db.waterDao().getAll(),
            exerciseRecords = db.exerciseDao().getAll(),
            dailySteps = db.dailyStepDao().getAll(),
            fastingSessions = db.fastingDao().getAll(),
            bodyMeasurements = db.bodyMeasurementDao().getAll(),
            customFoods = db.customFoodDao().getAll()
        )
        return BackupCodec.encode(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<Unit> {
        val decoded = BackupCodec.decode(rawJson).getOrElse { return Result.failure(it) }
        return runCatching {
            db.withTransaction {
                db.mealDao().deleteAllMeals()
                db.waterDao().deleteAll()
                db.exerciseDao().deleteAll()
                db.dailyStepDao().deleteAll()
                db.fastingDao().deleteAll()
                db.bodyMeasurementDao().deleteAll()
                db.customFoodDao().deleteAll()

                if (decoded.mealRecords.isNotEmpty()) db.mealDao().insertMealRecords(decoded.mealRecords)
                if (decoded.mealItems.isNotEmpty()) db.mealDao().insertMealItems(decoded.mealItems)
                if (decoded.waterRecords.isNotEmpty()) db.waterDao().insertAll(decoded.waterRecords)
                if (decoded.exerciseRecords.isNotEmpty()) db.exerciseDao().insertAll(decoded.exerciseRecords)
                if (decoded.dailySteps.isNotEmpty()) db.dailyStepDao().insertAll(decoded.dailySteps)
                if (decoded.fastingSessions.isNotEmpty()) db.fastingDao().insertAll(decoded.fastingSessions)
                if (decoded.bodyMeasurements.isNotEmpty()) db.bodyMeasurementDao().insertAll(decoded.bodyMeasurements)
                if (decoded.customFoods.isNotEmpty()) db.customFoodDao().insertAll(decoded.customFoods)
            }
            val p = decoded.profile
            val existing = prefs.getProfileOnce()
            prefs.saveProfile(
                existing.copy(
                    onboardingCompleted = true,
                    gender = p.gender,
                    age = p.age,
                    heightCm = p.heightCm,
                    currentWeightKg = p.currentWeightKg,
                    targetWeightKg = p.targetWeightKg,
                    activityLevel = p.activityLevel,
                    goalMode = p.goalMode,
                    lossPace = p.lossPace,
                    dailyCalorieTarget = p.dailyCalorieTarget,
                    carbRatioPct = p.carbRatioPct,
                    proteinRatioPct = p.proteinRatioPct,
                    fatRatioPct = p.fatRatioPct,
                    dailyWaterTargetMl = p.dailyWaterTargetMl,
                    includeExerciseInBudget = p.includeExerciseInBudget,
                    customBowlGrams = p.customBowlGrams,
                    dailyStepTarget = p.dailyStepTarget
                )
            )
        }
    }
}
