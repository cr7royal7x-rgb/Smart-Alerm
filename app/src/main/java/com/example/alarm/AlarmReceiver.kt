package com.example.alarm

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.ChronoXApp
import com.example.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as ChronoXApp
        val container = app.container
        val action = intent.action ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_ALARM_TRIGGER -> {
                        val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
                        val alarm = if (alarmId > 0) container.alarmRepository.getAlarmById(alarmId) else null
                        val settings = container.settingsRepository.getSettingsSync()

                        if (alarm != null && alarm.isEnabled) {
                            val resolvedSoundUri = alarm.soundUri.ifBlank { settings.defaultSoundUri }
                            val resolvedSnooze = if (alarm.snoozeMinutes > 0) {
                                alarm.snoozeMinutes
                            } else {
                                settings.defaultSnoozeMinutes
                            }

                            val serviceIntent = Intent(context, AlarmService::class.java).apply {
                                this.action = AlarmService.ACTION_START_ALARM
                                putExtra(AlarmService.EXTRA_ALARM_ID, alarm.id)
                                putExtra(AlarmService.EXTRA_LABEL, alarm.label)
                                putExtra(AlarmService.EXTRA_SOUND_URI, resolvedSoundUri)
                                putExtra(AlarmService.EXTRA_VIBRATE, alarm.vibrate)
                                putExtra(AlarmService.EXTRA_GRADUAL, alarm.gradualVolume)
                                putExtra(AlarmService.EXTRA_GRADUAL_SECONDS, alarm.gradualDurationSeconds)
                                putExtra(AlarmService.EXTRA_SNOOZE_MINUTES, resolvedSnooze)
                                putExtra(AlarmService.EXTRA_VOLUME_PERCENT, settings.alarmVolumePercent)
                                putExtra(AlarmService.EXTRA_AUTO_SILENCE_MIN, settings.autoSilenceMinutes)
                            }
                            ContextCompat.startForegroundService(context, serviceIntent)

                            // Clear snooze or update repeat/one-shot state
                            if (alarm.repeatDaysMask == 0) {
                                container.alarmRepository.setAlarmEnabled(alarm.id, false)
                                container.alarmScheduler.cancelAlarm(alarm.id)
                            } else {
                                container.alarmRepository.updateSnoozeUntil(alarm.id, null)
                                val nextAlarm = alarm.copy(snoozeUntilMillis = null)
                                container.alarmScheduler.scheduleAlarm(
                                    nextAlarm,
                                    nowMillis = System.currentTimeMillis() + 60_000L
                                )
                            }
                        }
                    }

                    ACTION_TIMER_TRIGGER -> {
                        val label = intent.getStringExtra(EXTRA_LABEL).orEmpty()
                        val settings = container.settingsRepository.getSettingsSync()
                        val currentTimer = container.settingsRepository.getTimerSync()
                        container.settingsRepository.saveTimerState(
                            currentTimer.copy(
                                remainingMillis = 0L,
                                endEpochMillis = 0L,
                                isRunning = false
                            )
                        )

                        val serviceIntent = Intent(context, AlarmService::class.java).apply {
                            this.action = AlarmService.ACTION_START_TIMER
                            putExtra(AlarmService.EXTRA_ALARM_ID, -1)
                            putExtra(AlarmService.EXTRA_LABEL, label)
                            putExtra(AlarmService.EXTRA_SOUND_URI, settings.defaultSoundUri)
                            putExtra(AlarmService.EXTRA_VIBRATE, settings.defaultVibration)
                            putExtra(AlarmService.EXTRA_GRADUAL, false)
                            putExtra(AlarmService.EXTRA_VOLUME_PERCENT, settings.alarmVolumePercent)
                            putExtra(AlarmService.EXTRA_AUTO_SILENCE_MIN, 5)
                        }
                        ContextCompat.startForegroundService(context, serviceIntent)
                    }

                    ACTION_SLEEP_WAKE_TRIGGER -> {
                        val sleep = container.settingsRepository.getSleepScheduleSync()
                        val settings = container.settingsRepository.getSettingsSync()
                        if (sleep.enabled && sleep.wakeAlarmEnabled) {
                            val serviceIntent = Intent(context, AlarmService::class.java).apply {
                                this.action = AlarmService.ACTION_START_SLEEP_WAKE
                                putExtra(AlarmService.EXTRA_ALARM_ID, -2)
                                putExtra(AlarmService.EXTRA_LABEL, "Sleep Wake-Up")
                                putExtra(
                                    AlarmService.EXTRA_SOUND_URI,
                                    sleep.wakeSoundUri.ifBlank { settings.defaultSoundUri }
                                )
                                putExtra(AlarmService.EXTRA_VIBRATE, settings.defaultVibration)
                                putExtra(AlarmService.EXTRA_GRADUAL, true)
                                putExtra(AlarmService.EXTRA_GRADUAL_SECONDS, settings.defaultGradualSeconds)
                                putExtra(AlarmService.EXTRA_SNOOZE_MINUTES, settings.defaultSnoozeMinutes)
                                putExtra(AlarmService.EXTRA_VOLUME_PERCENT, settings.alarmVolumePercent)
                                putExtra(AlarmService.EXTRA_AUTO_SILENCE_MIN, settings.autoSilenceMinutes)
                            }
                            ContextCompat.startForegroundService(context, serviceIntent)
                            container.alarmScheduler.scheduleSleepSchedule(
                                sleep,
                                nowMillis = System.currentTimeMillis() + 60_000L
                            )
                        }
                    }

                    ACTION_BEDTIME_REMINDER -> {
                        val settings = container.settingsRepository.getSettingsSync()
                        val sleep = container.settingsRepository.getSleepScheduleSync()
                        if (settings.notificationsEnabled && sleep.enabled) {
                            postBedtimeNotification(context, sleep.bedtimeHour, sleep.bedtimeMinute, settings.use24HourFormat)
                        }
                        container.alarmScheduler.scheduleSleepSchedule(
                            sleep,
                            nowMillis = System.currentTimeMillis() + 60_000L
                        )
                    }

                    ACTION_SNOOZE -> {
                        val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
                        val settings = container.settingsRepository.getSettingsSync()
                        val snoozeMin = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, settings.defaultSnoozeMinutes)
                        AlarmService.stop(context)

                        if (alarmId > 0) {
                            val alarm = container.alarmRepository.getAlarmById(alarmId)
                            if (alarm != null) {
                                val snoozeUntil = System.currentTimeMillis() + snoozeMin * 60_000L
                                val updated = alarm.copy(isEnabled = true, snoozeUntilMillis = snoozeUntil)
                                container.alarmRepository.saveAlarm(updated)
                                container.alarmScheduler.scheduleAlarm(updated)
                            }
                        } else if (alarmId == -2) {
                            container.alarmScheduler.scheduleSleepSnooze(snoozeMin)
                        }
                    }

                    ACTION_DISMISS -> {
                        AlarmService.stop(context)
                    }
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    private fun postBedtimeNotification(
        context: Context,
        bedHour: Int,
        bedMin: Int,
        use24Hour: Boolean
    ) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val formattedTime = AlarmTimeCalculator.formatTime(bedHour, bedMin, use24Hour)
        val openPi = PendingIntent.getActivity(
            context,
            501,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_BEDTIME)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Time to wind down")
            .setContentText("Your scheduled bedtime is at $formattedTime.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()

        try {
            manager.notify(501, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted
        }
    }

    companion object {
        const val ACTION_ALARM_TRIGGER = "com.example.alarm.ACTION_ALARM_TRIGGER"
        const val ACTION_TIMER_TRIGGER = "com.example.alarm.ACTION_TIMER_TRIGGER"
        const val ACTION_SLEEP_WAKE_TRIGGER = "com.example.alarm.ACTION_SLEEP_WAKE_TRIGGER"
        const val ACTION_BEDTIME_REMINDER = "com.example.alarm.ACTION_BEDTIME_REMINDER"
        const val ACTION_SNOOZE = "com.example.alarm.ACTION_SNOOZE"
        const val ACTION_DISMISS = "com.example.alarm.ACTION_DISMISS"

        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    }
}
