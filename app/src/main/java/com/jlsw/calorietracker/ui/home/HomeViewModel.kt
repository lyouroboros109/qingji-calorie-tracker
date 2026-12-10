package com.jlsw.calorietracker.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jlsw.calorietracker.core.calc.EquivalentFood
import com.jlsw.calorietracker.core.calc.FoodEquivalents
import com.jlsw.calorietracker.core.calc.MetabolicCalculator
import com.jlsw.calorietracker.data.local.DateUtils
import com.jlsw.calorietracker.data.local.HealthRepository
import com.jlsw.calorietracker.data.local.UserProfilePrefs
import com.jlsw.calorietracker.data.local.entity.DailyStepEntity
import com.jlsw.calorietracker.data.local.entity.ExerciseRecordEntity
import com.jlsw.calorietracker.data.local.entity.MealItemEntity
import com.jlsw.calorietracker.data.local.entity.MealWithItems
import com.jlsw.calorietracker.data.local.entity.WaterRecordEntity
import com.jlsw.calorietracker.data.sensor.StepCounterManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs

data class HomeCalorieSummary(
    val targetKcal: Int,
    val effectiveBudgetKcal: Int,
    val eatenKcal: Int,
    val burnedKcal: Int,
    val remainingKcal: Int,
    val isOverBudget: Boolean,
    val progressFraction: Float,
    val equivalentText: String
)

