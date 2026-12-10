package com.jlsw.calorietracker.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jlsw.calorietracker.core.calc.ActivityLevel
import com.jlsw.calorietracker.core.calc.DailyTargets
import com.jlsw.calorietracker.core.calc.Gender
import com.jlsw.calorietracker.core.calc.GoalMode
import com.jlsw.calorietracker.core.calc.LossPace
import com.jlsw.calorietracker.core.calc.MetabolicCalculator
import com.jlsw.calorietracker.data.local.DateUtils
import com.jlsw.calorietracker.data.local.HealthRepository
import com.jlsw.calorietracker.data.local.UserProfilePrefs
import com.jlsw.calorietracker.data.local.entity.BodyMeasurementEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val gender: Gender = Gender.FEMALE,
    val ageText: String = "26",
    val heightText: String = "165",
    val weightText: String = "58.0",
    val targetWeightText: String = "53.0",
    val activityLevel: ActivityLevel = ActivityLevel.LIGHT,
    val goalMode: GoalMode = GoalMode.LOSE,
    val lossPace: LossPace = LossPace.STANDARD,
    val errorMessage: String? = null,
    val saving: Boolean = false
) {
    val previewTargets: DailyTargets
        get() {
            val age = ageText.toIntOrNull()?.coerceIn(10, 100) ?: 26
            val height = heightText.toDoubleOrNull()?.coerceIn(100.0, 250.0) ?: 165.0
            val weight = weightText.toDoubleOrNull()?.coerceIn(25.0, 250.0) ?: 58.0
            return MetabolicCalculator.calculateTargets(
                gender = gender,
                age = age,
                heightCm = height,
                weightKg = weight,
                activity = activityLevel,
                goal = goalMode,
                lossPace = lossPace
            )
        }

    val estimatedGoalDays: Int?
        get() {
            val weight = weightText.toDoubleOrNull() ?: return null
            val target = targetWeightText.toDoubleOrNull() ?: return null
            val delta = when (goalMode) {
                GoalMode.LOSE -> -lossPace.deficitKcal
                GoalMode.GAIN -> GoalMode.GAIN.deltaKcal
                GoalMode.MAINTAIN -> 0
            }
            return MetabolicCalculator.estimateGoalDays(weight, target, delta)
        }
}

class OnboardingViewModel(
    private val repository: HealthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun setGender(gender: Gender) = _uiState.update { it.copy(gender = gender, errorMessage = null) }
    fun setAge(v: String) = _uiState.update { it.copy(ageText = v, errorMessage = null) }
    fun setHeight(v: String) = _uiState.update { it.copy(heightText = v, errorMessage = null) }
    fun setWeight(v: String) = _uiState.update { it.copy(weightText = v, errorMessage = null) }
    fun setTargetWeight(v: String) = _uiState.update { it.copy(targetWeightText = v, errorMessage = null) }
    fun setActivity(v: ActivityLevel) = _uiState.update { it.copy(activityLevel = v, errorMessage = null) }
    fun setGoal(v: GoalMode) = _uiState.update { it.copy(goalMode = v, errorMessage = null) }
    fun setLossPace(v: LossPace) = _uiState.update { it.copy(lossPace = v, errorMessage = null) }

    fun submit(onDone: () -> Unit) {
        val state = _uiState.value
        val age = state.ageText.toIntOrNull()
        val height = state.heightText.toDoubleOrNull()
        val weight = state.weightText.toDoubleOrNull()
        val targetWeight = state.targetWeightText.toDoubleOrNull()

        if (age == null || age !in 10..100) {
            _uiState.update { it.copy(errorMessage = "请输入 10~100 之间的有效年龄") }
            return
        }
        if (height == null || height !in 100.0..250.0) {
            _uiState.update { it.copy(errorMessage = "请输入 100~250 cm 之间的有效身高") }
            return
        }
        if (weight == null || weight !in 25.0..250.0) {
            _uiState.update { it.copy(errorMessage = "请输入 25~250 kg 之间的有效当前体重") }
            return
        }
        val cleanTargetWeight = targetWeight?.coerceIn(25.0, 250.0) ?: weight
        val targets = MetabolicCalculator.calculateTargets(
            gender = state.gender,
            age = age,
            heightCm = height,
            weightKg = weight,
            activity = state.activityLevel,
            goal = state.goalMode,
            lossPace = state.lossPace
        )

        viewModelScope.launch {
            _uiState.update { it.copy(saving = true) }
            repository.saveProfile(
                UserProfilePrefs(
                    onboardingCompleted = true,
                    gender = state.gender,
                    age = age,
                    heightCm = height,
                    currentWeightKg = weight,
                    targetWeightKg = cleanTargetWeight,
                    activityLevel = state.activityLevel,
                    goalMode = state.goalMode,
                    lossPace = state.lossPace,
                    dailyCalorieTarget = targets.calorieTarget,
                    carbRatioPct = 50,
                    proteinRatioPct = 25,
                    fatRatioPct = 25,
                    dailyWaterTargetMl = targets.waterTargetMl,
                    includeExerciseInBudget = true
                )
            )
            repository.recordBodyMeasurement(
                BodyMeasurementEntity(
                    date = DateUtils.todayDate(),
                    recordedAtEpochMs = System.currentTimeMillis(),
                    weightKg = weight
                )
            )
            _uiState.update { it.copy(saving = false) }
            onDone()
        }
    }

    companion object {
        fun factory(repository: HealthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    OnboardingViewModel(repository) as T
            }
    }
}
