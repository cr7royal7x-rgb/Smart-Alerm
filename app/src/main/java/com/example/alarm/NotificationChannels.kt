package com.example.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object NotificationChannels {
    const val CHANNEL_ALARM_RINGING = "chronox_alarm_ringing"
    const val CHANNEL_TIMER_ALERT = "chronox_timer_alert"
    const val CHANNEL_BEDTIME = "chronox_bedtime"

    fun createAll(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM_RINGING,
            "Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Active alarm ringing alerts and controls"
            setSound(null, null) // Sound is handled by AlarmService MediaPlayer for gradual volume
            enableVibration(false) // Vibration is handled by AlarmService Vibrator
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }

        val timerChannel = NotificationChannel(
            CHANNEL_TIMER_ALERT,
            "Timers",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Timer completion alerts"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        val bedtimeChannel = NotificationChannel(
            CHANNEL_BEDTIME,
            "Sleep & Bedtime Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Wind-down reminders before your scheduled bedtime"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannels(listOf(alarmChannel, timerChannel, bedtimeChannel))
    }
}
