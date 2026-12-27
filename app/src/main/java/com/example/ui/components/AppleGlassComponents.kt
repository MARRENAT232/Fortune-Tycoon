package com.example.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.*
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Dynamic theme accent CompositionLocal:
 * Allows all liquid glass components, buttons, glows, and lenses to adapt to active epoch theme.
 */
val LocalThemeAccentColor = compositionLocalOf { Color(0xFF0A84FF) }
val LocalTopContentInsetDp = compositionLocalOf { 0.dp }

/**
 * Плавное исчезновение краёв прокручиваемого контента (без резкого обрыва).
 * Использует мягкую многоступенчатую маску DstIn, которая автоматически
 * включается только тогда, когда в соответствующую сторону можно прокручивать.
 */
fun Modifier.verticalScrollEdgeFade(
    scrollState: ScrollState,
    topFade: Dp = 20.dp,
    bottomFade: Dp = 30.dp
): Modifier = composed {
    val showTop by remember(scrollState) { derivedStateOf { scrollState.canScrollBackward } }
    val showBottom by remember(scrollState) { derivedStateOf { scrollState.canScrollForward } }
    verticalScrollEdgeFadeRaw(
        showTop = showTop,
        showBottom = showBottom,
        topFade = topFade,
        bottomFade = bottomFade
    )
}

fun Modifier.verticalScrollEdgeFade(
    listState: LazyListState,
    topFade: Dp = 20.dp,
    bottomFade: Dp = 30.dp
): Modifier = composed {
    val showTop by remember(listState) { derivedStateOf { listState.canScrollBackward } }
    val showBottom by remember(listState) { derivedStateOf { listState.canScrollForward } }
    verticalScrollEdgeFadeRaw(
        showTop = showTop,
        showBottom = showBottom,
        topFade = topFade,
        bottomFade = bottomFade
    )
}

private fun Modifier.verticalScrollEdgeFadeRaw(
    showTop: Boolean,
    showBottom: Boolean,
    topFade: Dp,
    bottomFade: Dp
): Modifier = composed {
    if (topFade <= 0.dp && bottomFade <= 0.dp) {
        return@composed this
    }
    val topStrength by animateFloatAsState(
        targetValue = if (showTop && topFade > 0.dp) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "v_fade_top"
    )
    val bottomStrength by animateFloatAsState(
        targetValue = if (showBottom && bottomFade > 0.dp) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "v_fade_bottom"
    )
    this
        .graphicsLayer {
            compositingStrategy = if (topStrength > 0.005f || bottomStrength > 0.005f) {
                CompositingStrategy.Offscreen
            } else {
                CompositingStrategy.Auto
            }
        }
        .drawWithContent {
            drawContent()
            if (topStrength > 0.005f || bottomStrength > 0.005f) {
                val h = size.height.coerceAtLeast(1f)
                val topEnd = (topFade.toPx() / h).coerceIn(0.01f, 0.40f)
                val topMid1 = topEnd * 0.34f
                val topMid2 = topEnd * 0.68f
                val botStart = (1f - (bottomFade.toPx() / h)).coerceIn(0.60f, 0.99f)
                val botSpan = 1f - botStart
                val botMid1 = botStart + botSpan * 0.32f
                val botMid2 = botStart + botSpan * 0.66f
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 1f - topStrength),
                        topMid1 to Color.Black.copy(alpha = 1f - 0.72f * topStrength),
                        topMid2 to Color.Black.copy(alpha = 1f - 0.30f * topStrength),
                        topEnd to Color.Black,
                        botStart to Color.Black,
                        botMid1 to Color.Black.copy(alpha = 1f - 0.30f * bottomStrength),
                        botMid2 to Color.Black.copy(alpha = 1f - 0.72f * bottomStrength),
                        1.0f to Color.Black.copy(alpha = 1f - bottomStrength)
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
        }
}

fun Modifier.horizontalScrollEdgeFade(
    scrollState: ScrollState,
    startFade: Dp = 18.dp,
    endFade: Dp = 18.dp
): Modifier = composed {
    val showStart by remember(scrollState) { derivedStateOf { scrollState.canScrollBackward } }
    val showEnd by remember(scrollState) { derivedStateOf { scrollState.canScrollForward } }
    horizontalScrollEdgeFadeRaw(
        showStart = showStart,
        showEnd = showEnd,
        startFade = startFade,
        endFade = endFade
    )
}

fun Modifier.horizontalScrollEdgeFade(
    listState: LazyListState,
    startFade: Dp = 18.dp,
    endFade: Dp = 18.dp
): Modifier = composed {
    val showStart by remember(listState) { derivedStateOf { listState.canScrollBackward } }
    val showEnd by remember(listState) { derivedStateOf { listState.canScrollForward } }
    horizontalScrollEdgeFadeRaw(
        showStart = showStart,
        showEnd = showEnd,
        startFade = startFade,
        endFade = endFade
    )
}

