package com.aspartame.remindme

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.util.Log

object AlertSoundPlayer {
    private const val TAG = "AlertSoundPlayer"
    private var mediaPlayer: MediaPlayer? = null

    fun play(context: Context) {
        play(context, AppSettings.notificationSoundUri(context.applicationContext), true)
    }

    fun play(context: Context, soundUri: Uri?, looping: Boolean) {
        stop()
        val appContext = context.applicationContext
        val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

        mediaPlayer = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(appContext, soundUri ?: fallbackUri)
                isLooping = looping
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
                isLooping = looping
                prepare()
                start()
            }
        }.onFailure {
            Log.w(TAG, "Unable to start alert sound", it)
        }.getOrNull()
    }

    fun playPreview(context: Context, soundUri: Uri?) {
        play(context, soundUri, false)
    }

    fun stop() {
        mediaPlayer?.runCatching {
            stop()
        }
        mediaPlayer?.release()
        mediaPlayer = null
    }
}
