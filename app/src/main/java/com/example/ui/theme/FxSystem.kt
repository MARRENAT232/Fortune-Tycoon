package com.example.ui.theme

import android.app.ActivityManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.view.Choreographer
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/**
 * Три уровня качества эффектов (Apple Liquid Glass)
 */
enum class FxTier {
    PREMIUM,
    BALANCED,
    LITE
}

/**
 * Режим управления стражем FPS
 */
enum class FxGovernorMode {
    AUTO,
    MAX,
    BALANCED,
    LITE
}

/**
 * Токены движения Apple iOS (пружинные спецификации)
 */
object Motion {
    val snappy = spring<Float>(
        dampingRatio = 0.8f,
        stiffness = 500f
    )
    val smooth = spring<Float>(
        dampingRatio = 0.9f,
        stiffness = 300f
    )
    val bouncy = spring<Float>(
        dampingRatio = 0.6f,
        stiffness = 380f
    )

    fun <T> snappySpec() = spring<T>(dampingRatio = 0.8f, stiffness = 500f)
    fun <T> smoothSpec() = spring<T>(dampingRatio = 0.9f, stiffness = 300f)
    fun <T> bouncySpec() = spring<T>(dampingRatio = 0.6f, stiffness = 380f)
}

fun iosTabContentTransition(direction: Int): ContentTransform {
    val dir = if (direction >= 0) 1 else -1
    val slideSpec = spring<IntOffset>(dampingRatio = 0.86f, stiffness = 370f)
    val scaleSpec = spring<Float>(dampingRatio = 0.90f, stiffness = 360f)
    return (fadeIn(animationSpec = tween(durationMillis = 240)) +
        slideInHorizontally(animationSpec = slideSpec) { width -> dir * (width / 7) } +
        scaleIn(animationSpec = scaleSpec, initialScale = 0.965f))
        .togetherWith(
            fadeOut(animationSpec = tween(durationMillis = 175)) +
                slideOutHorizontally(animationSpec = slideSpec) { width -> -dir * (width / 10) } +
                scaleOut(animationSpec = scaleSpec, targetScale = 0.98f)
        )
}

/**
 * Токены Apple Liquid Glass с глобальным регулятором интенсивности
 */
object GlassTokens {
    var intensity by mutableFloatStateOf(0.85f)

    val thinBlur = 16.dp
    val regularBlur = 26.dp
    val thickBlur = 36.dp

    fun thinAlpha(): Float = 0.10f * intensity
    fun regularAlpha(): Float = 0.14f * intensity
    fun thickAlpha(): Float = (0.42f + 0.10f * intensity).coerceIn(0.40f, 0.58f)
}

/**
 * Страж производительности и FPS (FxGovernor)
 */
class FxGovernor(context: Context) {
    private val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    val initialTier: FxTier = run {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = am?.isLowRamDevice == true
        when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> FxTier.LITE
            isLowRam -> FxTier.BALANCED
            Build.VERSION.SDK_INT in 31..32 -> FxTier.BALANCED
            else -> FxTier.PREMIUM
        }
    }

    var currentTier by mutableStateOf(initialTier)
        private set

    var governorMode by mutableStateOf(FxGovernorMode.AUTO)
        private set

    var currentFps by mutableIntStateOf(60)
        private set

    val debuggable: Boolean get() = isDebuggable

    private var frameCount = 0
    private var jankFrameCount = 0
    private var lastFpsSampleTimeNs = 0L
    private var startTimeNs = 0L
    private var consecutiveJankWindows = 0
    private var consecutiveSmoothWindows = 0
    private var isMonitoring = false

    private val frameCallback = object : Choreographer.FrameCallback {
        private var prevFrameTimeNs = 0L

        override fun doFrame(frameTimeNanos: Long) {
            if (!isMonitoring) return

            if (startTimeNs == 0L) {
                startTimeNs = frameTimeNanos
                lastFpsSampleTimeNs = frameTimeNanos
                prevFrameTimeNs = frameTimeNanos
                Choreographer.getInstance().postFrameCallback(this)
                return
            }

            val frameDeltaNs = frameTimeNanos - prevFrameTimeNs
            prevFrameTimeNs = frameTimeNanos
            frameCount++

            // Считаем действительно длинные кадры (> 32мс)
            if (frameDeltaNs > 32_000_000L) {
                jankFrameCount++
            }

            // Окно анализа ~2.5 - 3.0 секунды
            val elapsedSinceSampleNs = frameTimeNanos - lastFpsSampleTimeNs
            if (elapsedSinceSampleNs >= 2_500_000_000L) {
                val fpsCalc = ((frameCount * 1_000_000_000.0) / elapsedSinceSampleNs).toInt().coerceIn(15, 120)
                currentFps = fpsCalc

                val timeSinceStartSec = (frameTimeNanos - startTimeNs) / 1_000_000_000.0
                if (timeSinceStartSec > 5.0 && governorMode == FxGovernorMode.AUTO) {
                    val jankRatio = if (frameCount > 0) jankFrameCount.toDouble() / frameCount else 0.0
                    if (jankRatio >= 0.35) {
                        consecutiveSmoothWindows = 0
                        consecutiveJankWindows++
                        if (consecutiveJankWindows >= 2) {
                            stepDownTier()
                            consecutiveJankWindows = 0
                        }
                    } else if (jankRatio <= 0.10) {
                        consecutiveJankWindows = 0
                        consecutiveSmoothWindows++
                        if (consecutiveSmoothWindows >= 2) {
                            stepUpTier()
                            consecutiveSmoothWindows = 0
                        }
                    } else {
                        consecutiveJankWindows = 0
                        consecutiveSmoothWindows = 0
                    }
                }

                frameCount = 0
                jankFrameCount = 0
                lastFpsSampleTimeNs = frameTimeNanos
            }

            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    fun startMonitoring() {
        if (!isMonitoring && isDebuggable) {
            isMonitoring = true
            Choreographer.getInstance().postFrameCallback(frameCallback)
        }
    }

    fun stopMonitoring() {
        if (isMonitoring) {
            isMonitoring = false
            Choreographer.getInstance().removeFrameCallback(frameCallback)
        }
    }

    private fun stepDownTier() {
        currentTier = when (currentTier) {
            FxTier.PREMIUM -> FxTier.BALANCED
            FxTier.BALANCED -> FxTier.LITE
            FxTier.LITE -> FxTier.LITE
        }
    }

    private fun stepUpTier() {
        currentTier = when (currentTier) {
            FxTier.LITE -> if (initialTier == FxTier.LITE) FxTier.LITE else FxTier.BALANCED
            FxTier.BALANCED -> if (initialTier == FxTier.PREMIUM) FxTier.PREMIUM else FxTier.BALANCED
            FxTier.PREMIUM -> FxTier.PREMIUM
        }
    }

    fun cycleDebugMode() {
        governorMode = when (governorMode) {
            FxGovernorMode.AUTO -> {
                currentTier = FxTier.PREMIUM
                FxGovernorMode.MAX
            }
            FxGovernorMode.MAX -> {
                currentTier = FxTier.BALANCED
                FxGovernorMode.BALANCED
            }
            FxGovernorMode.BALANCED -> {
                currentTier = FxTier.LITE
                FxGovernorMode.LITE
            }
            FxGovernorMode.LITE -> {
                currentTier = initialTier
                FxGovernorMode.AUTO
            }
        }
    }
}

val LocalFxTier = compositionLocalOf { FxTier.PREMIUM }
val LocalFxGovernor = compositionLocalOf<FxGovernor?> { null }
val LocalIsTabActive = compositionLocalOf { true }
