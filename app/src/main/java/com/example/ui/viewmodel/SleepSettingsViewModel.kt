package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.ChronoXSettings
import com.example.data.preferences.SleepScheduleState
import com.example.data.preferences.VolumeButtonAction
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SleepSettingsViewModel(private val container: AppContainer) : ViewModel() {

    val settings: StateFlow<ChronoXSettings> = container.settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ChronoXSettings()
        )

    val sleepSchedule: StateFlow<SleepScheduleState> = container.settingsRepository.sleepScheduleFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SleepScheduleState()
        )

    fun updateSleepSchedule(transform: (SleepScheduleState) -> SleepScheduleState) {
        viewModelScope.launch {
            val updated = transform(sleepSchedule.value)
            container.settingsRepository.saveSleepSchedule(updated)
            container.alarmScheduler.scheduleSleepSchedule(updated)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { container.settingsRepository.updateThemeMode(mode) }
    }

    fun setUse24HourFormat(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.updateUse24HourFormat(enabled) }
    }

    fun setShowSeconds(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.updateShowSeconds(enabled) }
    }

    fun setDefaultSnoozeMinutes(minutes: Int) {
        viewModelScope.launch { container.settingsRepository.updateDefaultSnoozeMinutes(minutes) }
    }

    fun setAlarmVolumePercent(percent: Int) {
        viewModelScope.launch { container.settingsRepository.updateAlarmVolumePercent(percent) }
    }

    fun setDefaultGradualVolume(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.updateDefaultGradualVolume(enabled) }
    }

    fun setDefaultGradualSeconds(seconds: Int) {
        viewModelScope.launch { container.settingsRepository.updateDefaultGradualSeconds(seconds) }
    }

    fun setDefaultVibration(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.updateDefaultVibration(enabled) }
    }

    fun setDefaultSound(uri: String, title: String) {
        viewModelScope.launch { container.settingsRepository.updateDefaultSound(uri, title) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.updateNotificationsEnabled(enabled) }
    }

    fun setAutoSilenceMinutes(minutes: Int) {
        viewModelScope.launch { container.settingsRepository.updateAutoSilenceMinutes(minutes) }
    }

    fun setVolumeButtonAction(action: VolumeButtonAction) {
        viewModelScope.launch { container.settingsRepository.updateVolumeButtonAction(action) }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SleepSettingsViewModel(container) as T
                }
            }
    }
}
