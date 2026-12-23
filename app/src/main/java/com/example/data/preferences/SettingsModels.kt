package com.example.data.preferences

import com.example.data.local.WeekdayMask

enum class AppThemeMode(val displayName: String) {
    DARK("Obsidian Dark"),
    LIGHT("Pearl Light"),
    SYSTEM("Follow System")
}

enum class VolumeButtonAction(val displayName: String) {
    SNOOZE("Snooze alarm"),
    DISMISS("Dismiss alarm"),
    NONE("Do nothing")
}

data class SleepScheduleState(
    val enabled: Boolean = false,
    val bedtimeHour: Int = 22,
    val bedtimeMinute: Int = 30,
    val wakeHour: Int = 6,
    val wakeMinute: Int = 30,
    val repeatDaysMask: Int = WeekdayMask.EVERY_DAY,
    val reminderMinutesBefore: Int = 15,
    val wakeAlarmEnabled: Boolean = true,
    val wakeSoundUri: String = "",
    val wakeSoundTitle: String = "Default Alarm"
) {
    val sleepDurationMinutes: Int
        get() {
            val bedTotal = bedtimeHour * 60 + bedtimeMinute
            val wakeTotal = wakeHour * 60 + wakeMinute
            return if (wakeTotal > bedTotal) {
                wakeTotal - bedTotal
            } else {
                (24 * 60 - bedTotal) + wakeTotal
            }
        }
}

data class TimerPersistenceState(
    val targetDurationMillis: Long = 5 * 60 * 1000L,
    val remainingMillis: Long = 5 * 60 * 1000L,
    val endEpochMillis: Long = 0L,
    val isRunning: Boolean = false,
    val label: String = ""
)

data class StopwatchLap(
    val lapNumber: Int,
    val lapDurationMillis: Long,
    val totalElapsedMillis: Long
)

data class StopwatchPersistenceState(
    val accumulatedMillis: Long = 0L,
    val startEpochMillis: Long = 0L,
    val isRunning: Boolean = false,
    val laps: List<StopwatchLap> = emptyList()
)

data class ChronoXSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val use24HourFormat: Boolean = false,
    val showSecondsOnClock: Boolean = true,
    val defaultSnoozeMinutes: Int = 10,
    val alarmVolumePercent: Int = 85,
    val defaultGradualVolume: Boolean = true,
    val defaultGradualSeconds: Int = 30,
    val defaultVibration: Boolean = true,
    val defaultSoundUri: String = "",
    val defaultSoundTitle: String = "Default Alarm",
    val notificationsEnabled: Boolean = true,
    val autoSilenceMinutes: Int = 15,
    val volumeButtonAction: VolumeButtonAction = VolumeButtonAction.SNOOZE
)