private fun Modifier.horizontalScrollEdgeFadeRaw(
    showStart: Boolean,
    showEnd: Boolean,
    startFade: Dp,
    endFade: Dp
): Modifier = composed {
    val startStrength by animateFloatAsState(
        targetValue = if (showStart) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "h_fade_start"
    )
    val endStrength by animateFloatAsState(
        targetValue = if (showEnd) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "h_fade_end"
    )
    this
        .graphicsLayer {
            compositingStrategy = if (startStrength > 0.005f || endStrength > 0.005f) {
                CompositingStrategy.Offscreen
            } else {
                CompositingStrategy.Auto
            }
        }
        .drawWithContent {
            drawContent()
            if (startStrength > 0.005f || endStrength > 0.005f) {
                val w = size.width.coerceAtLeast(1f)
                val startEnd = (startFade.toPx() / w).coerceIn(0.01f, 0.36f)
                val startMid = startEnd * 0.50f
                val endStart = (1f - (endFade.toPx() / w)).coerceIn(0.64f, 0.99f)
                val endMid = endStart + (1f - endStart) * 0.50f
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Black.copy(alpha = 1f - startStrength),
                        startMid to Color.Black.copy(alpha = 1f - 0.48f * startStrength),
                        startEnd to Color.Black,
                        endStart to Color.Black,
                        endMid to Color.Black.copy(alpha = 1f - 0.48f * endStrength),
                        1.0f to Color.Black.copy(alpha = 1f - endStrength)
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
        }
}

/**
 * Настоящее размытие фона на уровне слоя (Android 12+ / API 31+)
 */
fun Modifier.realBackdropBlur(
    radiusDp: Dp,
    tier: FxTier = FxTier.PREMIUM,
    allowOnLite: Boolean = false
): Modifier = composed {
    val tierScale = when {
        tier == FxTier.PREMIUM -> 1f
        tier == FxTier.BALANCED -> 0.78f
        allowOnLite -> 0.48f
        else -> 0f
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && tierScale > 0f && radiusDp > 0.dp) {
        val density = LocalDensity.current
        val radiusPxInt = with(density) { (radiusDp * tierScale).toPx() }.roundToInt()
        val cachedEffect = remember(radiusPxInt) {
            if (radiusPxInt >= 1) {
                android.graphics.RenderEffect.createBlurEffect(
                    radiusPxInt.toFloat(),
                    radiusPxInt.toFloat(),
                    android.graphics.Shader.TileMode.MIRROR
                ).asComposeRenderEffect()
            } else {
                null
            }
        }
        if (cachedEffect != null) {
            this.graphicsLayer {
                renderEffect = cachedEffect
            }
        } else {
            this
        }
    } else {
        this
    }
}

/**
 * Состояние реального регионального размытия под плавающим стеклом (док, шапка, карточки).
 */
@Stable
class BackdropBlurState(
    val contentLayer: GraphicsLayer,
    val tier: FxTier
) {
    var sourceOriginInWindow by mutableStateOf(Offset.Zero)
    var blurTick by mutableIntStateOf(0)
    internal var pulseEpoch by mutableIntStateOf(0)
    internal var pulseDeadlineNanos by mutableLongStateOf(0L)
    internal var isPulsing = false
    private var lastNotifyNanos = 0L

    fun notifyContentChanged() {
        blurTick++
    }

    fun notifyScrollChanged() {
        val now = System.nanoTime()
        if (now - lastNotifyNanos >= 33_000_000L) {
            lastNotifyNanos = now
            blurTick++
        }
    }

    fun pulseRefresh(durationMs: Long = 280L) {
        val targetDeadline = System.nanoTime() + durationMs.coerceAtMost(320L) * 1_000_000L
        if (targetDeadline > pulseDeadlineNanos) {
            pulseDeadlineNanos = targetDeadline
        }
        if (!isPulsing) {
            pulseEpoch++
        }
    }
}

@Composable
fun rememberBackdropBlurState(tier: FxTier = LocalFxTier.current): BackdropBlurState {
    val contentLayer = rememberGraphicsLayer()
    val state = remember(contentLayer, tier) {
        BackdropBlurState(contentLayer, tier)
    }
    LaunchedEffect(state, state.pulseEpoch) {
        if (state.pulseDeadlineNanos > System.nanoTime()) {
            state.isPulsing = true
            try {
                var lastTickNs = 0L
                while (System.nanoTime() < state.pulseDeadlineNanos) {
                    val now = System.nanoTime()
                    if (now - lastTickNs >= 28_000_000L) {
                        lastTickNs = now
                        state.notifyContentChanged()
                    }
                    withFrameNanos { }
                }
                state.notifyContentChanged()
            } finally {
                state.isPulsing = false
            }
        }
    }
    return state
}

fun Modifier.backdropBlurSource(
    blurState: BackdropBlurState?,
    @Suppress("UNUSED_PARAMETER") blurRadius: Dp = GlassTokens.regularBlur
): Modifier = composed {
    if (blurState == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return@composed this
    }
    val scrollNotifier = remember(blurState) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (consumed != Offset.Zero) {
                    blurState.notifyScrollChanged()
                }
                return Offset.Zero
            }
        }
    }

    this
        .nestedScroll(scrollNotifier)
        .pointerInput(blurState) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                    if (event.changes.any { !it.pressed && it.previousPressed }) {
                        blurState.pulseRefresh(560L)
                    }
                }
            }
        }
        .onGloballyPositioned { coords ->
            blurState.sourceOriginInWindow = coords.positionInWindow()
        }
        .drawWithContent {
            @Suppress("UNUSED_EXPRESSION")
            blurState.blurTick
            blurState.contentLayer.record {
                this@drawWithContent.drawContent()
            }
            drawLayer(blurState.contentLayer)
        }
}

/**
 * Реальный слой матового размытия «жидкого стекла» (iOS Frosted Liquid Glass).
 * Использует прямой GPU RenderEffect на выделенном Compose-слое, чтобы размытый фон
 * гарантированно отображался и обновлялся при скролле, свайпах и переходах.
 */
@Composable
fun FrostedBackdropLayer(
    blurState: BackdropBlurState?,
    modifier: Modifier = Modifier,
    blurRadius: Dp = GlassTokens.thickBlur,
    shape: Shape = RectangleShape,
    tintBrush: Brush? = null,
    tintColor: Color = Color(0x9010172B),
    frostOverlayBrush: Brush? = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.04f),
            Color.White.copy(alpha = 0.06f)
        )
    ),
    fallbackBrush: Brush? = null,
    fallbackColor: Color = Color(0xE612182A)
) {
    val canBlur = blurState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    if (canBlur && blurState != null) {
        val density = LocalDensity.current
        val tierScale = when (blurState.tier) {
            FxTier.PREMIUM -> 1f
            FxTier.BALANCED -> 0.88f
            FxTier.LITE -> 0.72f
        }
        val radiusPxInt = with(density) { (blurRadius * tierScale).toPx() }.roundToInt()
        val blurEffect = remember(radiusPxInt) {
            if (radiusPxInt >= 1) {
                android.graphics.RenderEffect.createBlurEffect(
                    radiusPxInt.toFloat(),
                    radiusPxInt.toFloat(),
                    android.graphics.Shader.TileMode.MIRROR
                ).asComposeRenderEffect()
            } else {
                null
            }
        }
        var targetOriginInWindow by remember { mutableStateOf(Offset.Zero) }

        Box(modifier = modifier.clip(shape)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        targetOriginInWindow = coords.positionInWindow()
                    }
                    .graphicsLayer {
                        clip = true
                        if (blurEffect != null) {
                            renderEffect = blurEffect
                        }
                    }
                    .drawBehind {
                        @Suppress("UNUSED_EXPRESSION")
                        blurState.blurTick
                        val layerSize = blurState.contentLayer.size
                        if (layerSize.width > 0 && layerSize.height > 0) {
                            val dx = targetOriginInWindow.x - blurState.sourceOriginInWindow.x
                            val dy = targetOriginInWindow.y - blurState.sourceOriginInWindow.y
                            clipRect {
                                translate(left = -dx, top = -dy) {
                                    drawLayer(blurState.contentLayer)
                                }
                            }
                        }
                    }
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (tintBrush != null) Modifier.background(tintBrush)
                        else Modifier.background(tintColor)
                    )
            )
            if (frostOverlayBrush != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(frostOverlayBrush)
                )
            }
        }
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .then(
                    when {
                        fallbackBrush != null -> Modifier.background(fallbackBrush)
                        tintBrush != null -> Modifier.background(tintBrush)
                        else -> Modifier.background(fallbackColor)
                    }
                )
        )
    }
}

fun Modifier.frostedGlassBackdrop(
    blurState: BackdropBlurState?,
    shape: Shape = RectangleShape,
    tintBrush: Brush? = null,
    tintColor: Color = Color(0x8C0C1222),
    fallbackBrush: Brush? = null,
    fallbackColor: Color = Color(0xE0121626)
): Modifier = composed {
    val canBlur = blurState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    if (canBlur && blurState != null) {
        val density = LocalDensity.current
        val tierScale = when (blurState.tier) {
            FxTier.PREMIUM -> 1f
            FxTier.BALANCED -> 0.85f
            FxTier.LITE -> 0.70f
        }
        val radiusPx = with(density) { (GlassTokens.regularBlur * tierScale).toPx() }
        val blurEffect = remember(radiusPx) {
            if (radiusPx >= 1f) {
                android.graphics.RenderEffect.createBlurEffect(
                    radiusPx,
                    radiusPx,
                    android.graphics.Shader.TileMode.MIRROR
                ).asComposeRenderEffect()
            } else {
                null
            }
        }
        val backdropLayer = rememberGraphicsLayer()
        var targetOriginInWindow by remember { mutableStateOf(Offset.Zero) }
        this
            .clip(shape)
            .onGloballyPositioned { coords ->
                targetOriginInWindow = coords.positionInWindow()
            }
            .drawWithContent {
                @Suppress("UNUSED_EXPRESSION")
                blurState.blurTick
                val layerSize = blurState.contentLayer.size
                if (layerSize.width > 0 && layerSize.height > 0 && size.width >= 1f && size.height >= 1f) {
                    val dx = targetOriginInWindow.x - blurState.sourceOriginInWindow.x
                    val dy = targetOriginInWindow.y - blurState.sourceOriginInWindow.y
                    backdropLayer.renderEffect = blurEffect
                    backdropLayer.record {
                        clipRect {
                            translate(left = -dx, top = -dy) {
                                drawLayer(blurState.contentLayer)
                            }
                        }
                    }
                    drawLayer(backdropLayer)
                }
                if (tintBrush != null) {
                    drawRect(brush = tintBrush)
                } else {
                    drawRect(color = tintColor)
                }
                drawContent()
            }
    } else {
        this
            .clip(shape)
            .then(
                when {
                    fallbackBrush != null -> Modifier.background(fallbackBrush)
                    tintBrush != null -> Modifier.background(tintBrush)
                    else -> Modifier.background(fallbackColor)
                }
            )
    }
}

