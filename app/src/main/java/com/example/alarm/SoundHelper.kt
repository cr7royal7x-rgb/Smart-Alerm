package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AlarmSoundOption(
    val title: String,
    val uri: String,
    val category: String
)

object SoundHelper {

    suspend fun loadAvailableSounds(context: Context): List<AlarmSoundOption> = withContext(Dispatchers.IO) {
        val result = mutableListOf<AlarmSoundOption>()
        val seenUris = mutableSetOf<String>()

        val defaultAlarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        result.add(
            AlarmSoundOption(
                title = "Default System Alarm",
                uri = defaultAlarmUri?.toString().orEmpty(),
                category = "Default"
            )
        )
        defaultAlarmUri?.toString()?.let { seenUris.add(it) }

        collectRingtones(context, RingtoneManager.TYPE_ALARM, "Alarm Tones", result, seenUris, limit = 16)
        collectRingtones(context, RingtoneManager.TYPE_RINGTONE, "Ringtones", result, seenUris, limit = 12)
        collectRingtones(context, RingtoneManager.TYPE_NOTIFICATION, "Gentle Chimes", result, seenUris, limit = 8)

        result
    }

    private fun collectRingtones(
        context: Context,
        type: Int,
        category: String,
        target: MutableList<AlarmSoundOption>,
        seenUris: MutableSet<String>,
        limit: Int
    ) {
        try {
            val manager = RingtoneManager(context).apply { setType(type) }
            val cursor = manager.cursor
            var count = 0
            while (cursor.moveToNext() && count < limit) {
                val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX).orEmpty()
                val uri = manager.getRingtoneUri(cursor.position)?.toString().orEmpty()
                if (title.isNotBlank() && uri.isNotBlank() && seenUris.add(uri)) {
                    target.add(AlarmSoundOption(title = title, uri = uri, category = category))
                    count++
                }
            }
        } catch (_: Exception) {
            // Gracefully ignore if a device restricts cursor access
        }
    }

    fun resolveTitle(context: Context, uriString: String): String {
        if (uriString.isBlank()) return "Default Alarm"
        return try {
            val ringtone = RingtoneManager.getRingtone(context, Uri.parse(uriString))
            ringtone?.getTitle(context)?.takeIf { it.isNotBlank() } ?: "Custom Sound"
        } catch (_: Exception) {
            "Custom Sound"
        }
    }
}

class SoundPreviewPlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null

    fun playPreview(uriString: String) {
        stop()
        val uri = if (uriString.isNotBlank()) {
            Uri.parse(uriString)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        } ?: return

        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(context, uri)
                isLooping = false
                prepare()
                setVolume(0.75f, 0.75f)
                start()
            }
        } catch (_: Exception) {
            stop()
        }
    }

    fun stop() {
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
}
