package com.example.data.preferences

import android.content.Context
import android.text.format.DateFormat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.WeekdayMask
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.chronoXDataStore: DataStore<Preferences> by preferencesDataStore(name = "chronox_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val DEFAULT_SNOOZE_MIN = intPreferencesKey("default_snooze_min")
        val ALARM_VOLUME_PCT = intPreferencesKey("alarm_volume_pct")
        val DEFAULT_GRADUAL_VOL = booleanPreferencesKey("default_gradual_vol")
        val DEFAULT_GRADUAL_SEC = intPreferencesKey("default_gradual_sec")
        val DEFAULT_VIBRATION = booleanPreferencesKey("default_vibration")
        val DEFAULT_SOUND_URI = stringPreferencesKey("default_sound_uri")
        val DEFAULT_SOUND_TITLE = stringPreferencesKey("default_sound_title")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val AUTO_SILENCE_MIN = intPreferencesKey("auto_silence_min")
        val VOLUME_BTN_ACTION = stringPreferencesKey("volume_btn_action")

        // Sleep Schedule
        val SLEEP_ENABLED = booleanPreferencesKey("sleep_enabled")
        val BEDTIME_HOUR = intPreferencesKey("bedtime_hour")
        val BEDTIME_MIN = intPreferencesKey("bedtime_min")
        val WAKE_HOUR = intPreferencesKey("wake_hour")
        val WAKE_MIN = intPreferencesKey("wake_min")
        val SLEEP_REPEAT_MASK = intPreferencesKey("sleep_repeat_mask")
        val BEDTIME_REMINDER_MIN = intPreferencesKey("bedtime_reminder_min")
        val WAKE_ALARM_ENABLED = booleanPreferencesKey("wake_alarm_enabled")
        val WAKE_SOUND_URI = stringPreferencesKey("wake_sound_uri")
        val WAKE_SOUND_TITLE = stringPreferencesKey("wake_sound_title")

        // Timer
        val TIMER_TARGET_MS = longPreferencesKey("timer_target_ms")
        val TIMER_REMAINING_MS = longPreferencesKey("timer_remaining_ms")
        val TIMER_END_EPOCH_MS = longPreferencesKey("timer_end_epoch_ms")
        val TIMER_IS_RUNNING = booleanPreferencesKey("timer_is_running")
        val TIMER_LABEL = stringPreferencesKey("timer_label")

        // Stopwatch
        val SW_ACCUMULATED_MS = longPreferencesKey("sw_accumulated_ms")
        val SW_START_EPOCH_MS = longPreferencesKey("sw_start_epoch_ms")
        val SW_IS_RUNNING = booleanPreferencesKey("sw_is_running")
        val SW_LAPS_ENCODED = stringPreferencesKey("sw_laps_encoded")
    }

    private val default24Hour by lazy { DateFormat.is24HourFormat(context) }

    private val prefsFlow: Flow<Preferences> = context.chronoXDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }

    val settingsFlow: Flow<ChronoXSettings> = prefsFlow.map { prefs -> mapSettings(prefs) }

    val sleepScheduleFlow: Flow<SleepScheduleState> = prefsFlow.map { prefs -> mapSleep(prefs) }

    val timerFlow: Flow<TimerPersistenceState> = prefsFlow.map { prefs -> mapTimer(prefs) }

    val stopwatchFlow: Flow<StopwatchPersistenceState> = prefsFlow.map { prefs -> mapStopwatch(prefs) }

    suspend fun getSettingsSync(): ChronoXSettings = mapSettings(prefsFlow.first())

    suspend fun getSleepScheduleSync(): SleepScheduleState = mapSleep(prefsFlow.first())

    suspend fun getTimerSync(): TimerPersistenceState = mapTimer(prefsFlow.first())

    suspend fun updateThemeMode(mode: AppThemeMode) {
        context.chronoXDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateUse24HourFormat(enabled: Boolean) {
        context.chronoXDataStore.edit { it[Keys.USE_24_HOUR] = enabled }
    }

    suspend fun updateShowSeconds(enabled: Boolean) {
        context.chronoXDataStore.edit { it[Keys.SHOW_SECONDS] = enabled }
    }

    suspend fun updateDefaultSnoozeMinutes(minutes: Int) {
        context.chronoXDataStore.edit { it[Keys.DEFAULT_SNOOZE_MIN] = minutes.coerceIn(1, 60) }
    }

    suspend fun updateAlarmVolumePercent(percent: Int) {
        context.chronoXDataStore.edit { it[Keys.ALARM_VOLUME_PCT] = percent.coerceIn(10, 100) }
    }

    suspend fun updateDefaultGradualVolume(enabled: Boolean) {
        context.chronoXDataStore.edit { it[Keys.DEFAULT_GRADUAL_VOL] = enabled }
    }

    suspend fun updateDefaultGradualSeconds(seconds: Int) {
        context.chronoXDataStore.edit { it[Keys.DEFAULT_GRADUAL_SEC] = seconds.coerceIn(5, 120) }
    }

    suspend fun updateDefaultVibration(enabled: Boolean) {
        context.chronoXDataStore.edit { it[Keys.DEFAULT_VIBRATION] = enabled }
    }

    suspend fun updateDefaultSound(uri: String, title: String) {
        context.chronoXDataStore.edit {
            it[Keys.DEFAULT_SOUND_URI] = uri
            it[Keys.DEFAULT_SOUND_TITLE] = title
        }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean) {
        context.chronoXDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun updateAutoSilenceMinutes(minutes: Int) {
        context.chronoXDataStore.edit { it[Keys.AUTO_SILENCE_MIN] = minutes.coerceIn(1, 60) }
    }

    suspend fun updateVolumeButtonAction(action: VolumeButtonAction) {
        context.chronoXDataStore.edit { it[Keys.VOLUME_BTN_ACTION] = action.name }
    }

    suspend fun saveSleepSchedule(state: SleepScheduleState) {
        context.chronoXDataStore.edit {
            it[Keys.SLEEP_ENABLED] = state.enabled
            it[Keys.BEDTIME_HOUR] = state.bedtimeHour
            it[Keys.BEDTIME_MIN] = state.bedtimeMinute
            it[Keys.WAKE_HOUR] = state.wakeHour
            it[Keys.WAKE_MIN] = state.wakeMinute
            it[Keys.SLEEP_REPEAT_MASK] = state.repeatDaysMask
            it[Keys.BEDTIME_REMINDER_MIN] = state.reminderMinutesBefore
            it[Keys.WAKE_ALARM_ENABLED] = state.wakeAlarmEnabled
            it[Keys.WAKE_SOUND_URI] = state.wakeSoundUri
            it[Keys.WAKE_SOUND_TITLE] = state.wakeSoundTitle
        }
    }

    suspend fun saveTimerState(state: TimerPersistenceState) {
        context.chronoXDataStore.edit {
            it[Keys.TIMER_TARGET_MS] = state.targetDurationMillis
            it[Keys.TIMER_REMAINING_MS] = state.remainingMillis
            it[Keys.TIMER_END_EPOCH_MS] = state.endEpochMillis
            it[Keys.TIMER_IS_RUNNING] = state.isRunning
            it[Keys.TIMER_LABEL] = state.label
        }
    }

    suspend fun saveStopwatchState(state: StopwatchPersistenceState) {
        context.chronoXDataStore.edit {
            it[Keys.SW_ACCUMULATED_MS] = state.accumulatedMillis
            it[Keys.SW_START_EPOCH_MS] = state.startEpochMillis
            it[Keys.SW_IS_RUNNING] = state.isRunning
            it[Keys.SW_LAPS_ENCODED] = encodeLaps(state.laps)
        }
    }

    private fun mapSettings(prefs: Preferences): ChronoXSettings {
        val themeStr = prefs[Keys.THEME_MODE]
        val themeMode = AppThemeMode.entries.firstOrNull { it.name == themeStr } ?: AppThemeMode.DARK
        val volActionStr = prefs[Keys.VOLUME_BTN_ACTION]
        val volAction = VolumeButtonAction.entries.firstOrNull { it.name == volActionStr }
            ?: VolumeButtonAction.SNOOZE

        return ChronoXSettings(
            themeMode = themeMode,
            use24HourFormat = prefs[Keys.USE_24_HOUR] ?: default24Hour,
            showSecondsOnClock = prefs[Keys.SHOW_SECONDS] ?: true,
            defaultSnoozeMinutes = prefs[Keys.DEFAULT_SNOOZE_MIN] ?: 10,
            alarmVolumePercent = prefs[Keys.ALARM_VOLUME_PCT] ?: 85,
            defaultGradualVolume = prefs[Keys.DEFAULT_GRADUAL_VOL] ?: true,
            defaultGradualSeconds = prefs[Keys.DEFAULT_GRADUAL_SEC] ?: 30,
            defaultVibration = prefs[Keys.DEFAULT_VIBRATION] ?: true,
            defaultSoundUri = prefs[Keys.DEFAULT_SOUND_URI] ?: "",
            defaultSoundTitle = prefs[Keys.DEFAULT_SOUND_TITLE] ?: "Default Alarm",
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            autoSilenceMinutes = prefs[Keys.AUTO_SILENCE_MIN] ?: 15,
            volumeButtonAction = volAction
        )
    }

    private fun mapSleep(prefs: Preferences): SleepScheduleState {
        return SleepScheduleState(
            enabled = prefs[Keys.SLEEP_ENABLED] ?: false,
            bedtimeHour = prefs[Keys.BEDTIME_HOUR] ?: 22,
            bedtimeMinute = prefs[Keys.BEDTIME_MIN] ?: 30,
            wakeHour = prefs[Keys.WAKE_HOUR] ?: 6,
            wakeMinute = prefs[Keys.WAKE_MIN] ?: 30,
            repeatDaysMask = prefs[Keys.SLEEP_REPEAT_MASK] ?: WeekdayMask.EVERY_DAY,
            reminderMinutesBefore = prefs[Keys.BEDTIME_REMINDER_MIN] ?: 15,
            wakeAlarmEnabled = prefs[Keys.WAKE_ALARM_ENABLED] ?: true,
            wakeSoundUri = prefs[Keys.WAKE_SOUND_URI] ?: "",
            wakeSoundTitle = prefs[Keys.WAKE_SOUND_TITLE] ?: "Default Alarm"
        )
    }

    private fun mapTimer(prefs: Preferences): TimerPersistenceState {
        return TimerPersistenceState(
            targetDurationMillis = prefs[Keys.TIMER_TARGET_MS] ?: 5 * 60 * 1000L,
            remainingMillis = prefs[Keys.TIMER_REMAINING_MS] ?: 5 * 60 * 1000L,
            endEpochMillis = prefs[Keys.TIMER_END_EPOCH_MS] ?: 0L,
            isRunning = prefs[Keys.TIMER_IS_RUNNING] ?: false,
            label = prefs[Keys.TIMER_LABEL] ?: ""
        )
    }

    private fun mapStopwatch(prefs: Preferences): StopwatchPersistenceState {
        val rawLaps = prefs[Keys.SW_LAPS_ENCODED].orEmpty()
        return StopwatchPersistenceState(
            accumulatedMillis = prefs[Keys.SW_ACCUMULATED_MS] ?: 0L,
            startEpochMillis = prefs[Keys.SW_START_EPOCH_MS] ?: 0L,
            isRunning = prefs[Keys.SW_IS_RUNNING] ?: false,
            laps = decodeLaps(rawLaps)
        )
    }

    private fun encodeLaps(laps: List<StopwatchLap>): String {
        return laps.joinToString(";") { "${it.lapNumber},${it.lapDurationMillis},${it.totalElapsedMillis}" }
    }

    private fun decodeLaps(raw: String): List<StopwatchLap> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split(",")
            if (parts.size != 3) return@mapNotNull null
            val num = parts[0].toIntOrNull() ?: return@mapNotNull null
            val dur = parts[1].toLongOrNull() ?: return@mapNotNull null
            val total = parts[2].toLongOrNull() ?: return@mapNotNull null
            StopwatchLap(num, dur, total)
        }
    }
}
