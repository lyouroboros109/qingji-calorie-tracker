package com.jlsw.calorietracker.ui.body

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jlsw.calorietracker.core.calc.BmiCategory
import com.jlsw.calorietracker.core.calc.BmiResult
import com.jlsw.calorietracker.core.calc.GoalMode
import com.jlsw.calorietracker.core.calc.MetabolicCalculator
import com.jlsw.calorietracker.data.local.DateUtils
import com.jlsw.calorietracker.data.local.HealthRepository
import com.jlsw.calorietracker.data.local.entity.BodyMeasurementEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class BodyMetricSummary(
    val label: String,
    val latestCm: Double?,
    val deltaCm: Double?
)

data class BodyUiState(
    val currentWeightKg: Double = 58.0,
    val targetWeightKg: Double = 53.0,
    val bmiResult: BmiResult = BmiResult(21.3, BmiCategory.NORMAL),
    val latestBodyFatPct: Double? = null,
    val estimatedGoalDateText: String? = null,
    val weightRecords: List<BodyMeasurementEntity> = emptyList(),
    val circumferenceSummaries: List<BodyMetricSummary> = emptyList()
)

class BodyViewModel(
    private val repository: HealthRepository
) : ViewModel() {

    val uiState: StateFlow<BodyUiState> = combine(
        repository.profileFlow,
        repository.observeBodyMeasurements()
    ) { profile, records ->
        val weightEntries = records.filter { it.weightKg != null }
        val latestWeight = weightEntries.firstOrNull()?.weightKg ?: profile.currentWeightKg
        val latestBodyFat = records.firstOrNull { it.bodyFatPct != null }?.bodyFatPct
        val bmi = MetabolicCalculator.calculateBmi(latestWeight, profile.heightCm)

        val dailyDelta = when (profile.goalMode) {
            GoalMode.LOSE -> -profile.lossPace.deficitKcal
            GoalMode.GAIN -> GoalMode.GAIN.deltaKcal
            GoalMode.MAINTAIN -> 0
        }
        val goalDays = MetabolicCalculator.estimateGoalDays(
            currentWeightKg = latestWeight,
            targetWeightKg = profile.targetWeightKg,
            dailyDeltaKcal = dailyDelta
        )
        val estimatedText = when {
            goalDays == null -> null
            goalDays == 0 -> null
            else -> {
                val targetDate = LocalDate.now().plusDays(goalDays.toLong())
                val formatted = targetDate.format(DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA))
                val pacePrefix = if (profile.goalMode == GoalMode.LOSE) "按${profile.lossPace.label}" else "按当前计划"
                "${pacePrefix}预计 $formatted 达标（约 $goalDays 天）"
            }
        }

        val summaries = listOf(
            buildSummary("腰围", records.mapNotNull { it.waistCm }),
            buildSummary("臀围", records.mapNotNull { it.hipCm }),
            buildSummary("胸围", records.mapNotNull { it.chestCm }),
            buildSummary("大腿围", records.mapNotNull { it.thighCm }),
            buildSummary("手臂围", records.mapNotNull { it.armCm })
        )

        BodyUiState(
            currentWeightKg = latestWeight,
            targetWeightKg = profile.targetWeightKg,
            bmiResult = bmi,
            latestBodyFatPct = latestBodyFat,
            estimatedGoalDateText = estimatedText,
            weightRecords = weightEntries,
            circumferenceSummaries = summaries
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BodyUiState()
    )

    private fun buildSummary(label: String, descValues: List<Double>): BodyMetricSummary {
        val latest = descValues.firstOrNull()
        val prev = descValues.getOrNull(1)
        val delta = if (latest != null && prev != null) latest - prev else null
        return BodyMetricSummary(label, latest, delta)
    }

    fun recordWeight(weightKg: Double, bodyFatPct: Double? = null) {
        if (weightKg !in 25.0..250.0) return
        val cleanFat = bodyFatPct?.takeIf { it in 3.0..65.0 }
        viewModelScope.launch {
            repository.recordBodyMeasurement(
                BodyMeasurementEntity(
                    date = DateUtils.todayDate(),
                    recordedAtEpochMs = System.currentTimeMillis(),
                    weightKg = weightKg,
                    bodyFatPct = cleanFat
                )
            )
        }
    }

    fun recordCircumferences(
        waist: Double?,
        hip: Double?,
        chest: Double?,
        thigh: Double?,
        arm: Double?
    ) {
        if (listOf(waist, hip, chest, thigh, arm).all { it == null }) return
        viewModelScope.launch {
            repository.recordBodyMeasurement(
                BodyMeasurementEntity(
                    date = DateUtils.todayDate(),
                    recordedAtEpochMs = System.currentTimeMillis(),
                    waistCm = waist,
                    hipCm = hip,
                    chestCm = chest,
                    thighCm = thigh,
                    armCm = arm
                )
            )
        }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch { repository.deleteBodyMeasurement(id) }
    }

    companion object {
        fun factory(repository: HealthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    BodyViewModel(repository) as T
            }
    }
}