fun Color.lighten(fraction: Float = 0.15f): Color {
    val r = (red + (1f - red) * fraction).coerceIn(0f, 1f)
    val g = (green + (1f - green) * fraction).coerceIn(0f, 1f)
    val b = (blue + (1f - blue) * fraction).coerceIn(0f, 1f)
    return Color(r, g, b, alpha)
}

fun Color.darken(fraction: Float = 0.18f): Color {
    val r = (red * (1f - fraction)).coerceIn(0f, 1f)
    val g = (green * (1f - fraction)).coerceIn(0f, 1f)
    val b = (blue * (1f - fraction)).coerceIn(0f, 1f)
    return Color(r, g, b, alpha)
}

fun Color.blendWithWhite(fraction: Float = 0.35f): Color {
    val r = (red * (1f - fraction) + 1f * fraction).coerceIn(0f, 1f)
    val g = (green * (1f - fraction) + 1f * fraction).coerceIn(0f, 1f)
    val b = (blue * (1f - fraction) + 1f * fraction).coerceIn(0f, 1f)
    return Color(r, g, b, alpha)
}

fun Color.blendWith(other: Color, fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    val r = red * (1f - f) + other.red * f
    val g = green * (1f - f) + other.green * f
    val b = blue * (1f - f) + other.blue * f
    return Color(r.coerceIn(0f, 1f), g.coerceIn(0f, 1f), b.coerceIn(0f, 1f), alpha)
}

fun getDynamicOnButtonTextColor(accent: Color): Color {
    val lum = accent.luminance()
    return if (lum > 0.38f) Color(0xFF080C14) else Color.White
}

/**
 * Единый модификатор «жидкого нажатия» (liquidPress):
 * Scale до .95 с каплевидным сжатием, радиальный тактильный блик под пальцем,
 * пружинный возврат с перелётом, тактильный отклик HapticFeedback.
 */
fun Modifier.liquidPress(
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    shape: Shape = CircleShape
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isPressed) {
        if (isPressed && enabled) {
            try {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } catch (_: Exception) {}
        }
    }

    val scaleX by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1.025f else 1f,
        animationSpec = Motion.bouncySpec(),
        label = "liquid_scale_x"
    )
    val scaleY by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.945f else 1f,
        animationSpec = Motion.bouncySpec(),
        label = "liquid_scale_y"
    )
    val glareAlpha by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.35f else 0f,
        animationSpec = tween(if (isPressed) 100 else 350),
        label = "liquid_glare"
    )

    this
        .graphicsLayer {
            this.scaleX = scaleX
            this.scaleY = scaleY
        }
        .clip(shape)
        .drawBehind {
            if (glareAlpha > 0.01f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = glareAlpha),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.maxDimension * 0.75f
                    )
                )
            }
        }
        .then(
            if (onClick != null && enabled) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = Color.White),
                    onClick = onClick
                )
            } else Modifier
        )
}

/**
 * Apple Liquid Glass Density Level.
 * Allows instant tuning of glass opacity and refraction intensity.
 */
enum class GlassStyle {
    Clear,    // Ultra-clean crystal transparency (6-12% white)
    Standard, // Balanced HUD and card glass (12-20% white)
    Strong,   // Elevated sheets and modals (18-28% white)
    Tinted    // Accent Gold liquid refraction
}

/**
 * Ambient Luminous Backdrop (Apple WWDC / iOS 27 Liquid Glass Wave Layer).
 * 
 * Provides soft, organic, low-saturation radial light curves beneath transparent
 * liquid glass (inspired by Reference 3). Gives the glass pure ambient light to
 * refract and glow against, without obscuring game elements.
 */
/**
 * Helper to strip emojis from UI labels without altering business keys or logic.
 */
fun stripEmojis(text: String): String {
    return text.replace(Regex("[\\p{So}\\p{Sk}\\p{Sm}\\p{Cs}\\p{Extended_Pictographic}\uD83C-\uDBFF\uDC00-\uDFFF]+"), "").trim()
}

/**
 * Ambient Luminous Backdrop (Apple Liquid Glass Wave Layer).
 * 
 * 1 фиксированный слой: вертикальный градиент #060B16 → #0A1224 и поверх 3 мягких
 * radial-gradient пятна #0A84FF с прозрачностью 16–26% (сверху слева, справа по центру,
 * снизу слева) плюс одно очень слабое (8–10%) бирюзовое #64D2FF.
 */
@Composable
fun AppleLiquidGlassBackground(
    modifier: Modifier = Modifier,
    accentColor: Color = LocalThemeAccentColor.current,
    content: @Composable BoxScope.() -> Unit
) {
    val tier = LocalFxTier.current
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "bg_accent"
    )

    val baseStart = remember(animatedAccent) { Color(0xFF04060A).blendWith(animatedAccent, 0.04f) }
    val baseEnd = remember(animatedAccent) { Color(0xFF070A12).blendWith(animatedAccent, 0.06f) }

    // Lissajous aurora motion read strictly in draw phase (zero recomposition / Brush reallocation per frame!)
    val phase1State: State<Float> = if (tier != FxTier.LITE) {
        val infiniteTransition = rememberInfiniteTransition(label = "aurora_transition")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(22000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aurora_phase1"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val phase2State: State<Float> = if (tier == FxTier.PREMIUM) {
        val infiniteTransition = rememberInfiniteTransition(label = "aurora_transition_p2")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(29000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aurora_phase2"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val cyanAccent = remember(animatedAccent) { animatedAccent.blendWith(CrystalTeal, 0.35f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(baseStart, baseEnd)))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .realBackdropBlur(34.dp, tier, allowOnLite = true)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val maxDim = kotlin.math.max(w, h).coerceAtLeast(1f)
                    val r1 = maxDim * 0.85f
                    val r2 = maxDim * 0.85f
                    val r3 = maxDim * 0.90f
                    val r4 = maxDim * 0.78f
                    val brush1 = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to animatedAccent.copy(alpha = 0.15f),
                            0.35f to animatedAccent.copy(alpha = 0.08f),
                            0.68f to animatedAccent.copy(alpha = 0.025f),
                            1.0f to Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = r1
                    )
                    val brush2 = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to cyanAccent.copy(alpha = 0.13f),
                            0.36f to cyanAccent.copy(alpha = 0.065f),
                            0.68f to cyanAccent.copy(alpha = 0.02f),
                            1.0f to Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = r2
                    )
                    val brush3 = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to animatedAccent.copy(alpha = 0.13f),
                            0.36f to animatedAccent.copy(alpha = 0.065f),
                            0.68f to animatedAccent.copy(alpha = 0.02f),
                            1.0f to Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = r3
                    )
                    val brush4 = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to cyanAccent.copy(alpha = 0.09f),
                            0.48f to cyanAccent.copy(alpha = 0.035f),
                            1.0f to Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = r4
                    )

                    onDrawBehind {
                        val p1 = phase1State.value
                        val p2 = phase2State.value
                        val driftX1 = if (tier != FxTier.LITE) kotlin.math.cos(p1) * w * 0.045f else 0f
                        val driftY1 = if (tier != FxTier.LITE) kotlin.math.sin(p1) * h * 0.035f else 0f

                        val driftX2 = if (tier == FxTier.PREMIUM) kotlin.math.sin(p2) * w * 0.05f else 0f
                        val driftY2 = if (tier == FxTier.PREMIUM) kotlin.math.cos(p2) * h * 0.04f else 0f

                        translate(left = w * 0.25f + driftX1, top = h * 0.12f + driftY1) {
                            drawCircle(brush = brush1, radius = r1, center = Offset.Zero)
                        }
                        translate(left = w * 0.88f - driftX2, top = h * 0.48f + driftY2) {
                            drawCircle(brush = brush2, radius = r2, center = Offset.Zero)
                        }
                        translate(left = w * 0.12f + driftX2 * 0.6f, top = h * 0.85f - driftY1 * 0.7f) {
                            drawCircle(brush = brush3, radius = r3, center = Offset.Zero)
                        }
                        translate(left = w * 0.65f - driftX1 * 0.5f, top = h * 0.26f + driftY2 * 0.5f) {
                            drawCircle(brush = brush4, radius = r4, center = Offset.Zero)
                        }
                    }
                }
        )
        content()
    }
}

