package com.jlsw.calorietracker.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jlsw.calorietracker.core.calc.ActivityLevel
import com.jlsw.calorietracker.core.calc.Gender
import com.jlsw.calorietracker.core.calc.GoalMode
import com.jlsw.calorietracker.core.calc.LossPace
import com.jlsw.calorietracker.data.local.entity.AiProtocol
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

enum class AppThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色石白"),
    DARK("暗夜黑")
}

data class UserProfilePrefs(
    val onboardingCompleted: Boolean = false,
    val gender: Gender = Gender.FEMALE,
    val age: Int = 26,
    val heightCm: Double = 165.0,
    val currentWeightKg: Double = 58.0,
    val targetWeightKg: Double = 53.0,
    val activityLevel: ActivityLevel = ActivityLevel.LIGHT,
    val goalMode: GoalMode = GoalMode.LOSE,
    val lossPace: LossPace = LossPace.STANDARD,
    val dailyCalorieTarget: Int = 1500,
    val carbRatioPct: Int = 50,
    val proteinRatioPct: Int = 25,
    val fatRatioPct: Int = 25,
    val dailyWaterTargetMl: Int = 2000,
    val includeExerciseInBudget: Boolean = true,
    val customBowlGrams: Int = 180,
    val dailyStepTarget: Int = 8000,
    val mealReminderEnabled: Boolean = false,
    val breakfastTime: String = "08:30",
    val lunchTime: String = "12:30",
    val dinnerTime: String = "18:30",
    val waterReminderEnabled: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM
)

data class AiConfigPrefs(
    val presetId: String = "zhipu_glm4v_flash",
    val protocol: AiProtocol = AiProtocol.OPENAI_COMPATIBLE,
    val baseUrl: String = "https://open.bigmodel.cn/api/paas/v4",
    val modelName: String = "glm-4v-flash",
    val apiKey: String = ""
)

data class UpdateConfigPrefs(
    val githubRepo: String = "lyouroboros109/qingji-calorie-tracker",
    val githubToken: String = "",
    val autoCheckOnLaunch: Boolean = true
)

class UserPreferencesRepository(context: Context) {

    private val dataStore = context.applicationContext.userPrefsDataStore

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val GENDER = stringPreferencesKey("gender")
        val AGE = intPreferencesKey("age")
        val HEIGHT_CM = doublePreferencesKey("height_cm")
        val CURRENT_WEIGHT_KG = doublePreferencesKey("current_weight_kg")
        val TARGET_WEIGHT_KG = doublePreferencesKey("target_weight_kg")
        val ACTIVITY_LEVEL = stringPreferencesKey("activity_level")
        val GOAL_MODE = stringPreferencesKey("goal_mode")
        val LOSS_PACE = stringPreferencesKey("loss_pace")
        val DAILY_CALORIE_TARGET = intPreferencesKey("daily_calorie_target")
        val CARB_RATIO_PCT = intPreferencesKey("carb_ratio_pct")
        val PROTEIN_RATIO_PCT = intPreferencesKey("protein_ratio_pct")
        val FAT_RATIO_PCT = intPreferencesKey("fat_ratio_pct")
        val DAILY_WATER_TARGET_ML = intPreferencesKey("daily_water_target_ml")
        val INCLUDE_EXERCISE_IN_BUDGET = booleanPreferencesKey("include_exercise_in_budget")
        val CUSTOM_BOWL_GRAMS = intPreferencesKey("custom_bowl_grams")
        val DAILY_STEP_TARGET = intPreferencesKey("daily_step_target")
        val MEAL_REMINDER_ENABLED = booleanPreferencesKey("meal_reminder_enabled")
        val BREAKFAST_TIME = stringPreferencesKey("breakfast_time")
        val LUNCH_TIME = stringPreferencesKey("lunch_time")
        val DINNER_TIME = stringPreferencesKey("dinner_time")
        val WATER_REMINDER_ENABLED = booleanPreferencesKey("water_reminder_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")

