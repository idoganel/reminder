package com.aspartame.remindme

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.util.Log

object AlertSoundPlayer {
    private const val TAG = "AlertSoundPlayer"
    private var mediaPlayer: MediaPlayer? = null

    fun play(context: Context) {
        stop()
        val appContext = context.applicationContext
        val soundUri = AppSettings.notificationSoundUri(appContext)
        val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

        mediaPlayer = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(appContext, soundUri)
                isLooping = true
                prepare()
                start()
            }
        }.recoverCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(appContext, fallbackUri)
                isLooping = true
                prepare()
                start()
            }
        }.onFailure {
            Log.w(TAG, "Unable to start alert sound", it)
        }.getOrNull()
    }

    fun stop() {
        mediaPlayer?.runCatching {
            stop()
        }
        mediaPlayer?.release()
        mediaPlayer = null
    }
}
