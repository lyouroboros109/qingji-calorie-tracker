package com.jlsw.calorietracker.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jlsw.calorietracker.core.calc.ActivityLevel
import com.jlsw.calorietracker.core.calc.GoalMode
import com.jlsw.calorietracker.core.calc.LossPace
import com.jlsw.calorietracker.core.calc.MetabolicCalculator
import com.jlsw.calorietracker.data.ai.AiModelCatalogHelper
import com.jlsw.calorietracker.data.ai.AiProviderPreset
import com.jlsw.calorietracker.data.ai.AiProviderPresets
import com.jlsw.calorietracker.data.ai.FoodVisionClient
import com.jlsw.calorietracker.data.ai.VisionException
import com.jlsw.calorietracker.data.local.AiConfigPrefs
import com.jlsw.calorietracker.data.local.AppThemeMode
import com.jlsw.calorietracker.data.local.HealthRepository
import com.jlsw.calorietracker.data.local.UpdateConfigPrefs
import com.jlsw.calorietracker.data.local.UserProfilePrefs
import com.jlsw.calorietracker.data.local.entity.AiProtocol
import com.jlsw.calorietracker.data.sensor.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val presetId: String = "zhipu_glm4v_flash",
    val protocol: AiProtocol = AiProtocol.OPENAI_COMPATIBLE,
    val baseUrl: String = "https://open.bigmodel.cn/api/paas/v4",
    val modelName: String = "glm-4v-flash",
    val apiKey: String = "",
    val testingConnection: Boolean = false,
    val testStatusMessage: String? = null,
    val testSucceeded: Boolean = false,
    val fetchingModels: Boolean = false,
    val fetchedModels: List<String> = emptyList(),
    val showModelPicker: Boolean = false,
    val modelFetchError: String? = null,

    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,

    val profile: UserProfilePrefs = UserProfilePrefs(),
    val calorieTargetText: String = "1500",
    val waterTargetText: String = "2000",
    val targetWeightText: String = "53.0",
    val carbPctText: String = "50",
    val proteinPctText: String = "25",
    val fatPctText: String = "25",
    val includeExerciseInBudget: Boolean = true,
    val customBowlGramsText: String = "180",
    val dailyStepTargetText: String = "8000",

    val mealReminderEnabled: Boolean = false,
    val breakfastTime: String = "08:30",
    val lunchTime: String = "12:30",
    val dinnerTime: String = "18:30",
    val waterReminderEnabled: Boolean = false,

    val githubRepo: String = "lyouroboros109/qingji-calorie-tracker",
    val githubToken: String = "",
    val autoCheckOnLaunch: Boolean = true,

    val feedbackMessage: String? = null
)

