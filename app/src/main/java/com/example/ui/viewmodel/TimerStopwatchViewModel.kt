package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.preferences.StopwatchLap
import com.example.data.preferences.StopwatchPersistenceState
import com.example.data.preferences.TimerPersistenceState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TimerUiState(
    val targetDurationMillis: Long = 5 * 60 * 1000L,
    val remainingMillis: Long = 5 * 60 * 1000L,
    val isRunning: Boolean = false,
    val label: String = ""
) {
    val isPaused: Boolean
        get() = !isRunning && remainingMillis in 1 until targetDurationMillis

    val progress: Float
        get() = if (targetDurationMillis > 0L) {
            (remainingMillis.toFloat() / targetDurationMillis.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

data class StopwatchUiState(
    val elapsedMillis: Long = 0L,
    val isRunning: Boolean = false,
    val laps: List<StopwatchLap> = emptyList()
)

class TimerStopwatchViewModel(private val container: AppContainer) : ViewModel() {

    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()

    private val _stopwatchState = MutableStateFlow(StopwatchUiState())
    val stopwatchState: StateFlow<StopwatchUiState> = _stopwatchState.asStateFlow()

    private var timerEndEpochMillis: Long = 0L
    private var timerTickerJob: Job? = null

    private var swAccumulatedMillis: Long = 0L
    private var swStartEpochMillis: Long = 0L
    private var swTickerJob: Job? = null

    init {
        viewModelScope.launch {
            val savedTimer = container.settingsRepository.timerFlow.first()
            restoreTimer(savedTimer)

            val savedStopwatch = container.settingsRepository.stopwatchFlow.first()
            restoreStopwatch(savedStopwatch)
        }
        // Also observe timer updates from AlarmReceiver when timer finishes in background
        viewModelScope.launch {
            container.settingsRepository.timerFlow.collect { persisted ->
                if (!persisted.isRunning && persisted.remainingMillis == 0L && _timerState.value.isRunning) {
                    timerTickerJob?.cancel()
                    timerEndEpochMillis = 0L
                    _timerState.update {
                        it.copy(remainingMillis = 0L, isRunning = false)
                    }
                }
            }
        }
    }

    private fun restoreTimer(saved: TimerPersistenceState) {
        if (saved.isRunning && saved.endEpochMillis > 0L) {
            val remaining = (saved.endEpochMillis - System.currentTimeMillis()).coerceAtLeast(0L)
            if (remaining > 0L) {
                timerEndEpochMillis = saved.endEpochMillis
                _timerState.value = TimerUiState(
                    targetDurationMillis = saved.targetDurationMillis,
                    remainingMillis = remaining,
                    isRunning = true,
                    label = saved.label
                )
                startTimerTicker()
            } else {
                _timerState.value = TimerUiState(
                    targetDurationMillis = saved.targetDurationMillis,
                    remainingMillis = saved.targetDurationMillis,
                    isRunning = false,
                    label = saved.label
                )
                persistTimer()
            }
        } else {
            val remaining = if (saved.remainingMillis > 0L) saved.remainingMillis else saved.targetDurationMillis
            _timerState.value = TimerUiState(
                targetDurationMillis = saved.targetDurationMillis,
                remainingMillis = remaining,
                isRunning = false,
                label = saved.label
            )
        }
    }

    private fun restoreStopwatch(saved: StopwatchPersistenceState) {
        swAccumulatedMillis = saved.accumulatedMillis
        swStartEpochMillis = saved.startEpochMillis
        if (saved.isRunning && saved.startEpochMillis > 0L) {
            val elapsed = swAccumulatedMillis + (System.currentTimeMillis() - swStartEpochMillis).coerceAtLeast(0L)
            _stopwatchState.value = StopwatchUiState(
                elapsedMillis = elapsed,
                isRunning = true,
                laps = saved.laps
            )
            startStopwatchTicker()
        } else {
            _stopwatchState.value = StopwatchUiState(
                elapsedMillis = swAccumulatedMillis,
                isRunning = false,
                laps = saved.laps
            )
        }
    }

    // --- Timer Controls ---

    fun setTimerDuration(durationMillis: Long) {
        if (durationMillis <= 0L) return
        timerTickerJob?.cancel()
        container.alarmScheduler.cancelTimerCompletion()
        timerEndEpochMillis = 0L
        _timerState.update {
            it.copy(
                targetDurationMillis = durationMillis,
                remainingMillis = durationMillis,
                isRunning = false
            )
        }
        persistTimer()
    }

    fun setTimerLabel(label: String) {
        _timerState.update { it.copy(label = label) }
        if (_timerState.value.isRunning && timerEndEpochMillis > System.currentTimeMillis()) {
            container.alarmScheduler.scheduleTimerCompletion(timerEndEpochMillis, label)
        }
        persistTimer()
    }

    fun startOrResumeTimer() {
        val current = _timerState.value
        val remaining = if (current.remainingMillis <= 0L) current.targetDurationMillis else current.remainingMillis
        if (remaining <= 0L) return

        val now = System.currentTimeMillis()
        timerEndEpochMillis = now + remaining
        _timerState.update {
            it.copy(remainingMillis = remaining, isRunning = true)
        }
        container.alarmScheduler.scheduleTimerCompletion(timerEndEpochMillis, current.label)
        persistTimer()
        startTimerTicker()
    }

    fun pauseTimer() {
        timerTickerJob?.cancel()
        container.alarmScheduler.cancelTimerCompletion()
        val remaining = if (timerEndEpochMillis > 0L) {
            (timerEndEpochMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        } else {
            _timerState.value.remainingMillis
        }
        timerEndEpochMillis = 0L
        _timerState.update {
            it.copy(remainingMillis = remaining, isRunning = false)
        }
        persistTimer()
    }

    fun resetTimer() {
        timerTickerJob?.cancel()
        container.alarmScheduler.cancelTimerCompletion()
        timerEndEpochMillis = 0L
        _timerState.update {
            it.copy(remainingMillis = it.targetDurationMillis, isRunning = false)
        }
        persistTimer()
    }

    fun addOneMinuteToTimer() {
        val current = _timerState.value
        val added = 60_000L
        if (current.isRunning && timerEndEpochMillis > 0L) {
            timerEndEpochMillis += added
            val newRemaining = (timerEndEpochMillis - System.currentTimeMillis()).coerceAtLeast(0L)
            _timerState.update {
                it.copy(
                    targetDurationMillis = maxOf(it.targetDurationMillis, newRemaining),
                    remainingMillis = newRemaining
                )
            }
            container.alarmScheduler.scheduleTimerCompletion(timerEndEpochMillis, current.label)
        } else {
            val newTarget = current.targetDurationMillis + added
            val newRemaining = current.remainingMillis + added
            _timerState.update {
                it.copy(targetDurationMillis = newTarget, remainingMillis = newRemaining)
            }
        }
        persistTimer()
    }

    private fun startTimerTicker() {
        timerTickerJob?.cancel()
        timerTickerJob = viewModelScope.launch {
            while (isActive) {
                val remaining = (timerEndEpochMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                _timerState.update { it.copy(remainingMillis = remaining) }
                if (remaining == 0L) {
                    timerEndEpochMillis = 0L
                    _timerState.update { it.copy(isRunning = false, remainingMillis = 0L) }
                    persistTimer()
                    break
                }
                delay(50L)
            }
        }
    }

    private fun persistTimer() {
        val state = _timerState.value
        viewModelScope.launch {
            container.settingsRepository.saveTimerState(
                TimerPersistenceState(
                    targetDurationMillis = state.targetDurationMillis,
                    remainingMillis = state.remainingMillis,
                    endEpochMillis = if (state.isRunning) timerEndEpochMillis else 0L,
                    isRunning = state.isRunning,
                    label = state.label
                )
            )
        }
    }

    // --- Stopwatch Controls ---

    fun startOrResumeStopwatch() {
        if (_stopwatchState.value.isRunning) return
        swStartEpochMillis = System.currentTimeMillis()
        _stopwatchState.update { it.copy(isRunning = true) }
        persistStopwatch()
        startStopwatchTicker()
    }

    fun pauseStopwatch() {
        if (!_stopwatchState.value.isRunning) return
        swTickerJob?.cancel()
        val now = System.currentTimeMillis()
        swAccumulatedMillis += (now - swStartEpochMillis).coerceAtLeast(0L)
        swStartEpochMillis = 0L
        _stopwatchState.update {
            it.copy(elapsedMillis = swAccumulatedMillis, isRunning = false)
        }
        persistStopwatch()
    }

    fun resetStopwatch() {
        swTickerJob?.cancel()
        swAccumulatedMillis = 0L
        swStartEpochMillis = 0L
        _stopwatchState.value = StopwatchUiState()
        persistStopwatch()
    }

    fun recordLap() {
        val current = _stopwatchState.value
        val totalElapsed = if (current.isRunning && swStartEpochMillis > 0L) {
            swAccumulatedMillis + (System.currentTimeMillis() - swStartEpochMillis).coerceAtLeast(0L)
        } else {
            current.elapsedMillis
        }
        if (totalElapsed <= 0L) return

        val previousTotal = current.laps.firstOrNull()?.totalElapsedMillis ?: 0L
        val lapDuration = (totalElapsed - previousTotal).coerceAtLeast(0L)
        val newLap = StopwatchLap(
            lapNumber = current.laps.size + 1,
            lapDurationMillis = lapDuration,
            totalElapsedMillis = totalElapsed
        )
        _stopwatchState.update {
            it.copy(laps = listOf(newLap) + it.laps)
        }
        persistStopwatch()
    }

    private fun startStopwatchTicker() {
        swTickerJob?.cancel()
        swTickerJob = viewModelScope.launch {
            while (isActive) {
                val elapsed = swAccumulatedMillis + (System.currentTimeMillis() - swStartEpochMillis).coerceAtLeast(0L)
                _stopwatchState.update { it.copy(elapsedMillis = elapsed) }
                delay(30L)
            }
        }
    }

    private fun persistStopwatch() {
        val state = _stopwatchState.value
        viewModelScope.launch {
            container.settingsRepository.saveStopwatchState(
                StopwatchPersistenceState(
                    accumulatedMillis = swAccumulatedMillis,
                    startEpochMillis = swStartEpochMillis,
                    isRunning = state.isRunning,
                    laps = state.laps
                )
            )
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TimerStopwatchViewModel(container) as T
                }
            }
    }
}