/**
 * Data class for sub-navigation tabs.
 */
data class SubtabItem<T>(
    val key: T,
    val title: String,
    val icon: ImageVector? = null
)

/**
 * Premium Apple Liquid Glass Card container (iOS 27 aesthetic).
 * 
 * «Лёгкое стекло»:
 * Заливка: linear-gradient(160deg, rgba(255,255,255,.10), rgba(255,255,255,.04))
 * Ободок: 1px градиентом (AppleLiquidGlassBorder)
 * Блик: inset 0 1px 0 rgba(255,255,255,.22)
 * Радиусы: карточки 24–28dp, вложенные блоки 16–20dp.
 */
@Composable
fun AppleGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    borderBrush: Brush = AppleLiquidGlassBorder,
    borderColor: Color? = null,
    border: BorderStroke? = null,
    borderWidth: Dp = 1.dp,
    style: GlassStyle = GlassStyle.Standard,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    animateSpecular: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tier = LocalFxTier.current
    val isTabActive = LocalIsTabActive.current
    val isInteractive = onClick != null
    val interactionSource = if (isInteractive) remember { MutableInteractionSource() } else null
    val isPressed = if (interactionSource != null) interactionSource.collectIsPressedAsState().value else false
    var touchPos by remember { mutableStateOf(Offset.Zero) }

    val animatedScale = if (isInteractive) {
        animateFloatAsState(
            targetValue = if (isPressed) 0.968f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "glass_card_scale"
        ).value
    } else 1f
    val pressGlow = if (isInteractive) {
        animateFloatAsState(
            targetValue = if (isPressed) 1f else 0f,
            animationSpec = tween(durationMillis = if (isPressed) 110 else 280),
            label = "glass_card_press_glow"
        ).value
    } else 0f
    val animatedBorderColor = if (borderColor != null) {
        animateColorAsState(
            targetValue = borderColor,
            animationSpec = tween(durationMillis = 260),
            label = "glass_card_border_color"
        ).value
    } else Color.Transparent

    val sheenProgress = if (animateSpecular && tier != FxTier.LITE && isTabActive) {
        val infiniteTransition = rememberInfiniteTransition(label = "card_specular_sheen")
        infiniteTransition.animateFloat(
            initialValue = -0.4f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "card_sheen_progress"
        ).value
    } else {
        -1f
    }

    val effectiveBorderBrush = when {
        border != null -> border.brush
        borderColor != null -> androidx.compose.ui.graphics.SolidColor(animatedBorderColor)
        else -> borderBrush
    }
    val effectiveBorderWidth = border?.width ?: borderWidth

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
            }
            .clip(shape)
            .border(effectiveBorderWidth, effectiveBorderBrush, shape)
            .then(
                if (onClick != null && interactionSource != null) {
                    Modifier
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = { offset ->
                                    touchPos = offset
                                    tryAwaitRelease()
                                }
                            )
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(color = Color.White),
                            onClick = onClick
                        )
                } else Modifier
            ),
        shape = shape,
        color = Color(0x3310162A),
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.10f),
                            Color.White.copy(alpha = 0.04f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                    )
                )
                .drawBehind {
                    // Блик inset 0 1px 0 rgba(255,255,255,.24 -> .40 при нажатии)
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.28f + pressGlow * 0.16f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(size.width * 0.08f, 0.7f),
                        end = Offset(size.width * 0.92f, 0.7f),
                        strokeWidth = 1.1f + pressGlow * 0.6f
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.09f + pressGlow * 0.06f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(size.width * 0.14f, size.height - 0.8f),
                        end = Offset(size.width * 0.86f, size.height - 0.8f),
                        strokeWidth = 0.9f
                    )
                    if (pressGlow > 0.01f) {
                        val centerOffset = if (touchPos != Offset.Zero) touchPos else center
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.16f * pressGlow),
                                    Color.Transparent
                                ),
                                center = centerOffset,
                                radius = size.maxDimension * 0.65f
                            )
                        )
                    }
                    if (sheenProgress in -0.35f..1.35f) {
                        val xCenter = size.width * sheenProgress
                        val bandWidth = (size.width * 0.42f).coerceAtLeast(1f)
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.055f),
                                    Color.Transparent
                                ),
                                start = Offset(xCenter - bandWidth, 0f),
                                end = Offset(xCenter + bandWidth, size.height)
                            )
                        )
                    }
                }
                .padding(contentPadding)
        ) {
            Column {
                content()
            }
        }
    }
}

/**
 * «Ниша» — всё, что раньше было чисто чёрным внутри карточек:
 * заливка rgba(3,8,20,.32), ободок 1px rgba(255,255,255,.06), углубление в стекле.
 */
@Composable
fun AppleGlassNiche(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    borderWidth: Dp = 1.dp,
    borderColor: Color = GlassNicheBorder,
    backgroundColor: Color = GlassNicheBackground,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .border(borderWidth, borderColor, shape)
            .drawBehind {
                // Внутреннее мягкое затемнение сверху для ощущения ниши
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.40f
                    )
                )
            }
            .padding(contentPadding)
    ) {
        content()
    }
}

/**
 * Основная кнопка Apple Liquid Glass:
 * Капсула, linear-gradient(180deg, #2F95FF, #0A6FE8), текст белый 600, блик сверху.
 */
