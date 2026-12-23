package com.example.alarm

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveRingState(
    val alarmId: Int,
    val label: String,
    val isTimer: Boolean = false,
    val isSleepWake: Boolean = false,
    val snoozeMinutes: Int = 10,
    val gradualVolume: Boolean = true,
    val startedAtMillis: Long = System.currentTimeMillis()
)

object AlarmStateHolder {
    private val _activeRing = MutableStateFlow<ActiveRingState?>(null)
    val activeRing: StateFlow<ActiveRingState?> = _activeRing.asStateFlow()

    fun setRinging(state: ActiveRingState?) {
        _activeRing.value = state
    }
}
