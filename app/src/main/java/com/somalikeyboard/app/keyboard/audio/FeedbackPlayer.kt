package com.somalikeyboard.app.keyboard.audio

import android.content.Context
import android.media.AudioManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.somalikeyboard.app.keyboard.TypingFeedbackMode
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val SAMPLE_RATE = 44100
private const val CLICK_DURATION_MS = 22
private const val CLICK_PRIMARY_HZ = 1050.0
private const val CLICK_SECONDARY_HZ = 1800.0
private const val CLICK_GAIN = 0.028
private const val VIBRATE_DURATION_MS = 8L

/**
 * Per-keypress feedback: an 8ms vibration and/or a short soft synthesized keyboard click.
 */
class FeedbackPlayer(context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val clickSamples: ShortArray by lazy { generateClick() }
    private var audioTrack: AudioTrack? = null

    fun trigger(
        haptics: Boolean,
        sound: Boolean,
        typingFeedbackMode: TypingFeedbackMode = TypingFeedbackMode.SYSTEM,
    ) {
        when (typingFeedbackMode) {
            TypingFeedbackMode.SYSTEM -> triggerSystemMode()
            TypingFeedbackMode.SOUND -> click()
            TypingFeedbackMode.VIBRATION -> vibrateShort()
            TypingFeedbackMode.SILENT -> Unit
        }
    }

    private fun triggerSystemMode() {
        when (audioManager?.ringerMode) {
            AudioManager.RINGER_MODE_VIBRATE -> vibrateShort()
            AudioManager.RINGER_MODE_NORMAL -> click()
            else -> Unit
        }
    }

    private fun vibrateShort() {
        val v = vibrator ?: return
        try {
            v.vibrate(VibrationEffect.createOneShot(VIBRATE_DURATION_MS, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {
            // Vibrator hardware missing/denied — silently ignore, as the source design does.
        }
    }

    private fun click() {
        try {
            val track = ensureAudioTrack()
            track.stop()
            track.reloadStaticData()
            track.play()
        } catch (_: Exception) {
            // No audio output available — ignore.
        }
    }

    private fun ensureAudioTrack(): AudioTrack {
        audioTrack?.let { return it }
        val bytes = clickSamples.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(clickSamples, 0, clickSamples.size)
        audioTrack = track
        return track
    }

    private fun generateClick(): ShortArray {
        val sampleCount = SAMPLE_RATE * CLICK_DURATION_MS / 1000
        val buffer = ShortArray(sampleCount)
        for (i in 0 until sampleCount) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / sampleCount
            val attack = (i / 28.0).coerceAtMost(1.0)
            val envelope = attack * exp(-progress * 9.0)
            val body = sin(2 * PI * CLICK_PRIMARY_HZ * t) * 0.72 +
                sin(2 * PI * CLICK_SECONDARY_HZ * t) * 0.28
            buffer[i] = (body * envelope * CLICK_GAIN * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }

    fun release() {
        audioTrack?.release()
        audioTrack = null
    }
}