object HomeDashboardCalculator {
    fun compute(
        targetKcal: Int,
        eatenKcal: Int,
        burnedKcal: Int,
        includeExerciseInBudget: Boolean,
        equivalentFood: EquivalentFood
    ): HomeCalorieSummary {
        val safeTarget = targetKcal.coerceAtLeast(1)
        val safeEaten = eatenKcal.coerceAtLeast(0)
        val safeBurned = burnedKcal.coerceAtLeast(0)
        val effectiveBudget = if (includeExerciseInBudget) safeTarget + safeBurned else safeTarget
        val remaining = effectiveBudget - safeEaten
        val overBudget = remaining < 0
        val progress = (safeEaten.toFloat() / effectiveBudget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        val eqText = "已摄入 ${FoodEquivalents.format(safeEaten, equivalentFood)}"

        return HomeCalorieSummary(
            targetKcal = safeTarget,
            effectiveBudgetKcal = effectiveBudget,
            eatenKcal = safeEaten,
            burnedKcal = safeBurned,
            remainingKcal = remaining,
            isOverBudget = overBudget,
            progressFraction = progress,
            equivalentText = eqText
        )
    }
}

data class HomeUiState(
    val selectedDate: String = DateUtils.todayDate(),
    val isToday: Boolean = true,
    val weekDays: List<DayRingItem> = emptyList(),
    val profile: UserProfilePrefs = UserProfilePrefs(),
    val summary: HomeCalorieSummary = HomeDashboardCalculator.compute(
        targetKcal = 1500,
        eatenKcal = 0,
        burnedKcal = 0,
        includeExerciseInBudget = true,
        equivalentFood = EquivalentFood.RICE_BOWL
    ),
    val equivalentFood: EquivalentFood = EquivalentFood.RICE_BOWL,
    val carbsG: Double = 0.0,
    val proteinG: Double = 0.0,
    val fatG: Double = 0.0,
    val carbTargetG: Int = 188,
    val proteinTargetG: Int = 94,
    val fatTargetG: Int = 42,
    val meals: List<MealWithItems> = emptyList(),
    val waterRecords: List<WaterRecordEntity> = emptyList(),
    val totalWaterMl: Int = 0,
    val exerciseRecords: List<ExerciseRecordEntity> = emptyList(),
    val stepRecord: DailyStepEntity? = null,
    val manualExerciseKcal: Int = 0
) {
    val remainingDisplayValue: Int get() = abs(summary.remainingKcal)
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val repository: HealthRepository,
    private val stepCounterManager: StepCounterManager
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(DateUtils.todayDate())
    private val equivalentIndexFlow = MutableStateFlow(0)

    private val dayDataFlow = selectedDateFlow.flatMapLatest { date ->
        combine(
            repository.observeMealsByDate(date),
            repository.observeWaterByDate(date),
            repository.observeExercisesByDate(date),
            repository.observeStepsByDate(date)
        ) { meals, water, exercises, steps ->
            DayBundle(date, meals, water, exercises, steps)
        }
    }

    private val weekKcalFlow = selectedDateFlow.flatMapLatest {
        val today = LocalDate.now()
        repository.observeDailyKcalBetween(
            fromDate = today.minusDays(6).toString(),
            toDate = today.toString()
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        dayDataFlow,
        repository.profileFlow,
        equivalentIndexFlow,
        weekKcalFlow
    ) { bundle, profile, eqIdx, weekKcalMap ->
        val allItems = bundle.meals.flatMap { it.items }
        val eatenKcal = allItems.sumOf { it.kcal }
        val carbsG = allItems.sumOf { it.carbsG }
        val proteinG = allItems.sumOf { it.proteinG }
        val fatG = allItems.sumOf { it.fatG }

        val manualExerciseKcal = bundle.exercises.sumOf { it.burnedKcal }
        val stepKcal = bundle.steps?.burnedKcal ?: 0
        val totalBurnedKcal = manualExerciseKcal + stepKcal

        val eqFood = EquivalentFood.entries[eqIdx % EquivalentFood.entries.size]
        val summary = HomeDashboardCalculator.compute(
            targetKcal = profile.dailyCalorieTarget,
            eatenKcal = eatenKcal,
            burnedKcal = totalBurnedKcal,
            includeExerciseInBudget = profile.includeExerciseInBudget,
            equivalentFood = eqFood
        )
        val (carbTarget, proteinTarget, fatTarget) = MetabolicCalculator.calculateMacroTargets(
            calorieTarget = profile.dailyCalorieTarget,
            carbRatioPct = profile.carbRatioPct,
            proteinRatioPct = profile.proteinRatioPct,
            fatRatioPct = profile.fatRatioPct
        )
        val weekDays = SevenDayStripBuilder.build(
            today = LocalDate.now(),
            selectedDate = bundle.date,
            kcalByDate = weekKcalMap,
            targetKcal = profile.dailyCalorieTarget
        )

        HomeUiState(
            selectedDate = bundle.date,
            isToday = bundle.date == DateUtils.todayDate(),
            weekDays = weekDays,
            profile = profile,
            summary = summary,
            equivalentFood = eqFood,
            carbsG = carbsG,
            proteinG = proteinG,
            fatG = fatG,
            carbTargetG = carbTarget,
            proteinTargetG = proteinTarget,
            fatTargetG = fatTarget,
            meals = bundle.meals,
            waterRecords = bundle.water,
            totalWaterMl = bundle.water.sumOf { it.amountMl },
            exerciseRecords = bundle.exercises,
            stepRecord = bundle.steps,
            manualExerciseKcal = manualExerciseKcal
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun selectDate(date: String) {
        val parsed = runCatching { LocalDate.parse(date) }.getOrNull() ?: return
        if (!parsed.isAfter(LocalDate.now())) {
            selectedDateFlow.value = date
        }
    }

    fun shiftDate(days: Long) {
        val current = LocalDate.parse(selectedDateFlow.value)
        val target = current.plusDays(days)
        val today = LocalDate.now()
        if (!target.isAfter(today)) {
            selectedDateFlow.value = target.toString()
        }
    }

    fun jumpToToday() {
        selectedDateFlow.value = DateUtils.todayDate()
    }

    fun cycleEquivalentFood() {
        equivalentIndexFlow.update { (it + 1) % EquivalentFood.entries.size }
    }

    fun syncStepsIfPermitted() {
        viewModelScope.launch {
            if (stepCounterManager.isHardwareSensorAvailable() && stepCounterManager.hasPermission()) {
                stepCounterManager.syncTodayStepsOnce()
            }
        }
    }

    fun isStepSensorAvailable(): Boolean = stepCounterManager.isHardwareSensorAvailable()
    fun hasStepPermission(): Boolean = stepCounterManager.hasPermission()

    fun quickAddWater(amountMl: Int = 250, drinkName: String = "白开水") {
        viewModelScope.launch {
            repository.addWater(selectedDateFlow.value, drinkName, amountMl)
        }
    }

    fun deleteWater(id: Long) {
        viewModelScope.launch { repository.deleteWater(id) }
    }

    fun addExercise(name: String, durationMinutes: Int, burnedKcal: Int) {
        viewModelScope.launch {
            repository.addExercise(selectedDateFlow.value, name, durationMinutes, burnedKcal)
        }
    }

    fun deleteExercise(id: Long) {
        viewModelScope.launch { repository.deleteExercise(id) }
    }

    fun updateManualSteps(steps: Int) {
        viewModelScope.launch {
            repository.setManualSteps(selectedDateFlow.value, steps)
        }
    }

    fun updateMealItem(item: MealItemEntity) {
        viewModelScope.launch { repository.updateMealItem(item) }
    }

    fun deleteMealItem(item: MealItemEntity) {
        viewModelScope.launch { repository.deleteMealItem(item) }
    }

    private data class DayBundle(
        val date: String,
        val meals: List<MealWithItems>,
        val water: List<WaterRecordEntity>,
        val exercises: List<ExerciseRecordEntity>,
        val steps: DailyStepEntity?
    )

    companion object {
        fun factory(
            repository: HealthRepository,
            stepCounterManager: StepCounterManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                HomeViewModel(repository, stepCounterManager) as T
        }
    }
}
