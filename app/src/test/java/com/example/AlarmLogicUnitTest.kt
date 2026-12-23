package com.example

import com.example.alarm.AlarmTimeCalculator
import com.example.data.local.AlarmEntity
import com.example.data.local.WeekdayMask
import com.example.data.preferences.SleepScheduleState
import com.example.ui.screens.formatStopwatchMillis
import com.example.ui.screens.formatTimerMillis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class AlarmLogicUnitTest {

    @Test
    fun oneShotAlarmRollsOverToTomorrowWhenTimePassed() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 14, 9, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val trigger = AlarmTimeCalculator.calculateNextTriggerMillis(
            hour = 7,
            minute = 0,
            repeatDaysMask = 0,
            nowMillis = cal.timeInMillis
        )
        val expected = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 15, 7, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals(expected, trigger)
    }

    @Test
    fun repeatingWeekdayAlarmSkipsWeekend() {
        // Friday Dec 18, 2026 at 10:00 AM -> next weekday alarm at 7:00 AM should be Monday Dec 21
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 18, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val trigger = AlarmTimeCalculator.calculateNextTriggerMillis(
            hour = 7,
            minute = 0,
            repeatDaysMask = WeekdayMask.WEEKDAYS,
            nowMillis = cal.timeInMillis
        )
        val resultCal = Calendar.getInstance().apply { timeInMillis = trigger }
        assertEquals(Calendar.MONDAY, resultCal.get(Calendar.DAY_OF_WEEK))
        assertEquals(21, resultCal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun activeSnoozeOverridesNextRegularTrigger() {
        val now = 1_700_000_000_000L
        val snoozeTarget = now + 600_000L
        val alarm = AlarmEntity(
            id = 1,
            hour = 7,
            minute = 0,
            isEnabled = true,
            snoozeUntilMillis = snoozeTarget
        )
        assertEquals(snoozeTarget, AlarmTimeCalculator.calculateNextTriggerMillis(alarm, now))
    }

    @Test
    fun sleepScheduleCalculatesOvernightDuration() {
        val sleep = SleepScheduleState(
            enabled = true,
            bedtimeHour = 22,
            bedtimeMinute = 30,
            wakeHour = 6,
            wakeMinute = 30
        )
        assertEquals(8 * 60, sleep.sleepDurationMinutes)
        assertNotNull(AlarmTimeCalculator.calculateNextBedtimeReminderMillis(sleep))
    }

    @Test
    fun countdownAndFormattingProduceAccurateStrings() {
        assertEquals("00:05:00", formatTimerMillis(300_000L))
        assertEquals("01:02.50", formatStopwatchMillis(62_500L))
        assertEquals("Weekdays", WeekdayMask.formatMask(WeekdayMask.WEEKDAYS))
        val countdown = AlarmTimeCalculator.formatCountdown(10_000_000L + 90 * 60_000L, 10_000_000L)
        assertTrue(countdown.contains("1h 30m"))
    }
}