@Composable
fun ApplePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    destructive: Boolean = false,
    fontSize: androidx.compose.ui.unit.TextUnit = 14.sp,
    minHeight: androidx.compose.ui.unit.Dp = 44.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
) {
    val themeAccent = LocalThemeAccentColor.current
    val targetTop = when {
        !enabled -> White08
        destructive -> Color(0xFFFF453A)
        else -> themeAccent.lighten(0.12f)
    }
    val targetBottom = when {
        !enabled -> White08
        destructive -> Color(0xFFD32F2F)
        else -> themeAccent.darken(0.35f)
    }
    val targetText = when {
        !enabled -> Text35
        destructive -> Color.White
        else -> getDynamicOnButtonTextColor(themeAccent)
    }

    val topColor by animateColorAsState(targetTop, tween(220), label = "primary_btn_top")
    val bottomColor by animateColorAsState(targetBottom, tween(220), label = "primary_btn_bottom")
    val textColor by animateColorAsState(targetText, tween(200), label = "primary_btn_text")
    val enabledAlpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0f,
        animationSpec = tween(220),
        label = "primary_btn_enabled_alpha"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .liquidPress(onClick = onClick, enabled = enabled, shape = CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.45f * enabledAlpha),
                        Color.White.copy(alpha = 0.12f * enabledAlpha)
                    )
                ),
                CircleShape
            )
            .drawBehind {
                if (enabledAlpha > 0.01f) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.42f * enabledAlpha),
                        start = Offset(0f, 1f),
                        end = Offset(size.width, 1f),
                        strokeWidth = 1.5f
                    )
                }
            }
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            icon?.let { ic ->
                Icon(
                    imageVector = ic,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = text,
                color = textColor,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Вторичная кнопка: «лёгкое стекло», текст белый 85%
 */
@Composable
fun AppleSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fontSize: androidx.compose.ui.unit.TextUnit = 14.sp,
    minHeight: androidx.compose.ui.unit.Dp = 44.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
) {
    val bgColor by animateColorAsState(
        targetValue = if (enabled) Color(0x1F22283C) else White08,
        animationSpec = tween(220),
        label = "sec_btn_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (enabled) Color.White.copy(alpha = 0.90f) else Text35,
        animationSpec = tween(200),
        label = "sec_btn_text"
    )
    val borderAlpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0f,
        animationSpec = tween(220),
        label = "sec_btn_border"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .liquidPress(onClick = onClick, enabled = enabled, shape = CircleShape)
            .clip(CircleShape)
            .background(bgColor)
            .border(
                BorderStroke(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.28f * borderAlpha),
                            Color.White.copy(alpha = 0.08f * borderAlpha)
                        )
                    )
                ),
                CircleShape
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSize,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Сегментный переключатель / Фильтр в стиле «лёгкого стекла» со скользящей стеклянной линзой.
 */
