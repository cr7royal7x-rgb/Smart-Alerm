package com.example.alarm

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.ChronoXApp
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AlarmService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var volumeRampJob: Job? = null
    private var autoSilenceJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelfCleanly()
                return START_NOT_STICKY
            }
            ACTION_START_ALARM, ACTION_START_TIMER, ACTION_START_SLEEP_WAKE -> {
                val isTimer = intent.action == ACTION_START_TIMER
                val isSleepWake = intent.action == ACTION_START_SLEEP_WAKE
                val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
                val label = intent.getStringExtra(EXTRA_LABEL).orEmpty()
                val soundUri = intent.getStringExtra(EXTRA_SOUND_URI).orEmpty()
                val vibrate = intent.getBooleanExtra(EXTRA_VIBRATE, true)
                val gradual = intent.getBooleanExtra(EXTRA_GRADUAL, true)
                val gradualSec = intent.getIntExtra(EXTRA_GRADUAL_SECONDS, 30)
                val snoozeMin = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, 10)
                val volumePct = intent.getIntExtra(EXTRA_VOLUME_PERCENT, 85)
                val autoSilenceMin = intent.getIntExtra(EXTRA_AUTO_SILENCE_MIN, 15)

                acquireWakeLock()

                val title = when {
                    isTimer -> label.ifBlank { getString(R.string.timer_complete) }
                    isSleepWake -> label.ifBlank { "Good Morning • Wake Up" }
                    else -> label.ifBlank { "ChronoX Alarm" }
                }

                AlarmStateHolder.setRinging(
                    ActiveRingState(
                        alarmId = alarmId,
                        label = title,
                        isTimer = isTimer,
                        isSleepWake = isSleepWake,
                        snoozeMinutes = snoozeMin,
                        gradualVolume = gradual
                    )
                )

                val notification = buildRingingNotification(
                    alarmId = alarmId,
                    title = title,
                    isTimer = isTimer,
                    isSleepWake = isSleepWake,
                    snoozeMinutes = snoozeMin
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                startAlarmAudio(
                    soundUriString = soundUri,
                    targetVolume = (volumePct / 100f).coerceIn(0.1f, 1f),
                    gradual = gradual && !isTimer,
                    gradualDurationSec = gradualSec
                )

                if (vibrate) {
                    startVibration()
                }

                scheduleAutoSilence(autoSilenceMin)
                launchFullScreenActivity(alarmId, title, isTimer, isSleepWake, snoozeMin, gradual)
            }
        }
        return START_NOT_STICKY
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock?.isHeld == true) return
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "ChronoX:AlarmServiceWakeLock"
            ).apply {
                acquire(15 * 60 * 1000L)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to acquire wake lock", e)
        }
    }

    private fun buildRingingNotification(
        alarmId: Int,
        title: String,
        isTimer: Boolean,
        isSleepWake: Boolean,
        snoozeMinutes: Int
    ): android.app.Notification {
        val channelId = if (isTimer) {
            NotificationChannels.CHANNEL_TIMER_ALERT
        } else {
            NotificationChannels.CHANNEL_ALARM_RINGING
        }

        val fullScreenIntent = Intent(this, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_LABEL, title)
            putExtra(EXTRA_IS_TIMER, isTimer)
            putExtra(EXTRA_IS_SLEEP_WAKE, isSleepWake)
            putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        }
        val fullScreenPi = PendingIntent.getActivity(
            this,
            100,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_DISMISS
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        val dismissPi = PendingIntent.getBroadcast(
            this,
            101,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(if (isTimer) "Tap to dismiss timer alert" else "Alarm is ringing")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPi)
            .setFullScreenIntent(fullScreenPi, true)
            .addAction(0, getString(R.string.dismiss), dismissPi)

        if (!isTimer && alarmId != -1) {
            val snoozeIntent = Intent(this, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_SNOOZE
                putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            }
            val snoozePi = PendingIntent.getBroadcast(
                this,
                102,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "${getString(R.string.snooze)} (${snoozeMinutes}m)", snoozePi)
        }

        return builder.build()
    }

    private fun launchFullScreenActivity(
        alarmId: Int,
        title: String,
        isTimer: Boolean,
        isSleepWake: Boolean,
        snoozeMinutes: Int,
        gradual: Boolean
    ) {
        try {
            val activityIntent = Intent(this, AlarmRingingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_ALARM_ID, alarmId)
                putExtra(EXTRA_LABEL, title)
                putExtra(EXTRA_IS_TIMER, isTimer)
                putExtra(EXTRA_IS_SLEEP_WAKE, isSleepWake)
                putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
                putExtra(EXTRA_GRADUAL, gradual)
            }
            startActivity(activityIntent)
        } catch (e: Exception) {
            Log.w(TAG, "Direct activity start blocked; fullScreenIntent notification will handle", e)
        }
    }

    private fun startAlarmAudio(
        soundUriString: String,
        targetVolume: Float,
        gradual: Boolean,
        gradualDurationSec: Int
    ) {
        stopAudio()
        val resolvedUri = resolveAlarmUri(soundUriString) ?: return
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmService, resolvedUri)
                isLooping = true
                prepare()
                val startVol = if (gradual) 0.05f else targetVolume
                setVolume(startVol, startVol)
                start()
            }
            mediaPlayer = player

            if (gradual && gradualDurationSec > 0) {
                volumeRampJob?.cancel()
                volumeRampJob = serviceScope.launch {
                    val steps = (gradualDurationSec * 2).coerceAtLeast(10)
                    val stepDelayMs = (gradualDurationSec * 1000L) / steps
                    for (i in 1..steps) {
                        if (!isActive) break
                        val fraction = i.toFloat() / steps.toFloat()
                        val vol = (0.05f + (targetVolume - 0.05f) * fraction).coerceIn(0.05f, targetVolume)
                        try {
                            mediaPlayer?.setVolume(vol, vol)
                        } catch (_: IllegalStateException) {
                            break
                        }
                        delay(stepDelayMs)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error playing alarm URI $resolvedUri, trying fallback", e)
            playFallbackTone(targetVolume)
        }
    }

    private fun playFallbackTone(targetVolume: Float) {
        val fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: return
        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmService, fallback)
                isLooping = true
                prepare()
                setVolume(targetVolume, targetVolume)
                start()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Fallback ringtone also failed", e)
        }
    }

    private fun resolveAlarmUri(soundUriString: String): Uri? {
        if (soundUriString.isNotBlank()) {
            return Uri.parse(soundUriString)
        }
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    private fun startVibration() {
        stopVibration()
        try {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator = vib
            val pattern = longArrayOf(0, 500, 350, 500, 750)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(pattern, 0)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Vibration unavailable", e)
        }
    }

    private fun scheduleAutoSilence(minutes: Int) {
        autoSilenceJob?.cancel()
        autoSilenceJob = serviceScope.launch {
            delay(minutes.coerceIn(1, 60) * 60_000L)
            stopSelfCleanly()
        }
    }

    private fun stopAudio() {
        volumeRampJob?.cancel()
        volumeRampJob = null
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                reset()
                release()
            }
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    private fun stopVibration() {
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
        vibrator = null
    }

    private fun stopSelfCleanly() {
        autoSilenceJob?.cancel()
        stopAudio()
        stopVibration()
        AlarmStateHolder.setRinging(null)
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
        wakeLock = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        autoSilenceJob?.cancel()
        stopAudio()
        stopVibration()
        AlarmStateHolder.setRinging(null)
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AlarmService"
        private const val NOTIFICATION_ID = 4401

        const val ACTION_START_ALARM = "com.example.alarm.START_ALARM"
        const val ACTION_START_TIMER = "com.example.alarm.START_TIMER"
        const val ACTION_START_SLEEP_WAKE = "com.example.alarm.START_SLEEP_WAKE"
        const val ACTION_STOP = "com.example.alarm.STOP"

        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_SOUND_URI = "extra_sound_uri"
        const val EXTRA_VIBRATE = "extra_vibrate"
        const val EXTRA_GRADUAL = "extra_gradual"
        const val EXTRA_GRADUAL_SECONDS = "extra_gradual_seconds"
        const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
        const val EXTRA_VOLUME_PERCENT = "extra_volume_percent"
        const val EXTRA_AUTO_SILENCE_MIN = "extra_auto_silence_min"
        const val EXTRA_IS_TIMER = "extra_is_timer"
        const val EXTRA_IS_SLEEP_WAKE = "extra_is_sleep_wake"

        fun stop(context: Context) {
            val intent = Intent(context, AlarmService::class.java)
            context.stopService(intent)
        }
    }
}
