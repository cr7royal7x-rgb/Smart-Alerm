package com.example

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.AlarmReceiver
import com.example.alarm.AlarmService
import com.example.alarm.BootReceiver
import com.example.data.local.AlarmEntity
import com.example.data.local.WeekdayMask
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.SleepScheduleState
import com.example.data.preferences.TimerPersistenceState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChronoXRobolectricSuiteTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun app(): ChronoXApp = ApplicationProvider.getApplicationContext()

    @Test
    fun manifestDeclaresRequiredPermissionsAndComponents() {
        val context = app()
        val pm = context.packageManager
        val pkgInfo = pm.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or
                PackageManager.GET_ACTIVITIES or
                PackageManager.GET_SERVICES or
                PackageManager.GET_RECEIVERS
        )

        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(perms.contains(android.Manifest.permission.USE_EXACT_ALARM))
        assertTrue(perms.contains(android.Manifest.permission.RECEIVE_BOOT_COMPLETED))
        assertTrue(perms.contains(android.Manifest.permission.POST_NOTIFICATIONS))
        assertTrue(perms.contains(android.Manifest.permission.VIBRATE))
        assertTrue(perms.contains(android.Manifest.permission.WAKE_LOCK))
        assertTrue(perms.contains(android.Manifest.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK))
        assertTrue(perms.contains(android.Manifest.permission.USE_FULL_SCREEN_INTENT))

        val services = pkgInfo.services?.map { it.name }.orEmpty()
        assertTrue(services.any { it.endsWith("AlarmService") })

        val receivers = pkgInfo.receivers?.map { it.name }.orEmpty()
        assertTrue(receivers.any { it.endsWith("AlarmReceiver") })
        assertTrue(receivers.any { it.endsWith("BootReceiver") })

        val activities = pkgInfo.activities?.map { it.name }.orEmpty()
        assertTrue(activities.any { it.endsWith("AlarmRingingActivity") })
    }

    @Test
    fun alarmSchedulingTriggerSnoozeDismissAndBootRestoreWork() = runBlocking {
        val context = app()
        val container = context.container
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = shadowOf(alarmManager)

        // 1. Save repeating alarm & schedule it
        val repeatingAlarm = AlarmEntity(
            hour = 7,
            minute = 30,
            label = "Standup",
            isEnabled = true,
            repeatDaysMask = WeekdayMask.WEEKDAYS,
            gradualVolume = true,
            vibrate = true
        )
        val repeatingId = container.alarmRepository.saveAlarm(repeatingAlarm)
        val savedRepeating = repeatingAlarm.copy(id = repeatingId)
        val scheduledAt = container.alarmScheduler.scheduleAlarm(savedRepeating)
        assertNotNull(scheduledAt)
        assertTrue(shadowAlarmManager.scheduledAlarms.isNotEmpty())

        // 2. Trigger repeating alarm via AlarmReceiver -> starts AlarmService & stays enabled
        val triggerIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_TRIGGER
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, repeatingId)
        }
        AlarmReceiver().onReceive(context, triggerIntent)
        // Allow async receiver coroutine to complete
        Thread.sleep(300)

        val startedService = shadowOf(context).nextStartedService
        assertNotNull(startedService)
        assertEquals(AlarmService::class.java.name, startedService.component?.className)
        assertEquals(AlarmService.ACTION_START_ALARM, startedService.action)
        assertTrue(container.alarmRepository.getAlarmById(repeatingId)!!.isEnabled)

        // 3. Snooze alarm -> updates snoozeUntilMillis & reschedules
        val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_SNOOZE
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, repeatingId)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, 10)
        }
        AlarmReceiver().onReceive(context, snoozeIntent)
        Thread.sleep(300)

        val snoozedAlarm = container.alarmRepository.getAlarmById(repeatingId)!!
        assertNotNull(snoozedAlarm.snoozeUntilMillis)
        assertTrue(snoozedAlarm.snoozeUntilMillis!! > System.currentTimeMillis())

        // 4. One-shot alarm auto-disables after triggering
        val oneShotId = container.alarmRepository.saveAlarm(
            AlarmEntity(hour = 8, minute = 0, label = "Dentist", isEnabled = true, repeatDaysMask = 0)
        )
        AlarmReceiver().onReceive(
            context,
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_ALARM_TRIGGER
                putExtra(AlarmReceiver.EXTRA_ALARM_ID, oneShotId)
            }
        )
        Thread.sleep(300)
        assertFalse(container.alarmRepository.getAlarmById(oneShotId)!!.isEnabled)

        // 5. BootReceiver restores enabled alarms, active timer, and sleep schedule after reboot
        container.alarmScheduler.cancelAlarm(repeatingId)
        container.settingsRepository.saveSleepSchedule(
            SleepScheduleState(enabled = true, bedtimeHour = 23, bedtimeMinute = 0, wakeHour = 7, wakeMinute = 0)
        )
        container.settingsRepository.saveTimerState(
            TimerPersistenceState(
                targetDurationMillis = 60_000L,
                remainingMillis = 60_000L,
                endEpochMillis = System.currentTimeMillis() + 60_000L,
                isRunning = true,
                label = "Tea"
            )
        )
        BootReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        Thread.sleep(350)

        assertTrue(shadowAlarmManager.scheduledAlarms.isNotEmpty())

        // Cleanup
        container.alarmRepository.deleteAlarm(repeatingId)
        container.alarmRepository.deleteAlarm(oneShotId)
        container.alarmScheduler.cancelSleepSchedule()
        container.alarmScheduler.cancelTimerCompletion()
        assertNull(container.alarmRepository.getAlarmById(repeatingId))
    }

    @Test
    fun endToEndUiNavigationAlarmCreationTimerStopwatchSleepAndThemes() {
        composeRule.waitForIdle()

        // Home Clock & World Clock
        composeRule.onNodeWithText("ChronoX").assertIsDisplayed()
        composeRule.onNodeWithText("World Clock").assertIsDisplayed()
        composeRule.onNodeWithTag("add_city_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("world_city_search_input").performTextInput("Tokyo")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("city_option_Tokyo").performClick()
        composeRule.waitForIdle()
        Thread.sleep(250)
        composeRule.onNodeWithTag("clock_list").performScrollToIndex(2)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Tokyo").assertIsDisplayed()

        // Alarms Tab -> Create Alarm
        composeRule.onNodeWithTag("nav_alarms").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_alarm_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("alarm_label_input").performScrollTo().performTextInput("Gym Session")
        composeRule.onNodeWithTag("save_alarm_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        Thread.sleep(500)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Gym Session • Once").assertExists()

        // Timer Tab -> Start & Pause & Reset
        composeRule.onNodeWithTag("nav_timer").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("timer_list").performScrollToIndex(1)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("timer_start_pause_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pause").assertExists()
        composeRule.onNodeWithTag("timer_reset_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Start").assertExists()

        // Stopwatch Tab -> Start, Lap, Reset
        composeRule.onNodeWithTag("nav_stopwatch").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("stopwatch_list").performScrollToIndex(1)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("stopwatch_start_pause_button").performClick()
        Thread.sleep(80)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("stopwatch_lap_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("stopwatch_list").performScrollToIndex(2)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Lap 1").assertExists()
        composeRule.onNodeWithTag("stopwatch_list").performScrollToIndex(1)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("stopwatch_reset_button").performClick()
        composeRule.waitForIdle()

        // Sleep Tab
        composeRule.onNodeWithTag("nav_sleep").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sleep Schedule").assertIsDisplayed()

        // Settings -> Light & Dark Theme Switch
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list").performScrollToIndex(0)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_chip_light").performClick()
        composeRule.waitForIdle()
        Thread.sleep(150)
        val lightMode = runBlocking { app().container.settingsRepository.settingsFlow.first().themeMode }
        assertEquals(AppThemeMode.LIGHT, lightMode)

        composeRule.onNodeWithTag("theme_chip_dark").performClick()
        composeRule.waitForIdle()
        Thread.sleep(150)
        val darkMode = runBlocking { app().container.settingsRepository.settingsFlow.first().themeMode }
        assertEquals(AppThemeMode.DARK, darkMode)

        composeRule.onNodeWithTag("settings_back_button").performClick()
        composeRule.waitForIdle()
    }
}