@Composable
fun <T> AppleSubtabRail(
    items: List<Pair<T, String>>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    icons: Map<T, ImageVector> = emptyMap()
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val themeAccent = LocalThemeAccentColor.current
    val selectedIndex = items.indexOfFirst { it.first == selectedItem }.coerceAtLeast(0)
    val tabPositions = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    var viewportWidthPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(selectedIndex, viewportWidthPx, scrollState.maxValue, tabPositions.size) {
        val pos = tabPositions[selectedIndex]
        if (pos != null && viewportWidthPx > 0) {
            val target = (pos.first + pos.second / 2f - viewportWidthPx / 2f)
                .toInt()
                .coerceIn(0, scrollState.maxValue)
            scrollState.animateScrollTo(
                value = target,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 340f)
            )
        } else if (scrollState.maxValue > 0 && items.size > 1) {
            val target = (scrollState.maxValue * selectedIndex) / (items.size - 1)
            scrollState.animateScrollTo(target)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0x28101426))
            .border(1.dp, AppleLiquidGlassBorder, CircleShape)
    ) {
        val count = items.size.coerceAtLeast(1)
        val fitAllEqual = count <= 4 && maxWidth >= 280.dp
        val itemMinWidth = if (count <= 3) {
            ((maxWidth - 10.dp - (count - 1).dp * 2f) / count).coerceAtLeast(70.dp)
        } else if (fitAllEqual) {
            ((maxWidth - 14.dp) / count).coerceAtLeast(72.dp)
        } else {
            76.dp
        }

        val animatedLensIndex by animateFloatAsState(
            targetValue = selectedIndex.toFloat(),
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
            label = "subtab_lens_index"
        )

        val selectedBounds = tabPositions[selectedIndex]
        val lensAnimX = remember { Animatable(0f) }
        val lensAnimW = remember { Animatable(0f) }
        var hasSnappedInitialLens by remember { mutableStateOf(false) }
        LaunchedEffect(selectedBounds) {
            val bounds = selectedBounds ?: return@LaunchedEffect
            if (!hasSnappedInitialLens) {
                lensAnimX.snapTo(bounds.first)
                lensAnimW.snapTo(bounds.second)
                hasSnappedInitialLens = true
            } else {
                coroutineScope {
                    launch {
                        lensAnimX.animateTo(
                            targetValue = bounds.first,
                            animationSpec = spring(dampingRatio = 0.80f, stiffness = 380f)
                        )
                    }
                    launch {
                        lensAnimW.animateTo(
                            targetValue = bounds.second,
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp)
                .onGloballyPositioned { viewportWidthPx = it.size.width }
                .then(
                    if (fitAllEqual) Modifier
                    else Modifier
                        .horizontalScrollEdgeFade(scrollState, startFade = 18.dp, endFade = 18.dp)
                        .horizontalScroll(scrollState)
                )
        ) {
            if (fitAllEqual && items.isNotEmpty()) {
                val containerWidthPx = with(density) { (this@BoxWithConstraints.maxWidth - 6.dp).toPx().coerceAtLeast(1f) }
                val spacingPx = with(density) { 2.dp.toPx() }
                val slotWidthPx = ((containerWidthPx - spacingPx * (count - 1)) / count).coerceAtLeast(1f)
                val slotWidthDp = with(density) { slotWidthPx.toDp() }
                val velocityStretch = 1f + (kotlin.math.abs(animatedLensIndex - selectedIndex) * 0.14f).coerceAtMost(0.18f)

                Box(
                    modifier = Modifier.matchParentSize()
                ) {
                    Box(
                        modifier = Modifier
                            .width(slotWidthDp)
                            .fillMaxHeight()
                            .graphicsLayer {
                                translationX = animatedLensIndex * (slotWidthPx + spacingPx)
                                scaleX = velocityStretch
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.14f),
                                        themeAccent.copy(alpha = 0.34f),
                                        themeAccent.copy(alpha = 0.20f)
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.58f),
                                        themeAccent.lighten(0.28f).copy(alpha = 0.52f),
                                        themeAccent.copy(alpha = 0.28f)
                                    )
                                ),
                                CircleShape
                            )
                            .drawBehind {
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent)
                                    ),
                                    start = Offset(size.width * 0.14f, 1.2f),
                                    end = Offset(size.width * 0.86f, 1.2f),
                                    strokeWidth = 1.2f
                                )
                            }
                    )
                }
            } else if (!fitAllEqual && lensAnimW.value > 1f) {
                val lensWidthDp = with(density) { lensAnimW.value.toDp() }
                val diffPx = kotlin.math.abs(lensAnimX.value - (selectedBounds?.first ?: lensAnimX.value))
                val velocityStretch = 1f + (diffPx / 240f).coerceAtMost(0.12f)
                Box(
                    modifier = Modifier.matchParentSize()
                ) {
                    Box(
                        modifier = Modifier
                            .width(lensWidthDp)
                            .fillMaxHeight()
                            .graphicsLayer {
                                translationX = lensAnimX.value
                                scaleX = velocityStretch
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.14f),
                                        themeAccent.copy(alpha = 0.34f),
                                        themeAccent.copy(alpha = 0.20f)
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.58f),
                                        themeAccent.lighten(0.28f).copy(alpha = 0.52f),
                                        themeAccent.copy(alpha = 0.28f)
                                    )
                                ),
                                CircleShape
                            )
                            .drawBehind {
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent)
                                    ),
                                    start = Offset(size.width * 0.14f, 1.2f),
                                    end = Offset(size.width * 0.86f, 1.2f),
                                    strokeWidth = 1.2f
                                )
                            }
                    )
                }
            }

            Row(
                modifier = if (fitAllEqual) Modifier.fillMaxWidth() else Modifier,
                horizontalArrangement = Arrangement.spacedBy(if (fitAllEqual) 2.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, (itemKey, rawLabel) ->
                    val label = stripEmojis(rawLabel)
                    val isSelected = selectedItem == itemKey
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (isPressed) 0.94f else if (isSelected) 1.0f else 0.98f,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                        label = "subtab_scale"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) Color.White else Text60,
                        animationSpec = tween(180),
                        label = "subtab_content_color"
                    )

                    Box(
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                tabPositions[index] = coords.positionInParent().x to coords.size.width.toFloat()
                            }
                            .then(
                                if (fitAllEqual) Modifier.weight(1f)
                                else Modifier.widthIn(min = itemMinWidth)
                            )
                            .minimumInteractiveComponentSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(color = Color.White)
                            ) {
                                onItemSelected(itemKey)
                            }
                            .padding(
                                horizontal = if (fitAllEqual && count >= 4) 5.dp else 12.dp,
                                vertical = 9.dp
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (fitAllEqual && count >= 4) 3.dp else 5.dp)
                        ) {
                            icons[itemKey]?.let { ic ->
                                Icon(
                                    imageVector = ic,
                                    contentDescription = label,
                                    tint = contentColor,
                                    modifier = Modifier.size(if (fitAllEqual && count >= 4) 12.dp else 14.dp)
                                )
                            }
                            Text(
                                text = label,
                                color = contentColor,
                                fontSize = if (fitAllEqual && count >= 4) 10.5.sp else 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun <T> AppleSubtabRail(
    items: List<SubtabItem<T>>,
    selectedId: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    AppleSubtabRail(
        items = items.map { it.key to it.title },
        selectedItem = selectedId,
        onItemSelected = onSelect,
        modifier = modifier,
        icons = items.mapNotNull { item -> item.icon?.let { item.key to it } }.toMap()
    )
}

/**
 * Горизонтальный свайп для переключения вложенных вкладок (подразделов).
 * На крайних подвкладках жест НЕ перехватывается, чтобы плавно передать свайп
 * на переключение главных нижних вкладок в MainScreenContainer.
 */
fun <T> Modifier.subtabSwipeNavigation(
    tabs: List<T>,
    selectedTab: T,
    onSelectTab: (T) -> Unit,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled || tabs.size <= 1) return@composed this

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 56.dp.toPx() }
    val dragStartSlopPx = with(density) { 10.dp.toPx() }
    val maxResistancePx = with(density) { 42.dp.toPx() }
    val latestTabs by rememberUpdatedState(tabs)
    val latestSelected by rememberUpdatedState(selectedTab)
    val latestOnSelect by rememberUpdatedState(onSelectTab)
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 430f),
        label = "subtab_swipe_offset"
    )

    this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val downEvent = awaitPointerEvent(PointerEventPass.Main)
                    val down = downEvent.changes.firstOrNull { it.pressed && !it.previousPressed }
                        ?: continue
                    if (down.isConsumed) continue

                    val pointerId = down.id
                    val startPos = down.position
                    var totalDx = 0f
                    var totalDy = 0f
                    var lockedHorizontal = false
                    var yielded = false

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) break
                        if (change.isConsumed && !lockedHorizontal) {
                            yielded = true
                            break
                        }

                        totalDx = change.position.x - startPos.x
                        totalDy = change.position.y - startPos.y

                        if (!lockedHorizontal) {
                            val absX = kotlin.math.abs(totalDx)
                            val absY = kotlin.math.abs(totalDy)
                            if (absY > dragStartSlopPx * 1.15f && absY > absX * 0.9f) {
                                yielded = true
                                break
                            }
                            if (absX > dragStartSlopPx && absX > absY * 1.35f) {
                                val currentTabs = latestTabs
                                val idx = currentTabs.indexOf(latestSelected)
                                val canMove = (totalDx < 0f && idx in 0 until currentTabs.lastIndex) ||
                                    (totalDx > 0f && idx > 0)
                                if (!canMove) {
                                    // Edge sub-tab: let outer MainScreenContainer handle main-tab swipe
                                    yielded = true
                                    break
                                }
                                lockedHorizontal = true
                            }
                        }

                        if (lockedHorizontal) {
                            change.consume()
                            val currentTabs = latestTabs
                            val idx = currentTabs.indexOf(latestSelected)
                            val atEdge = (idx <= 0 && totalDx > 0f) ||
                                (idx >= currentTabs.lastIndex && totalDx < 0f)
                            val factor = if (atEdge) 0.14f else 0.34f
                            dragOffsetPx = (totalDx * factor).coerceIn(-maxResistancePx, maxResistancePx)
                        }
                    }

                    if (!yielded && lockedHorizontal) {
                        val currentTabs = latestTabs
                        val idx = currentTabs.indexOf(latestSelected)
                        if (totalDx <= -swipeThresholdPx && idx in 0 until currentTabs.lastIndex) {
                            latestOnSelect(currentTabs[idx + 1])
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else if (totalDx >= swipeThresholdPx && idx > 0) {
                            latestOnSelect(currentTabs[idx - 1])
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                    dragOffsetPx = 0f
                }
            }
        }
        .graphicsLayer {
            translationX = animatedOffset
        }
}


/**
 * Interactive Liquid Glass Pill / Lens (Reference 1, 2, 3).
 * 
 * Features dynamic touch-following liquid glare:
 * - When tapped/dragged, specular highlight dynamically shifts toward finger!
 * - Smooth spring physics with bouncy recoil.
 * - Perfectly rounded capsule geometry (999.dp).
 */
@Composable
fun AppleGlassPill(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    borderStroke: BorderStroke = BorderStroke(1.dp, AppleLiquidGlassBorder),
    backgroundColor: Color = Color(0x2BFFFFFF),
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Liquid glare coordinates tracking finger position
    var touchPos by remember { mutableStateOf(Offset.Zero) }

    val animatedScale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "liquid_pill_scale"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 32.dp)
            .scale(animatedScale)
            .clip(shape)
            .background(backgroundColor)
            .border(borderStroke, shape)
            .then(
                if (onClick != null) {
                    Modifier
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = { offset ->
                                    touchPos = offset
                                    tryAwaitRelease()
                                }
                            )
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(color = Color.White),
                            onClick = onClick
                        )
                } else Modifier
            )
            .drawBehind {
                // Dynamic Liquid Refraction Glare (Tracks touch or defaults to top-left specular)
                val centerOffset = if (touchPos != Offset.Zero && isPressed) {
                    touchPos
                } else {
                    Offset(size.width * 0.35f, size.height * 0.25f)
                }

                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = if (isPressed) 0.25f else 0.12f),
                            0.45f to Color.White.copy(alpha = if (isPressed) 0.10f else 0.04f),
                            0.80f to Color.White.copy(alpha = 0.01f),
                            1.0f to Color.White.copy(alpha = 0f)
                        ),
                        center = centerOffset,
                        radius = size.maxDimension * 0.90f
                    )
                )

                // Top rim highlight sheen
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.45f
                    )
                )
            }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            content()
        }
    }
}

