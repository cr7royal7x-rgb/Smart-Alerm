package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.alarm.AlarmTimeCalculator
import com.example.alarm.NextAlarmInfo
import com.example.data.local.WorldClockEntity
import com.example.data.preferences.ChronoXSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ClockUiState(
    val nowMillis: Long = System.currentTimeMillis(),
    val settings: ChronoXSettings = ChronoXSettings(),
    val nextAlarm: NextAlarmInfo? = null,
    val worldClocks: List<WorldClockEntity> = emptyList()
)

class ClockViewModel(private val container: AppContainer) : ViewModel() {

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            val millisInSec = System.currentTimeMillis() % 1000L
            delay((1000L - millisInSec).coerceAtLeast(100L))
        }
    }

    val uiState: StateFlow<ClockUiState> = combine(
        tickerFlow,
        container.settingsRepository.settingsFlow,
        container.alarmRepository.alarms,
        container.settingsRepository.sleepScheduleFlow,
        container.worldClockRepository.worldClocks
    ) { now, settings, alarms, sleep, worldClocks ->
        ClockUiState(
            nowMillis = now,
            settings = settings,
            nextAlarm = AlarmTimeCalculator.findSoonestAlarm(alarms, sleep, now),
            worldClocks = worldClocks
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ClockUiState()
    )

    fun addWorldClock(cityName: String, countryName: String, zoneId: String) {
        viewModelScope.launch {
            container.worldClockRepository.addWorldClock(cityName, countryName, zoneId)
        }
    }

    fun removeWorldClock(id: Int) {
        viewModelScope.launch {
            container.worldClockRepository.removeWorldClock(id)
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ClockViewModel(container) as T
                }
            }
    }
}