        val AI_PRESET_ID = stringPreferencesKey("ai_preset_id")
        val AI_PROTOCOL = stringPreferencesKey("ai_protocol")
        val AI_BASE_URL = stringPreferencesKey("ai_base_url")
        val AI_MODEL_NAME = stringPreferencesKey("ai_model_name")
        val AI_API_KEY = stringPreferencesKey("ai_api_key")

        val UPDATE_GITHUB_REPO = stringPreferencesKey("update_github_repo")
        val UPDATE_GITHUB_TOKEN = stringPreferencesKey("update_github_token")
        val UPDATE_AUTO_CHECK = booleanPreferencesKey("update_auto_check")
    }

    val profileFlow: Flow<UserProfilePrefs> = dataStore.data.map { prefs ->
        UserProfilePrefs(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            gender = prefs[Keys.GENDER]?.let { name -> Gender.entries.firstOrNull { it.name == name } }
                ?: Gender.FEMALE,
            age = prefs[Keys.AGE] ?: 26,
            heightCm = prefs[Keys.HEIGHT_CM] ?: 165.0,
            currentWeightKg = prefs[Keys.CURRENT_WEIGHT_KG] ?: 58.0,
            targetWeightKg = prefs[Keys.TARGET_WEIGHT_KG] ?: 53.0,
            activityLevel = prefs[Keys.ACTIVITY_LEVEL]?.let { name ->
                ActivityLevel.entries.firstOrNull { it.name == name }
            } ?: ActivityLevel.LIGHT,
            goalMode = prefs[Keys.GOAL_MODE]?.let { name ->
                GoalMode.entries.firstOrNull { it.name == name }
            } ?: GoalMode.LOSE,
            lossPace = prefs[Keys.LOSS_PACE]?.let { name ->
                LossPace.entries.firstOrNull { it.name == name }
            } ?: LossPace.STANDARD,
            dailyCalorieTarget = prefs[Keys.DAILY_CALORIE_TARGET] ?: 1500,
            carbRatioPct = prefs[Keys.CARB_RATIO_PCT] ?: 50,
            proteinRatioPct = prefs[Keys.PROTEIN_RATIO_PCT] ?: 25,
            fatRatioPct = prefs[Keys.FAT_RATIO_PCT] ?: 25,
            dailyWaterTargetMl = prefs[Keys.DAILY_WATER_TARGET_ML] ?: 2000,
            includeExerciseInBudget = prefs[Keys.INCLUDE_EXERCISE_IN_BUDGET] ?: true,
            customBowlGrams = prefs[Keys.CUSTOM_BOWL_GRAMS] ?: 180,
            dailyStepTarget = prefs[Keys.DAILY_STEP_TARGET] ?: 8000,
            mealReminderEnabled = prefs[Keys.MEAL_REMINDER_ENABLED] ?: false,
            breakfastTime = prefs[Keys.BREAKFAST_TIME] ?: "08:30",
            lunchTime = prefs[Keys.LUNCH_TIME] ?: "12:30",
            dinnerTime = prefs[Keys.DINNER_TIME] ?: "18:30",
            waterReminderEnabled = prefs[Keys.WATER_REMINDER_ENABLED] ?: false,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                AppThemeMode.entries.firstOrNull { it.name == name }
            } ?: AppThemeMode.SYSTEM
        )
    }

    val aiConfigFlow: Flow<AiConfigPrefs> = dataStore.data.map { prefs ->
        AiConfigPrefs(
            presetId = prefs[Keys.AI_PRESET_ID] ?: "zhipu_glm4v_flash",
            protocol = prefs[Keys.AI_PROTOCOL]?.let { name ->
                AiProtocol.entries.firstOrNull { it.name == name }
            } ?: AiProtocol.OPENAI_COMPATIBLE,
            baseUrl = prefs[Keys.AI_BASE_URL] ?: "https://open.bigmodel.cn/api/paas/v4",
            modelName = prefs[Keys.AI_MODEL_NAME] ?: "glm-4v-flash",
            apiKey = prefs[Keys.AI_API_KEY] ?: ""
        )
    }

    val updateConfigFlow: Flow<UpdateConfigPrefs> = dataStore.data.map { prefs ->
        UpdateConfigPrefs(
            githubRepo = prefs[Keys.UPDATE_GITHUB_REPO] ?: "lyouroboros109/qingji-calorie-tracker",
            githubToken = prefs[Keys.UPDATE_GITHUB_TOKEN] ?: "",
            autoCheckOnLaunch = prefs[Keys.UPDATE_AUTO_CHECK] ?: true
        )
    }

    suspend fun getProfileOnce(): UserProfilePrefs = profileFlow.first()
    suspend fun getAiConfigOnce(): AiConfigPrefs = aiConfigFlow.first()
    suspend fun getUpdateConfigOnce(): UpdateConfigPrefs = updateConfigFlow.first()

    suspend fun saveProfile(profile: UserProfilePrefs) {
        dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = profile.onboardingCompleted
            prefs[Keys.GENDER] = profile.gender.name
            prefs[Keys.AGE] = profile.age
            prefs[Keys.HEIGHT_CM] = profile.heightCm
            prefs[Keys.CURRENT_WEIGHT_KG] = profile.currentWeightKg
            prefs[Keys.TARGET_WEIGHT_KG] = profile.targetWeightKg
            prefs[Keys.ACTIVITY_LEVEL] = profile.activityLevel.name
            prefs[Keys.GOAL_MODE] = profile.goalMode.name
            prefs[Keys.LOSS_PACE] = profile.lossPace.name
            prefs[Keys.DAILY_CALORIE_TARGET] = profile.dailyCalorieTarget
            prefs[Keys.CARB_RATIO_PCT] = profile.carbRatioPct
            prefs[Keys.PROTEIN_RATIO_PCT] = profile.proteinRatioPct
            prefs[Keys.FAT_RATIO_PCT] = profile.fatRatioPct
            prefs[Keys.DAILY_WATER_TARGET_ML] = profile.dailyWaterTargetMl
            prefs[Keys.INCLUDE_EXERCISE_IN_BUDGET] = profile.includeExerciseInBudget
            prefs[Keys.CUSTOM_BOWL_GRAMS] = profile.customBowlGrams
            prefs[Keys.DAILY_STEP_TARGET] = profile.dailyStepTarget
            prefs[Keys.MEAL_REMINDER_ENABLED] = profile.mealReminderEnabled
            prefs[Keys.BREAKFAST_TIME] = profile.breakfastTime
            prefs[Keys.LUNCH_TIME] = profile.lunchTime
            prefs[Keys.DINNER_TIME] = profile.dinnerTime
            prefs[Keys.WATER_REMINDER_ENABLED] = profile.waterReminderEnabled
            prefs[Keys.THEME_MODE] = profile.themeMode.name
        }
    }

    suspend fun updateThemeMode(mode: AppThemeMode) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun updateCurrentWeight(weightKg: Double) {
        dataStore.edit { prefs ->
            prefs[Keys.CURRENT_WEIGHT_KG] = weightKg
        }
    }

    suspend fun saveAiConfig(config: AiConfigPrefs) {
        dataStore.edit { prefs ->
            prefs[Keys.AI_PRESET_ID] = config.presetId
            prefs[Keys.AI_PROTOCOL] = config.protocol.name
            prefs[Keys.AI_BASE_URL] = config.baseUrl.trim()
            prefs[Keys.AI_MODEL_NAME] = config.modelName.trim()
            prefs[Keys.AI_API_KEY] = config.apiKey.trim()
        }
    }

    suspend fun saveUpdateConfig(config: UpdateConfigPrefs) {
        dataStore.edit { prefs ->
            prefs[Keys.UPDATE_GITHUB_REPO] = config.githubRepo.trim()
            prefs[Keys.UPDATE_GITHUB_TOKEN] = config.githubToken.trim()
            prefs[Keys.UPDATE_AUTO_CHECK] = config.autoCheckOnLaunch
        }
    }
}
