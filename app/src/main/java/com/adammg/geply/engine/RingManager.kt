package com.adammg.geply.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper

object RingManager {

    private var mediaPlayer: MediaPlayer? = null
    private var lastRingTimestamp = 0L
    private const val COOLDOWN_MS = 30 * 1000L // 30 seconds cooldown
    private const val MAX_DURATION_MS = 30 * 1000L // 30 seconds max duration

    @Synchronized
    fun playRingAlert(context: Context): Result<String> {
        val now = System.currentTimeMillis()
        if (now - lastRingTimestamp < COOLDOWN_MS) {
            val remainingSec = ((COOLDOWN_MS - (now - lastRingTimestamp)) / 1000).toInt()
            return Result.failure(IllegalStateException("Ring alert on cooldown. Please wait ${remainingSec}s."))
        }

        try {
            stopRingAlert()

            val alertUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            mediaPlayer = MediaPlayer().apply {
                setDataSource(context.applicationContext, alertUri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                prepare()
                start()
            }

            lastRingTimestamp = now

            // Automatically stop after max duration
            Handler(Looper.getMainLooper()).postDelayed({
                stopRingAlert()
            }, MAX_DURATION_MS)

            return Result.success("RING alert started successfully.")
        } catch (e: Exception) {
            e.printStackTrace()
            return Result.failure(e)
        }
    }

    @Synchronized
    fun stopRingAlert() {
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        } catch (e: Exception) {
            // Ignore
        } finally {
            mediaPlayer = null
        }
    }
}