class SettingsViewModel(
    private val repository: HealthRepository,
    private val visionClient: FoodVisionClient,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val ai = repository.getAiConfigOnce()
            val profile = repository.getProfileOnce()
            val updateCfg = repository.getUpdateConfigOnce()
            _uiState.update {
                it.copy(
                    presetId = ai.presetId,
                    protocol = ai.protocol,
                    baseUrl = ai.baseUrl,
                    modelName = ai.modelName,
                    apiKey = ai.apiKey,
                    themeMode = profile.themeMode,
                    profile = profile,
                    calorieTargetText = profile.dailyCalorieTarget.toString(),
                    waterTargetText = profile.dailyWaterTargetMl.toString(),
                    targetWeightText = profile.targetWeightKg.toString(),
                    carbPctText = profile.carbRatioPct.toString(),
                    proteinPctText = profile.proteinRatioPct.toString(),
                    fatPctText = profile.fatRatioPct.toString(),
                    includeExerciseInBudget = profile.includeExerciseInBudget,
                    customBowlGramsText = profile.customBowlGrams.toString(),
                    dailyStepTargetText = profile.dailyStepTarget.toString(),
                    mealReminderEnabled = profile.mealReminderEnabled,
                    breakfastTime = profile.breakfastTime,
                    lunchTime = profile.lunchTime,
                    dinnerTime = profile.dinnerTime,
                    waterReminderEnabled = profile.waterReminderEnabled,
                    githubRepo = updateCfg.githubRepo,
                    githubToken = updateCfg.githubToken,
                    autoCheckOnLaunch = updateCfg.autoCheckOnLaunch
                )
            }
        }
    }

    fun selectThemeMode(mode: AppThemeMode) {
        _uiState.update { it.copy(themeMode = mode, profile = it.profile.copy(themeMode = mode)) }
        viewModelScope.launch {
            repository.updateThemeMode(mode)
        }
    }

    fun selectPreset(preset: AiProviderPreset) {
        _uiState.update {
            it.copy(
                presetId = preset.id,
                protocol = preset.protocol,
                baseUrl = preset.baseUrl,
                modelName = preset.defaultModel,
                testStatusMessage = null,
                modelFetchError = null,
                fetchedModels = emptyList()
            )
        }
    }

    fun updateProtocol(protocol: AiProtocol) =
        _uiState.update { it.copy(protocol = protocol, testStatusMessage = null, modelFetchError = null) }

    fun updateBaseUrl(v: String) = _uiState.update { it.copy(baseUrl = v, testStatusMessage = null, modelFetchError = null) }
    fun updateModelName(v: String) = _uiState.update { it.copy(modelName = v, testStatusMessage = null) }
    fun updateApiKey(v: String) = _uiState.update { it.copy(apiKey = v, testStatusMessage = null, modelFetchError = null) }

    fun fetchModelsFromEndpoint() {
        val s = _uiState.value
        if (s.fetchingModels) return
        val config = AiConfigPrefs(
            presetId = s.presetId,
            protocol = s.protocol,
            baseUrl = AiModelCatalogHelper.normalizeBaseUrl(s.baseUrl),
            modelName = s.modelName.trim(),
            apiKey = s.apiKey.trim()
        )
        viewModelScope.launch {
            _uiState.update { it.copy(fetchingModels = true, modelFetchError = null) }
            val result = visionClient.fetchModels(config)
            result.fold(
                onSuccess = { fetched ->
                    val urlUpdated = fetched.resolvedBaseUrl != s.baseUrl.trim()
                    _uiState.update {
                        it.copy(
                            fetchingModels = false,
                            baseUrl = fetched.resolvedBaseUrl,
                            fetchedModels = fetched.models,
                            showModelPicker = true,
                            modelFetchError = null,
                            feedbackMessage = if (urlUpdated) {
                                "已自动补全接口地址并拉取到 ${fetched.models.size} 个模型"
                            } else {
                                "成功拉取 ${fetched.models.size} 个可用模型"
                            }
                        )
                    }
                },
                onFailure = { err ->
                    val msg = (err as? VisionException)?.userMessage ?: err.message ?: "拉取模型失败"
                    _uiState.update {
                        it.copy(
                            fetchingModels = false,
                            modelFetchError = msg
                        )
                    }
                }
            )
        }
    }

    fun pickModel(modelId: String) {
        _uiState.update {
            it.copy(
                modelName = modelId,
                showModelPicker = false,
                testStatusMessage = null
            )
        }
    }

    fun dismissModelPicker() {
        _uiState.update { it.copy(showModelPicker = false) }
    }

    fun saveAiConfig() {
        val s = _uiState.value
        viewModelScope.launch {
            val cleanBase = AiModelCatalogHelper.normalizeBaseUrl(s.baseUrl)
            repository.saveAiConfig(
                AiConfigPrefs(
                    presetId = s.presetId,
                    protocol = s.protocol,
                    baseUrl = cleanBase,
                    modelName = s.modelName.trim(),
                    apiKey = s.apiKey.trim()
                )
            )
            _uiState.update { it.copy(baseUrl = cleanBase, feedbackMessage = "AI 模型配置已保存") }
        }
    }

    fun testAiConnection() {
        val s = _uiState.value
        val config = AiConfigPrefs(
            presetId = s.presetId,
            protocol = s.protocol,
            baseUrl = s.baseUrl.trim(),
            modelName = s.modelName.trim(),
            apiKey = s.apiKey.trim()
        )
        viewModelScope.launch {
            repository.saveAiConfig(config)
            _uiState.update { it.copy(testingConnection = true, testStatusMessage = null) }
            val result = visionClient.testConnection(config)
            result.fold(
                onSuccess = { msg ->
                    _uiState.update {
                        it.copy(testingConnection = false, testSucceeded = true, testStatusMessage = msg)
                    }
                },
                onFailure = { err ->
                    val msg = (err as? VisionException)?.userMessage ?: err.message ?: "连接失败"
                    _uiState.update {
                        it.copy(testingConnection = false, testSucceeded = false, testStatusMessage = msg)
                    }
                }
            )
        }
    }

    fun updateCalorieTarget(v: String) = _uiState.update { it.copy(calorieTargetText = v) }
    fun updateWaterTarget(v: String) = _uiState.update { it.copy(waterTargetText = v) }
    fun updateTargetWeight(v: String) = _uiState.update { it.copy(targetWeightText = v) }
    fun updateCarbPct(v: String) = _uiState.update { it.copy(carbPctText = v) }
    fun updateProteinPct(v: String) = _uiState.update { it.copy(proteinPctText = v) }
    fun updateFatPct(v: String) = _uiState.update { it.copy(fatPctText = v) }
    fun updateIncludeExercise(enabled: Boolean) = _uiState.update { it.copy(includeExerciseInBudget = enabled) }
    fun updateCustomBowlGrams(v: String) = _uiState.update { it.copy(customBowlGramsText = v) }
    fun updateDailyStepTarget(v: String) = _uiState.update { it.copy(dailyStepTargetText = v) }

    fun updateActivityAndGoal(
        activity: ActivityLevel,
        goal: GoalMode,
        lossPace: LossPace = _uiState.value.profile.lossPace
    ) {
        val p = _uiState.value.profile.copy(
            activityLevel = activity,
            goalMode = goal,
            lossPace = lossPace
        )
        val targets = MetabolicCalculator.calculateTargets(
            gender = p.gender,
            age = p.age,
            heightCm = p.heightCm,
            weightKg = p.currentWeightKg,
            activity = activity,
            goal = goal,
            lossPace = lossPace
        )
        _uiState.update {
            it.copy(
                profile = p,
                calorieTargetText = targets.calorieTarget.toString(),
                waterTargetText = targets.waterTargetMl.toString(),
                feedbackMessage = "已按身体参数重算推荐目标，点保存生效"
            )
        }
    }

    fun saveTargets() {
        val s = _uiState.value
        val kcal = s.calorieTargetText.toIntOrNull()?.coerceIn(800, 6000) ?: s.profile.dailyCalorieTarget
        val water = s.waterTargetText.toIntOrNull()?.coerceIn(500, 6000) ?: s.profile.dailyWaterTargetMl
        val targetW = s.targetWeightText.toDoubleOrNull()?.coerceIn(25.0, 250.0) ?: s.profile.targetWeightKg
        val cPct = s.carbPctText.toIntOrNull()?.coerceIn(5, 85) ?: 50
        val pPct = s.proteinPctText.toIntOrNull()?.coerceIn(5, 85) ?: 25
        val fPct = s.fatPctText.toIntOrNull()?.coerceIn(5, 85) ?: 25
        val bowlGrams = s.customBowlGramsText.toIntOrNull()?.coerceIn(80, 450) ?: s.profile.customBowlGrams
        val stepTarget = s.dailyStepTargetText.toIntOrNull()?.coerceIn(1000, 50000) ?: s.profile.dailyStepTarget

        viewModelScope.launch {
            val latest = repository.getProfileOnce()
            val updated = latest.copy(
                activityLevel = s.profile.activityLevel,
                goalMode = s.profile.goalMode,
                lossPace = s.profile.lossPace,
                dailyCalorieTarget = kcal,
                dailyWaterTargetMl = water,
                targetWeightKg = targetW,
                carbRatioPct = cPct,
                proteinRatioPct = pPct,
                fatRatioPct = fPct,
                includeExerciseInBudget = s.includeExerciseInBudget,
                customBowlGrams = bowlGrams,
                dailyStepTarget = stepTarget
            )
            repository.saveProfile(updated)
            _uiState.update {
                it.copy(
                    profile = updated,
                    customBowlGramsText = bowlGrams.toString(),
                    dailyStepTargetText = stepTarget.toString(),
                    feedbackMessage = "每日目标与偏好已保存"
                )
            }
        }
    }

    // Reminders
    fun setMealReminderEnabled(enabled: Boolean) = _uiState.update { it.copy(mealReminderEnabled = enabled) }
    fun updateBreakfastTime(v: String) = _uiState.update { it.copy(breakfastTime = v) }
    fun updateLunchTime(v: String) = _uiState.update { it.copy(lunchTime = v) }
    fun updateDinnerTime(v: String) = _uiState.update { it.copy(dinnerTime = v) }
    fun setWaterReminderEnabled(enabled: Boolean) = _uiState.update { it.copy(waterReminderEnabled = enabled) }

    fun saveReminders() {
        val s = _uiState.value
        val bTime = normalizeHhmm(s.breakfastTime, "08:30")
        val lTime = normalizeHhmm(s.lunchTime, "12:30")
        val dTime = normalizeHhmm(s.dinnerTime, "18:30")
        viewModelScope.launch {
            val latest = repository.getProfileOnce()
            val updated = latest.copy(
                mealReminderEnabled = s.mealReminderEnabled,
                breakfastTime = bTime,
                lunchTime = lTime,
                dinnerTime = dTime,
                waterReminderEnabled = s.waterReminderEnabled
            )
            repository.saveProfile(updated)
            reminderScheduler.syncMealReminders(s.mealReminderEnabled, bTime, lTime, dTime)
            reminderScheduler.syncWaterReminder(s.waterReminderEnabled)
            _uiState.update {
                it.copy(
                    profile = updated,
                    breakfastTime = bTime,
                    lunchTime = lTime,
                    dinnerTime = dTime,
                    feedbackMessage = "定时提醒设置已保存生效"
                )
            }
        }
    }

    // Private GitHub Update Config
    fun updateGithubRepo(v: String) = _uiState.update { it.copy(githubRepo = v) }
    fun updateGithubToken(v: String) = _uiState.update { it.copy(githubToken = v) }
    fun updateAutoCheckOnLaunch(enabled: Boolean) = _uiState.update { it.copy(autoCheckOnLaunch = enabled) }

    fun buildCurrentUpdateConfig(): UpdateConfigPrefs {
        val s = _uiState.value
        return UpdateConfigPrefs(
            githubRepo = s.githubRepo.trim(),
            githubToken = s.githubToken.trim(),
            autoCheckOnLaunch = s.autoCheckOnLaunch
        )
    }

    fun saveUpdateConfig(showToast: Boolean = true) {
        val cfg = buildCurrentUpdateConfig()
        viewModelScope.launch {
            repository.saveUpdateConfig(cfg)
            if (showToast) {
                _uiState.update { it.copy(feedbackMessage = "私人仓库更新配置已保存") }
            }
        }
    }

    suspend fun buildBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            val res = repository.importBackupJson(rawJson)
            res.fold(
                onSuccess = {
                    val refreshed = repository.getProfileOnce()
                    _uiState.update {
                        it.copy(
                            profile = refreshed,
                            calorieTargetText = refreshed.dailyCalorieTarget.toString(),
                            waterTargetText = refreshed.dailyWaterTargetMl.toString(),
                            targetWeightText = refreshed.targetWeightKg.toString(),
                            includeExerciseInBudget = refreshed.includeExerciseInBudget,
                            customBowlGramsText = refreshed.customBowlGrams.toString(),
                            dailyStepTargetText = refreshed.dailyStepTarget.toString(),
                            feedbackMessage = "备份已恢复成功"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(feedbackMessage = "恢复失败：${err.message ?: "备份文件格式无效，未改动现有数据"}")
                    }
                }
            )
        }
    }

    fun clearFeedback() = _uiState.update { it.copy(feedbackMessage = null) }

    fun selectedPreset(): AiProviderPreset = AiProviderPresets.findById(_uiState.value.presetId)

    private fun normalizeHhmm(input: String, fallback: String): String {
        val parts = input.trim().replace("：", ":").split(":")
        if (parts.size != 2) return fallback
        val h = parts[0].toIntOrNull()?.takeIf { it in 0..23 } ?: return fallback
        val m = parts[1].toIntOrNull()?.takeIf { it in 0..59 } ?: return fallback
        return String.format("%02d:%02d", h, m)
    }

    companion object {
        fun factory(
            repository: HealthRepository,
            visionClient: FoodVisionClient,
            reminderScheduler: ReminderScheduler
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SettingsViewModel(repository, visionClient, reminderScheduler) as T
        }
    }
}
