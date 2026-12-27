package com.example.utils

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

object SoundEffects {
    private val scope = CoroutineScope(Dispatchers.Default)

    fun playTick() {
        scope.launch {
            playToneDirect(700f, 25, 0.12f)
        }
    }

    fun playClick() {
        scope.launch {
            playToneDirect(900f, 15, 0.10f)
        }
    }

    fun playBet() {
        scope.launch {
            playToneDirect(523.25f, 40, 0.15f)
        }
    }

    fun playCash() {
        scope.launch {
            playToneDirect(880f, 45, 0.18f)
            delay(40)
            playToneDirect(1318.5f, 90, 0.22f)
        }
    }

    fun playUpgradeSuccess() {
        scope.launch {
            playToneDirect(523.25f, 50, 0.15f)
            delay(45)
            playToneDirect(659.25f, 50, 0.15f)
            delay(45)
            playToneDirect(783.99f, 100, 0.20f)
        }
    }

    fun playUpgradeFail() {
        scope.launch {
            playToneDirect(330f, 80, 0.15f)
            delay(70)
            playToneDirect(261f, 120, 0.15f)
        }
    }

    fun playWin() {
        scope.launch {
            val notes = listOf(523.25f, 659.25f, 783.99f, 1046.50f)
            for (note in notes) {
                playToneDirect(note, 65, 0.18f)
                delay(60)
            }
        }
    }

    fun playLevelUp() {
        scope.launch {
            val fanfare = listOf(440f, 554.37f, 659.25f, 880f, 1108.73f)
            for (f in fanfare) {
                playToneDirect(f, 70, 0.22f)
                delay(65)
            }
        }
    }

    fun playJackpot() {
        scope.launch {
            val notes = listOf(523.25f, 659.25f, 783.99f, 1046.50f, 1318.5f, 1567.98f)
            for (i in 0 until 2) {
                for (note in notes) {
                    playToneDirect(note, 45, 0.25f)
                    delay(40)
                }
            }
        }
    }

    fun playPhoneRing() {
        scope.launch {
            // Classic electronic telephone ring ring
            for (r in 0..1) {
                playToneDirect(853f, 40, 0.20f)
                delay(30)
                playToneDirect(960f, 50, 0.22f)
                delay(40)
                playToneDirect(853f, 60, 0.20f)
                delay(120)
            }
        }
    }

    fun playMessageSms() {
        scope.launch {
            playToneDirect(587.33f, 45, 0.18f)
            delay(40)
            playToneDirect(880.00f, 75, 0.20f)
        }
    }

    private suspend fun playToneDirect(frequency: Float, durationMs: Int, volume: Float) {
        try {
            val sampleRate = 8000
            val numSamples = (durationMs * sampleRate / 1000)
            if (numSamples <= 0) return
            val sample = DoubleArray(numSamples)
            val generatedSnd = ShortArray(numSamples)

            for (i in 0 until numSamples) {
                // Primary wave
                val primary = sin(2.0 * Math.PI * i / (sampleRate / frequency))
                // Warm perfect-fifth overtone (1.5x) for a soft chime texture
                val overtone = sin(2.0 * Math.PI * i / (sampleRate / (frequency * 1.5f))) * 0.3
                sample[i] = (primary + overtone) / 1.3
            }

            for (i in 0 until numSamples) {
                // Smooth 15% fade-in to prevent sharp clicks
                val fadeIn = if (i < numSamples * 0.15) {
                    (i.toDouble() / (numSamples * 0.15))
                } else {
                    1.0
                }
                // Linear decay over the remaining 85% of samples for a soft bell quality
                val fadeOut = if (i > numSamples * 0.15) {
                    1.0 - ((i - numSamples * 0.15) / (numSamples * 0.85))
                } else {
                    1.0
                }
                val envelope = fadeIn * fadeOut
                generatedSnd[i] = (sample[i] * 32767.0 * envelope * volume).toInt().toShort()
            }

            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(numSamples * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            audioTrack.write(generatedSnd, 0, numSamples)
            audioTrack.play()
            delay(durationMs.toLong() + 10)
            audioTrack.release()
        } catch (e: Throwable) {
            // fallback gracefully
        }
    }
}
