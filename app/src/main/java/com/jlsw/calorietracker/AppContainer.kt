package com.jlsw.calorietracker

import android.content.Context
import com.jlsw.calorietracker.data.ai.FoodVisionClient
import com.jlsw.calorietracker.data.ai.ImagePreprocessor
import com.jlsw.calorietracker.data.ai.OkHttpFoodVisionClient
import com.jlsw.calorietracker.data.local.AppDatabase
import com.jlsw.calorietracker.data.local.FoodLibraryRepository
import com.jlsw.calorietracker.data.local.HealthRepository
import com.jlsw.calorietracker.data.local.UserPreferencesRepository
import com.jlsw.calorietracker.data.sensor.FastingNotificationScheduler
import com.jlsw.calorietracker.data.sensor.ReminderScheduler
import com.jlsw.calorietracker.data.sensor.StepCounterManager
import com.jlsw.calorietracker.data.update.GitHubReleaseUpdater

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase by lazy { AppDatabase.build(appContext) }
    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }
    val healthRepository: HealthRepository by lazy {
        HealthRepository(database, preferencesRepository)
    }
    val foodLibraryRepository: FoodLibraryRepository by lazy {
        FoodLibraryRepository(appContext, database.customFoodDao(), database.mealDao())
    }
    val foodVisionClient: FoodVisionClient by lazy { OkHttpFoodVisionClient() }
    val imagePreprocessor: ImagePreprocessor by lazy { ImagePreprocessor(appContext) }
    val stepCounterManager: StepCounterManager by lazy {
        StepCounterManager(appContext, healthRepository)
    }
    val fastingNotificationScheduler: FastingNotificationScheduler by lazy {
        FastingNotificationScheduler(appContext)
    }
    val reminderScheduler: ReminderScheduler by lazy {
        ReminderScheduler(appContext)
    }
    val releaseUpdater: GitHubReleaseUpdater by lazy { GitHubReleaseUpdater() }
}
