package com.jlsw.calorietracker.ui.fasting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jlsw.calorietracker.data.local.HealthRepository
import com.jlsw.calorietracker.data.local.entity.FastingSessionEntity
import com.jlsw.calorietracker.data.sensor.FastingNotificationScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FastingPlanOption(
    val name: String,
    val fastingHours: Int,
    val description: String
)

object FastingPresets {
    val ALL = listOf(
        FastingPlanOption("14:10", 14, "入门温和"),
        FastingPlanOption("16:8", 16, "经典推荐"),
        FastingPlanOption("18:6", 18, "进阶控糖"),
        FastingPlanOption("20:4", 20, "高阶轻断食")
    )
}

data class FastingUiState(
    val selectedPlanName: String = "16:8",
    val selectedTargetHours: Int = 16,
    val activeSession: FastingSessionEntity? = null,
    val history: List<FastingSessionEntity> = emptyList()
)

class FastingViewModel(
    private val repository: HealthRepository,
    private val scheduler: FastingNotificationScheduler
) : ViewModel() {

    private val selectedPlanFlow = MutableStateFlow("16:8" to 16)

    val uiState: StateFlow<FastingUiState> = combine(
        selectedPlanFlow,
        repository.observeActiveFasting(),
        repository.observeFastingHistory()
    ) { (planName, hours), active, history ->
        FastingUiState(
            selectedPlanName = active?.planName ?: planName,
            selectedTargetHours = active?.targetHours ?: hours,
            activeSession = active,
            history = history
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FastingUiState()
    )

    fun selectPreset(option: FastingPlanOption) {
        selectedPlanFlow.value = option.name to option.fastingHours
    }

    fun selectCustomHours(hours: Int) {
        val safe = hours.coerceIn(8, 24)
        selectedPlanFlow.value = "自定义 ${safe}h" to safe
    }

    fun startFasting() {
        val state = uiState.value
        if (state.activeSession != null) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            repository.startFasting(state.selectedPlanName, state.selectedTargetHours, now)
            scheduler.scheduleCompletion(
                delayMs = state.selectedTargetHours * 3_600_000L,
                planName = state.selectedPlanName
            )
        }
    }

    fun updateActiveStartTime(newStartEpochMs: Long) {
        val active = uiState.value.activeSession ?: return
        val now = System.currentTimeMillis()
        val cappedStart = newStartEpochMs.coerceAtMost(now)
        viewModelScope.launch {
            repository.updateFastingStartTime(active, cappedStart)
            val remainingMs = (cappedStart + active.targetHours * 3_600_000L) - now
            if (remainingMs > 0L) {
                scheduler.scheduleCompletion(delayMs = remainingMs, planName = active.planName)
            } else {
                scheduler.cancel()
            }
        }
    }

    fun finishFasting() {
        val active = uiState.value.activeSession ?: return
        viewModelScope.launch {
            repository.finishFasting(active)
            scheduler.cancel()
        }
    }

    companion object {
        fun factory(
            repository: HealthRepository,
            scheduler: FastingNotificationScheduler
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                FastingViewModel(repository, scheduler) as T
        }
    }
}
