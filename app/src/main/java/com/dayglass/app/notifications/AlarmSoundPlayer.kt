package com.dayglass.app.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri

object AlarmSoundPlayer {
    @Volatile
    private var mediaPlayer: MediaPlayer? = null

    fun play(context: Context, customUriString: String?) {
        stop()
        val appContext = context.applicationContext
        val primaryUri = customUriString?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
        val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val candidates = listOfNotNull(primaryUri, fallbackUri)
        for (uri in candidates) {
            if (tryPlayUri(appContext, uri)) {
                return
            }
        }
    }

    private fun tryPlayUri(context: Context, uri: Uri): Boolean {
        var player: MediaPlayer? = null
        return try {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(context, uri)
                isLooping = true
                prepare()
                start()
            }
            mediaPlayer = player
            true
        } catch (_: Exception) {
            try {
                player?.release()
            } catch (_: Exception) {
            }
            false
        }
    }

    fun stop() {
        val current = mediaPlayer ?: return
        mediaPlayer = null
        try {
            if (current.isPlaying) {
                current.stop()
            }
        } catch (_: Exception) {
        } finally {
            try {
                current.release()
            } catch (_: Exception) {
            }
        }
    }
}
