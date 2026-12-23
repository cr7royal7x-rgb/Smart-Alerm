package com.example.alarm

import com.example.data.local.AlarmEntity
import com.example.data.local.WeekdayMask
import com.example.data.preferences.SleepScheduleState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class NextAlarmInfo(
    val triggerAtMillis: Long,
    val label: String,
    val isSnoozed: Boolean,
    val isSleepWake: Boolean = false
)

object AlarmTimeCalculator {

    fun calculateNextTriggerMillis(
        hour: Int,
        minute: Int,
        repeatDaysMask: Int,
        snoozeUntilMillis: Long? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        if (snoozeUntilMillis != null && snoozeUntilMillis > nowMillis) {
            return snoozeUntilMillis
        }

        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (repeatDaysMask == 0) {
            if (candidate.timeInMillis <= nowMillis) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }

        for (offsetDays in 0..7) {
            val checkCal = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offsetDays)
            }
            val dayBit = WeekdayMask.calendarDayToMask(checkCal.get(Calendar.DAY_OF_WEEK))
            if ((repeatDaysMask and dayBit) != 0 && checkCal.timeInMillis > nowMillis) {
                return checkCal.timeInMillis
            }
        }

        // Fallback (should not happen if repeatDaysMask != 0)
        candidate.add(Calendar.DAY_OF_YEAR, 1)
        return candidate.timeInMillis
    }

    fun calculateNextTriggerMillis(
        alarm: AlarmEntity,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        return calculateNextTriggerMillis(
            hour = alarm.hour,
            minute = alarm.minute,
            repeatDaysMask = alarm.repeatDaysMask,
            snoozeUntilMillis = alarm.snoozeUntilMillis,
            nowMillis = nowMillis
        )
    }

    fun calculateNextBedtimeReminderMillis(
        sleep: SleepScheduleState,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        if (!sleep.enabled || sleep.reminderMinutesBefore <= 0) return null
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, sleep.bedtimeHour)
            set(Calendar.MINUTE, sleep.bedtimeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -sleep.reminderMinutesBefore)
        }
        val mask = sleep.repeatDaysMask
        if (mask == 0) {
            if (cal.timeInMillis <= nowMillis) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return cal.timeInMillis
        }
        for (offset in 0..7) {
            val check = (cal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val dayBit = WeekdayMask.calendarDayToMask(check.get(Calendar.DAY_OF_WEEK))
            if ((mask and dayBit) != 0 && check.timeInMillis > nowMillis) {
                return check.timeInMillis
            }
        }
        return null
    }

    fun findSoonestAlarm(
        alarms: List<AlarmEntity>,
        sleep: SleepScheduleState,
        nowMillis: Long = System.currentTimeMillis()
    ): NextAlarmInfo? {
        val candidates = mutableListOf<NextAlarmInfo>()

        alarms.filter { it.isEnabled }.forEach { alarm ->
            val trigger = calculateNextTriggerMillis(alarm, nowMillis)
            val isSnoozed = alarm.snoozeUntilMillis != null && alarm.snoozeUntilMillis > nowMillis
            candidates.add(
                NextAlarmInfo(
                    triggerAtMillis = trigger,
                    label = alarm.label.ifBlank { "Alarm" },
                    isSnoozed = isSnoozed,
                    isSleepWake = false
                )
            )
        }

        if (sleep.enabled && sleep.wakeAlarmEnabled) {
            val wakeTrigger = calculateNextTriggerMillis(
                hour = sleep.wakeHour,
                minute = sleep.wakeMinute,
                repeatDaysMask = sleep.repeatDaysMask,
                nowMillis = nowMillis
            )
            candidates.add(
                NextAlarmInfo(
                    triggerAtMillis = wakeTrigger,
                    label = "Wake Up",
                    isSnoozed = false,
                    isSleepWake = true
                )
            )
        }

        return candidates.minByOrNull { it.triggerAtMillis }
    }

    fun formatCountdown(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diff = (targetMillis - nowMillis).coerceAtLeast(0L)
        val totalMinutes = ((diff + 59_999L) / 60_000L).toInt()
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val minutes = totalMinutes % 60

        return when {
            diff < 60_000L -> "Less than 1 min"
            days > 0 -> "${days}d ${hours}h ${minutes}m"
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            else -> "${minutes}m"
        }
    }

    fun formatTime(hour: Int, minute: Int, use24Hour: Boolean): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }
        val pattern = if (use24Hour) "HH:mm" else "h:mm a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(cal.time)
    }

    fun formatTriggerTimestamp(millis: Long, use24Hour: Boolean): String {
        val pattern = if (use24Hour) "EEE, HH:mm" else "EEE, h:mm a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
    }
}