/**
 * Apple iOS UISegmentedControl recreation in Jetpack Compose.
 * 
 * Recreates the liquid capsule lens sliding between tabs (Reference 2):
 * - Clean frosted glass rail.
 * - Sliding liquid lens indicator pill with spring physics.
 * - Dynamic tactile scale on press.
 */
@Composable
fun <T> AppleSegmentedControl(
    items: List<Pair<T, String>>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = Color(0x40FFFFFF),
    activeTextColor: Color = TextPrimary,
    inactiveTextColor: Color = TextSecondary
) {
    val density = LocalDensity.current
    val count = items.size.coerceAtLeast(1)
    val selectedIndex = items.indexOfFirst { it.first == selectedItem }.coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "seg_lens_index"
    )

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x3310121C))
            .border(1.dp, AppleLiquidGlassBorderSubtle, RoundedCornerShape(18.dp))
            .padding(3.dp)
    ) {
        val innerWidthPx = with(density) { (maxWidth - 6.dp).toPx().coerceAtLeast(1f) }
        val spacingPx = with(density) { 3.dp.toPx() }
        val slotWidthPx = ((innerWidthPx - spacingPx * (count - 1)) / count).coerceAtLeast(1f)
        val slotWidthDp = with(density) { slotWidthPx.toDp() }
        val velocityStretch = 1f + (kotlin.math.abs(animatedIndex - selectedIndex) * 0.14f).coerceAtMost(0.18f)

        // Скользящая стеклянная линза на GPU
        if (items.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .matchParentSize()
            ) {
                Box(
                    modifier = Modifier
                        .width(slotWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = animatedIndex * (slotWidthPx + spacingPx)
                            scaleX = velocityStretch
                        }
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x58FFFFFF),
                                    Color(0x22FFFFFF)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.22f))
                            ),
                            RoundedCornerShape(15.dp)
                        )
                        .drawBehind {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.26f), Color.Transparent),
                                    startY = 0f,
                                    endY = size.height * 0.5f
                                )
                            )
                        }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (itemKey, label) ->
                val isSelected = selectedItem == itemKey
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isPressed) 0.94f else if (isSelected) 1.01f else 1f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                    label = "seg_tab_scale"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) activeTextColor else inactiveTextColor,
                    animationSpec = tween(180),
                    label = "seg_tab_color"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(15.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(color = Color.White)
                        ) {
                            onItemSelected(itemKey)
                        }
                        .padding(vertical = 9.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = labelColor,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Tactile Apple Liquid Glass Button with spring feedback,
 * liquid specular glare, and minimum 44x44 dp accessibility target.
 */
enum class AppleButtonVariant {
    Primary,    // iOS Accent gradient (Apple Gold)
    Glass,      // Pure crystal transparent liquid glass (like Reference 3 "Try the glass")
    Success,    // iOS Green (#30D158)
    Destructive // iOS Red (#FF453A)
}

@Composable
fun AppleGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconEmoji: String? = null,
    enabled: Boolean = true,
    variant: AppleButtonVariant = AppleButtonVariant.Primary,
    accentBrush: Brush = AppleGoldGradient,
    shape: Shape = RoundedCornerShape(16.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "apple_btn_scale"
    )
    val enabledAlpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.48f,
        animationSpec = tween(220),
        label = "apple_btn_enabled"
    )

    val backgroundBrush = when (variant) {
        AppleButtonVariant.Primary -> accentBrush
        AppleButtonVariant.Glass -> Brush.verticalGradient(
            listOf(Color(0x38FFFFFF), Color(0x14FFFFFF))
        )
        AppleButtonVariant.Success -> AppleEmeraldGradient
        AppleButtonVariant.Destructive -> AppleDestructiveGradient
    }

    val borderStroke = when (variant) {
        AppleButtonVariant.Glass -> BorderStroke(1.dp, AppleLiquidGlassBorder)
        AppleButtonVariant.Primary -> BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.5f), Color.Transparent)
            )
        )
        else -> BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.4f), Color.White.copy(alpha = 0.1f))
            )
        )
    }

    val targetTextColor = when {
        !enabled -> TextTertiary
        variant == AppleButtonVariant.Primary -> TextOnAccent
        else -> TextPrimary
    }
    val textColor by animateColorAsState(targetTextColor, tween(200), label = "apple_btn_text_color")

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
                alpha = if (enabled) 1f else 0.65f
            }
            .clip(shape)
            .background(
                if (enabled) backgroundBrush else Brush.linearGradient(
                    listOf(Color(0x22323548), Color(0x11323548))
                )
            )
            .border(borderStroke, shape)
            .then(
                if (enabled) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = Color.White),
                        onClick = onClick
                    )
                } else Modifier
            )
            .drawBehind {
                if (enabledAlpha > 0.5f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = (if (variant == AppleButtonVariant.Glass) 0.28f else 0.18f) * enabledAlpha),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.45f
                        )
                    )
                }
            }
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            iconEmoji?.let { emoji ->
                Text(text = emoji, fontSize = 16.sp)
            }
            icon?.let { ic ->
                Icon(
                    imageVector = ic,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                color = textColor,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Apple iOS Sheet Header with authentic drag grabber and circular frosted close button.
 */
@Composable
fun AppleGlassSheetHeader(
    title: String,
    subtitle: String? = null,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // iOS Grabber Pill
        Box(
            modifier = Modifier
                .padding(top = 8.dp, bottom = 12.dp)
                .size(width = 38.dp, height = 5.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.35f))
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    letterSpacing = (-0.3).sp
                )
                subtitle?.let { sub ->
                    Text(
                        text = sub,
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            // Circular frosted close button (48x48 dp touch target + liquidPress)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .liquidPress(onClick = onClose, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0x33FFFFFF))
                        .border(1.dp, Color(0x44FFFFFF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Закрыть",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Тип диалога для семантической окраски жидкого стекла
 */
enum class GlassDialogType {
    NEUTRAL,
    SUCCESS,
    FAILURE,
    CONFIRM,
    INFO
}

class ModalEntry(
    val id: Long,
    val onDismissRequest: () -> Unit,
    dismissOnBackPress: Boolean,
    content: @Composable () -> Unit
) {
    var dismissOnBackPress by mutableStateOf(dismissOnBackPress)
    var content by mutableStateOf(content)
}

class ModalHostState {
    private var nextIdCounter = 1L
    val entries = mutableStateListOf<ModalEntry>()

    fun nextId(): Long = nextIdCounter++

    fun add(entry: ModalEntry) {
        if (entries.none { it.id == entry.id }) {
            entries.add(entry)
        }
    }

    fun remove(entry: ModalEntry) {
        entries.remove(entry)
    }
}

val LocalModalHost = staticCompositionLocalOf<ModalHostState?> { null }

@Composable
fun ModalOverlayHost(hostState: ModalHostState) {
    Box(modifier = Modifier.fillMaxSize()) {
        hostState.entries.forEach { entry ->
            key(entry.id) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                ) {
                    entry.content()
                }
            }
        }
        val topEntry = hostState.entries.lastOrNull()
        if (topEntry != null) {
            BackHandler(enabled = true) {
                if (topEntry.dismissOnBackPress) {
                    topEntry.onDismissRequest()
                }
            }
        }
    }
}

@Composable
fun ModalOverlay(
    onDismissRequest: () -> Unit,
    dismissOnBackPress: Boolean = true,
    content: @Composable () -> Unit
) {
    val hostState = LocalModalHost.current
    if (hostState != null) {
        val currentOnDismiss by rememberUpdatedState(onDismissRequest)
        val entry = remember(hostState) {
            ModalEntry(
                id = hostState.nextId(),
                onDismissRequest = { currentOnDismiss() },
                dismissOnBackPress = dismissOnBackPress,
                content = content
            )
        }
        SideEffect {
            entry.dismissOnBackPress = dismissOnBackPress
            entry.content = content
        }
        DisposableEffect(hostState, entry) {
            hostState.add(entry)
            onDispose {
                hostState.remove(entry)
            }
        }
    } else {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = dismissOnBackPress
            ),
            content = content
        )
    }
}

/**
 * Единый компонент стеклянного модального окна (Apple Liquid Glass):
 * - Подложка: затемнение 42%
 * - Окно: радиус 32dp, плотная база (#0A1020, альфа .92) + градиент 14% -> 6%, текст под окном не просвечивает.
 * - Ободок 1dp с градиентом, блик сверху, мягкая тень.
 * - Высота по содержимому, максимум 70% экрана, ширина экрана минус 32dp.
 * - При типе SUCCESS: зелёный тинт 14% и ободок #30D158 (40%).
 * - При типе FAILURE: красный тинт 14% и ободок #FF453A (45%).
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnBackPress: Boolean = true,
    type: GlassDialogType = GlassDialogType.NEUTRAL,
    icon: (@Composable () -> Unit)? = null,
    title: String? = null,
    text: String? = null,
    confirmButton: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    val themeAccent = LocalThemeAccentColor.current
    val configuration = LocalConfiguration.current
    val maxHeight = configuration.screenHeightDp.dp * 0.78f
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val dialogScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.90f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
        label = "glass_dialog_scale"
    )
    val dialogAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "glass_dialog_alpha"
    )
    val dialogOffsetY by animateFloatAsState(
        targetValue = if (entered) 0f else 28f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 340f),
        label = "glass_dialog_offset_y"
    )
    val rimSheenProgress by animateFloatAsState(
        targetValue = if (entered) 1.35f else -0.35f,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "glass_dialog_rim_sheen"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.72f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 380f),
        label = "glass_dialog_icon_scale"
    )

    ModalOverlay(
        onDismissRequest = onDismissRequest,
        dismissOnBackPress = dismissOnBackPress
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.44f * dialogAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                )
                .systemBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            val (tintColor, borderBrush) = when (type) {
                GlassDialogType.SUCCESS -> MoneyGreen.copy(alpha = 0.09f) to Brush.linearGradient(
                    listOf(Color(0xFF30D158).copy(alpha = 0.50f), Color.White.copy(alpha = 0.34f), Color(0xFF30D158).copy(alpha = 0.14f))
                )
                GlassDialogType.FAILURE -> ErrorRed.copy(alpha = 0.09f) to Brush.linearGradient(
                    listOf(Color(0xFFFF453A).copy(alpha = 0.50f), Color.White.copy(alpha = 0.28f), Color(0xFFFF453A).copy(alpha = 0.14f))
                )
                GlassDialogType.CONFIRM -> themeAccent.copy(alpha = 0.11f) to Brush.linearGradient(
                    listOf(themeAccent.copy(alpha = 0.54f), Color.White.copy(alpha = 0.38f), themeAccent.copy(alpha = 0.16f))
                )
                GlassDialogType.INFO,
                GlassDialogType.NEUTRAL -> themeAccent.copy(alpha = 0.07f) to Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.50f), themeAccent.copy(alpha = 0.32f), Color.White.copy(alpha = 0.12f))
                )
            }

            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(max = maxHeight)
                    .graphicsLayer {
                        scaleX = dialogScale
                        scaleY = dialogScale
                        alpha = dialogAlpha
                        translationY = dialogOffsetY
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color(0xC60A1020))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.06f))
                        )
                    )
                    .background(tintColor)
                    .border(1.dp, borderBrush, RoundedCornerShape(32.dp))
                    .drawBehind {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.48f), Color.Transparent)
                            ),
                            start = Offset(size.width * 0.10f, 1.2f),
                            end = Offset(size.width * 0.90f, 1.2f),
                            strokeWidth = 1.6f
                        )
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent)
                            ),
                            start = Offset(size.width * 0.18f, size.height - 1.2f),
                            end = Offset(size.width * 0.82f, size.height - 1.2f),
                            strokeWidth = 1f
                        )
                        if (rimSheenProgress in -0.3f..1.3f) {
                            val sx = size.width * rimSheenProgress
                            val span = (size.width * 0.35f).coerceAtLeast(1f)
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.10f),
                                        Color.Transparent
                                    ),
                                    start = Offset(sx - span, 0f),
                                    end = Offset(sx + span, size.height * 0.55f)
                                )
                            )
                        }
                    }
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header + body block: shrinks gracefully when needed so buttons NEVER clip below
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        icon?.let { ic ->
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                ic()
                            }
                        }

                        title?.let { t ->
                            Text(
                                text = t,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        text?.let { txt ->
                            Text(
                                text = txt,
                                color = Color.White.copy(alpha = 0.84f),
                                fontSize = 13.5.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 19.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        content?.let { c ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    content = c
                                )
                            }
                        }
                    }

                    // Buttons ALWAYS pinned inside card
                    if (confirmButton != null || dismissButton != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (dismissButton != null) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .defaultMinSize(minHeight = 50.dp),
                                    propagateMinConstraints = true
                                ) {
                                    dismissButton()
                                }
                            }
                            if (confirmButton != null) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .defaultMinSize(minHeight = 50.dp),
                                    propagateMinConstraints = true
                                ) {
                                    confirmButton()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Строка списка в стеклянном окне выбора (автомобили, улучшения):
 * Радиус 20dp, высота >= 56dp, жидкое нажатие, выбранная строка — линза цвета темы.
 */
@Composable
fun GlassListRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val themeAccent = LocalThemeAccentColor.current
    val rowShape = RoundedCornerShape(20.dp)
    val selectedProgress by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 340f),
        label = "glass_row_selected"
    )
    val bgStart by animateColorAsState(
        targetValue = if (isSelected) themeAccent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(220),
        label = "glass_row_bg1"
    )
    val bgEnd by animateColorAsState(
        targetValue = if (isSelected) themeAccent.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.03f),
        animationSpec = tween(220),
        label = "glass_row_bg2"
    )
    val borderStart by animateColorAsState(
        targetValue = if (isSelected) themeAccent.blendWithWhite(0.35f).copy(alpha = 0.60f) else Color.White.copy(alpha = 0.20f),
        animationSpec = tween(220),
        label = "glass_row_bd1"
    )
    val borderEnd by animateColorAsState(
        targetValue = if (isSelected) themeAccent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
        animationSpec = tween(220),
        label = "glass_row_bd2"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .liquidPress(onClick = onClick, shape = rowShape)
            .clip(rowShape)
            .background(Brush.linearGradient(listOf(bgStart, bgEnd)))
            .border(1.dp, Brush.linearGradient(listOf(borderStart, borderEnd)), rowShape)
            .drawBehind {
                if (selectedProgress > 0.02f) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.28f * selectedProgress),
                        start = Offset(0f, 1f),
                        end = Offset(size.width, 1f),
                        strokeWidth = 1f
                    )
                }
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                (leading ?: icon)?.invoke()
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    subtitle?.let { sub ->
                        Text(
                            text = sub,
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            trailing?.invoke()
        }
    }
}
