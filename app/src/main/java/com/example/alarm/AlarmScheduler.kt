package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.MainActivity
import com.example.data.local.AlarmEntity
import com.example.data.local.AlarmRepository
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SleepScheduleState

class AlarmScheduler(
    private val context: Context,
    private val alarmRepository: AlarmRepository,
    private val settingsRepository: SettingsRepository
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleAlarm(alarm: AlarmEntity, nowMillis: Long = System.currentTimeMillis()): Long? {
        if (!alarm.isEnabled) {
            cancelAlarm(alarm.id)
            return null
        }
        val triggerAt = AlarmTimeCalculator.calculateNextTriggerMillis(alarm, nowMillis)
        val pendingIntent = buildAlarmPendingIntent(alarm.id)
        val showIntent = PendingIntent.getActivity(
            context,
            alarm.id,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleAlarmClockCompat(triggerAt, showIntent, pendingIntent)
        return triggerAt
    }

    fun cancelAlarm(alarmId: Int) {
        val pendingIntent = buildAlarmPendingIntent(alarmId)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun scheduleTimerCompletion(endEpochMillis: Long, label: String) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TIMER_TRIGGER
            putExtra(AlarmReceiver.EXTRA_LABEL, label)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_CODE_TIMER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactCompat(endEpochMillis, pi)
    }

    fun cancelTimerCompletion() {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TIMER_TRIGGER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_CODE_TIMER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
        pi.cancel()
    }

    fun scheduleSleepSnooze(snoozeMinutes: Int) {
        val triggerAt = System.currentTimeMillis() + snoozeMinutes.coerceIn(1, 60) * 60_000L
        val wakeIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_SLEEP_WAKE_TRIGGER
        }
        val wakePi = PendingIntent.getBroadcast(
            context,
            REQ_CODE_SLEEP_WAKE_SNOOZE,
            wakeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = PendingIntent.getActivity(
            context,
            REQ_CODE_SLEEP_WAKE_SNOOZE,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleAlarmClockCompat(triggerAt, showIntent, wakePi)
    }

    fun scheduleSleepSchedule(sleep: SleepScheduleState, nowMillis: Long = System.currentTimeMillis()) {
        cancelSleepSchedule()
        if (!sleep.enabled) return

        // Schedule Wake-Up Alarm if enabled
        if (sleep.wakeAlarmEnabled) {
            val wakeTrigger = AlarmTimeCalculator.calculateNextTriggerMillis(
                hour = sleep.wakeHour,
                minute = sleep.wakeMinute,
                repeatDaysMask = sleep.repeatDaysMask,
                nowMillis = nowMillis
            )
            val wakeIntent = Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_SLEEP_WAKE_TRIGGER
            }
            val wakePi = PendingIntent.getBroadcast(
                context,
                REQ_CODE_SLEEP_WAKE,
                wakeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val showIntent = PendingIntent.getActivity(
                context,
                REQ_CODE_SLEEP_WAKE,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleAlarmClockCompat(wakeTrigger, showIntent, wakePi)
        }

        // Schedule Bedtime Reminder if enabled
        val reminderTrigger = AlarmTimeCalculator.calculateNextBedtimeReminderMillis(sleep, nowMillis)
        if (reminderTrigger != null) {
            val reminderIntent = Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_BEDTIME_REMINDER
            }
            val reminderPi = PendingIntent.getBroadcast(
                context,
                REQ_CODE_BEDTIME_REMINDER,
                reminderIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleExactCompat(reminderTrigger, reminderPi)
        }
    }

    fun cancelSleepSchedule() {
        val wakePi = PendingIntent.getBroadcast(
            context,
            REQ_CODE_SLEEP_WAKE,
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_SLEEP_WAKE_TRIGGER
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(wakePi)
        wakePi.cancel()

        val reminderPi = PendingIntent.getBroadcast(
            context,
            REQ_CODE_BEDTIME_REMINDER,
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_BEDTIME_REMINDER
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(reminderPi)
        reminderPi.cancel()
    }

    suspend fun rescheduleAll() {
        val alarms = alarmRepository.getAllAlarmsSync()
        val now = System.currentTimeMillis()
        alarms.forEach { alarm ->
            if (alarm.isEnabled) {
                if (alarm.snoozeUntilMillis != null && alarm.snoozeUntilMillis <= now) {
                    // Expired snooze across shutdown: clear snooze and schedule normal or disable
                    alarmRepository.updateSnoozeUntil(alarm.id, null)
                    val refreshed = alarm.copy(snoozeUntilMillis = null)
                    scheduleAlarm(refreshed)
                } else {
                    scheduleAlarm(alarm)
                }
            } else {
                cancelAlarm(alarm.id)
            }
        }

        val sleep = settingsRepository.getSleepScheduleSync()
        scheduleSleepSchedule(sleep)

        val timer = settingsRepository.getTimerSync()
        if (timer.isRunning && timer.endEpochMillis > now) {
            scheduleTimerCompletion(timer.endEpochMillis, timer.label)
        }
    }

    private fun buildAlarmPendingIntent(alarmId: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_TRIGGER
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getBroadcast(
            context,
            REQ_CODE_ALARM_BASE + alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleAlarmClockCompat(
        triggerAtMillis: Long,
        showIntent: PendingIntent,
        operation: PendingIntent
    ) {
        try {
            if (canScheduleExactAlarms()) {
                val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                alarmManager.setAlarmClock(info, operation)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "Exact alarm permission missing, falling back to inexact alarm", se)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        }
    }

    private fun scheduleExactCompat(triggerAtMillis: Long, operation: PendingIntent) {
        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation
                )
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "Exact alarm permission missing, falling back to inexact alarm", se)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        }
    }

    companion object {
        private const val TAG = "AlarmScheduler"
        private const val REQ_CODE_ALARM_BASE = 10_000
        private const val REQ_CODE_TIMER = 90_001
        private const val REQ_CODE_SLEEP_WAKE = 90_002
        private const val REQ_CODE_BEDTIME_REMINDER = 90_003
        private const val REQ_CODE_SLEEP_WAKE_SNOOZE = 90_004
    }
}
