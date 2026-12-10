package com.jlsw.calorietracker.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jlsw.calorietracker.core.calc.ActivityLevel
import com.jlsw.calorietracker.core.calc.GoalMode
import com.jlsw.calorietracker.core.calc.MetabolicCalculator
import com.jlsw.calorietracker.data.ai.AiProviderPreset
import com.jlsw.calorietracker.data.ai.AiProviderPresets
import com.jlsw.calorietracker.data.ai.FoodVisionClient
import com.jlsw.calorietracker.data.ai.VisionException
import com.jlsw.calorietracker.data.local.AiConfigPrefs
import com.jlsw.calorietracker.data.local.HealthRepository
import com.jlsw.calorietracker.data.local.UserProfilePrefs
import com.jlsw.calorietracker.data.local.entity.AiProtocol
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

    val profile: UserProfilePrefs = UserProfilePrefs(),
    val calorieTargetText: String = "1500",
    val waterTargetText: String = "2000",
    val targetWeightText: String = "53.0",
    val carbPctText: String = "50",
    val proteinPctText: String = "25",
    val fatPctText: String = "25",
    val includeExerciseInBudget: Boolean = true,

    val feedbackMessage: String? = null
)

class SettingsViewModel(
    private val repository: HealthRepository,
    private val visionClient: FoodVisionClient
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val ai = repository.getAiConfigOnce()
            val profile = repository.getProfileOnce()
            _uiState.update {
                it.copy(
                    presetId = ai.presetId,
                    protocol = ai.protocol,
                    baseUrl = ai.baseUrl,
                    modelName = ai.modelName,
                    apiKey = ai.apiKey,
                    profile = profile,
                    calorieTargetText = profile.dailyCalorieTarget.toString(),
                    waterTargetText = profile.dailyWaterTargetMl.toString(),
                    targetWeightText = profile.targetWeightKg.toString(),
                    carbPctText = profile.carbRatioPct.toString(),
                    proteinPctText = profile.proteinRatioPct.toString(),
                    fatPctText = profile.fatRatioPct.toString(),
                    includeExerciseInBudget = profile.includeExerciseInBudget
                )
            }
        }
    }

    fun selectPreset(preset: AiProviderPreset) {
        _uiState.update {
            it.copy(
                presetId = preset.id,
                protocol = preset.protocol,
                baseUrl = preset.baseUrl,
                modelName = preset.defaultModel,
                testStatusMessage = null
            )
        }
    }

    fun updateBaseUrl(v: String) = _uiState.update { it.copy(baseUrl = v, testStatusMessage = null) }
    fun updateModelName(v: String) = _uiState.update { it.copy(modelName = v, testStatusMessage = null) }
    fun updateApiKey(v: String) = _uiState.update { it.copy(apiKey = v, testStatusMessage = null) }

    fun saveAiConfig() {
        val s = _uiState.value
        viewModelScope.launch {
            repository.saveAiConfig(
                AiConfigPrefs(
                    presetId = s.presetId,
                    protocol = s.protocol,
                    baseUrl = s.baseUrl.trim(),
                    modelName = s.modelName.trim(),
                    apiKey = s.apiKey.trim()
                )
            )
            _uiState.update { it.copy(feedbackMessage = "AI 模型配置已保存") }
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

    fun updateActivityAndGoal(activity: ActivityLevel, goal: GoalMode) {
        val p = _uiState.value.profile.copy(activityLevel = activity, goalMode = goal)
        val targets = MetabolicCalculator.calculateTargets(
            gender = p.gender,
            age = p.age,
            heightCm = p.heightCm,
            weightKg = p.currentWeightKg,
            activity = activity,
            goal = goal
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

        viewModelScope.launch {
            val updated = s.profile.copy(
                dailyCalorieTarget = kcal,
                dailyWaterTargetMl = water,
                targetWeightKg = targetW,
                carbRatioPct = cPct,
                proteinRatioPct = pPct,
                fatRatioPct = fPct,
                includeExerciseInBudget = s.includeExerciseInBudget
            )
            repository.saveProfile(updated)
            _uiState.update { it.copy(profile = updated, feedbackMessage = "每日目标设置已保存") }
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

    companion object {
        fun factory(
            repository: HealthRepository,
            visionClient: FoodVisionClient
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SettingsViewModel(repository, visionClient) as T
        }
    }
}
