package com.jlsw.calorietracker.ui.body

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jlsw.calorietracker.data.local.DateUtils
import com.jlsw.calorietracker.data.local.HealthRepository
import com.jlsw.calorietracker.data.local.entity.BodyMeasurementEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BodyMetricSummary(
    val label: String,
    val latestCm: Double?,
    val deltaCm: Double?
)

data class BodyUiState(
    val currentWeightKg: Double = 58.0,
    val targetWeightKg: Double = 53.0,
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

    fun recordWeight(weightKg: Double) {
        if (weightKg !in 25.0..250.0) return
        viewModelScope.launch {
            repository.recordBodyMeasurement(
                BodyMeasurementEntity(
                    date = DateUtils.todayDate(),
                    recordedAtEpochMs = System.currentTimeMillis(),
                    weightKg = weightKg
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
