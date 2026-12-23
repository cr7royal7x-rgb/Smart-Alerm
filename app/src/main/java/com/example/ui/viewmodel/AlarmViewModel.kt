package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.alarm.AlarmTimeCalculator
import com.example.alarm.NextAlarmInfo
import com.example.data.local.AlarmEntity
import com.example.data.preferences.ChronoXSettings
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AlarmUiState(
    val alarms: List<AlarmEntity> = emptyList(),
    val settings: ChronoXSettings = ChronoXSettings(),
    val nextAlarm: NextAlarmInfo? = null,
    val exactAlarmAllowed: Boolean = true
)

class AlarmViewModel(private val container: AppContainer) : ViewModel() {

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val tickerFlow = kotlinx.coroutines.flow.flow {
        while (true) {
            emit(System.currentTimeMillis())
            kotlinx.coroutines.delay(15_000L)
        }
    }

    val uiState: StateFlow<AlarmUiState> = combine(
        tickerFlow,
        container.alarmRepository.alarms,
        container.settingsRepository.settingsFlow,
        container.settingsRepository.sleepScheduleFlow
    ) { now, alarms, settings, sleep ->
        AlarmUiState(
            alarms = alarms,
            settings = settings,
            nextAlarm = AlarmTimeCalculator.findSoonestAlarm(alarms, sleep, now),
            exactAlarmAllowed = container.alarmScheduler.canScheduleExactAlarms()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AlarmUiState(
            exactAlarmAllowed = container.alarmScheduler.canScheduleExactAlarms()
        )
    )

    fun saveAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            val normalized = alarm.copy(snoozeUntilMillis = null)
            val id = container.alarmRepository.saveAlarm(normalized)
            val saved = normalized.copy(id = id)
            if (saved.isEnabled) {
                val triggerAt = container.alarmScheduler.scheduleAlarm(saved)
                if (triggerAt != null) {
                    val countdown = AlarmTimeCalculator.formatCountdown(triggerAt)
                    _events.emit("Alarm set for $countdown from now")
                }
            } else {
                container.alarmScheduler.cancelAlarm(id)
                _events.emit("Alarm saved (disabled)")
            }
        }
    }

    fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            container.alarmRepository.setAlarmEnabled(alarm.id, enabled)
            val updated = alarm.copy(isEnabled = enabled, snoozeUntilMillis = null)
            if (enabled) {
                val triggerAt = container.alarmScheduler.scheduleAlarm(updated)
                if (triggerAt != null) {
                    val countdown = AlarmTimeCalculator.formatCountdown(triggerAt)
                    _events.emit("Alarm set for $countdown from now")
                }
            } else {
                container.alarmScheduler.cancelAlarm(alarm.id)
                _events.emit("Alarm turned off")
            }
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            container.alarmScheduler.cancelAlarm(alarm.id)
            container.alarmRepository.deleteAlarm(alarm.id)
            _events.emit("Alarm deleted")
        }
    }

    fun clearSnooze(alarm: AlarmEntity) {
        viewModelScope.launch {
            container.alarmRepository.updateSnoozeUntil(alarm.id, null)
            val refreshed = alarm.copy(snoozeUntilMillis = null)
            if (refreshed.isEnabled) {
                container.alarmScheduler.scheduleAlarm(refreshed)
            }
            _events.emit("Snooze cancelled")
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AlarmViewModel(container) as T
                }
            }
    }
}
