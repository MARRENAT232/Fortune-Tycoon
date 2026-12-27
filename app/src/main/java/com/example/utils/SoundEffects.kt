package com.example.utils

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.withContext
import kotlin.math.sin

object SoundEffects {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    // Cap concurrent AudioTracks so rapid tapping on real Android devices never exhausts AudioFlinger
    private val trackPermits = Semaphore(permits = 4)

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
        if (!trackPermits.tryAcquire()) return
        var audioTrack: AudioTrack? = null
        try {
            val sampleRate = 8000
            val numSamples = (durationMs * sampleRate / 1000)
            if (numSamples <= 0) return
            val generatedSnd = ShortArray(numSamples)
            val fadeInSamples = (numSamples * 0.15).coerceAtLeast(1.0)
            val fadeOutSamples = (numSamples * 0.85).coerceAtLeast(1.0)

            for (i in 0 until numSamples) {
                val primary = sin(2.0 * Math.PI * i / (sampleRate / frequency))
                val overtone = sin(2.0 * Math.PI * i / (sampleRate / (frequency * 1.5f))) * 0.3
                val sample = (primary + overtone) / 1.3
                val fadeIn = if (i < fadeInSamples) i.toDouble() / fadeInSamples else 1.0
                val fadeOut = if (i > fadeInSamples) (1.0 - ((i - fadeInSamples) / fadeOutSamples)).coerceAtLeast(0.0) else 1.0
                val envelope = fadeIn * fadeOut
                generatedSnd[i] = (sample * 32767.0 * envelope * volume).toInt().toShort()
            }

            audioTrack = AudioTrack.Builder()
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

            if (audioTrack.state != AudioTrack.STATE_INITIALIZED) {
                return
            }

            audioTrack.write(generatedSnd, 0, numSamples)
            audioTrack.play()
            delay(durationMs.toLong() + 15L)
        } catch (e: Throwable) {
            DiagnosticsLogger.warn("SoundEffects", "Skipped audio playback: ${e.javaClass.simpleName}")
        } finally {
            withContext(NonCancellable) {
                try {
                    audioTrack?.stop()
                } catch (_: Throwable) {
                }
                try {
                    audioTrack?.release()
                } catch (_: Throwable) {
                }
                trackPermits.release()
            }
        }
    }
}
