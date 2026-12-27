package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ApplePrimaryButton
import com.example.ui.components.AppleSecondaryButton
import com.example.ui.components.InfoHintMetric
import com.example.ui.components.infoHint
import com.example.ui.components.liquidPress
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AppleAccentBlue
import com.example.ui.theme.AppleAccentBlueLight
import com.example.ui.theme.AppleLiquidGlassBorder
import com.example.ui.theme.AttentionOrange
import com.example.ui.theme.GlassNicheBackground
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MoneyGreen
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.Text100
import com.example.ui.theme.Text60
import com.example.ui.theme.Text85
import com.example.ui.theme.TextMuted
import com.example.ui.theme.White08
import com.example.utils.JobModel
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

@Composable
private fun JobMetricPill(
    label: String,
    accent: Color,
    hintTitle: String,
    hintDescription: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Box(
        modifier = Modifier
            .infoHint(
                title = hintTitle,
                category = "Правила смены",
                description = hintDescription,
                icon = icon,
                accentColor = accent,
                shape = CircleShape,
                enforceMinTouchTarget = false
            )
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.36f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun JobProgressTrack(
    progress: Float,
    color: Color,
    safeRange: ClosedFloatingPointRange<Float>? = null
) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0.02f, 1f),
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 320f),
        label = "extra_job_progress"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(CircleShape)
            .background(White08)
    ) {
        if (safeRange != null) {
            val startFrac = safeRange.start.coerceIn(0f, 1f)
            val widthFrac = (safeRange.endInclusive - safeRange.start).coerceIn(0.05f, 1f - startFrac)
            Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                if (startFrac > 0f) {
                    Spacer(modifier = Modifier.weight(startFrac))
                }
                Box(
                    modifier = Modifier
                        .weight(widthFrac)
                        .fillMaxHeight()
                        .background(NeonGreen.copy(alpha = 0.22f))
                        .border(0.8.dp, NeonGreen.copy(alpha = 0.55f), CircleShape)
                )
                val endRest = (1f - startFrac - widthFrac).coerceAtLeast(0f)
                if (endRest > 0f) {
                    Spacer(modifier = Modifier.weight(endRest))
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = animProgress
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.78f), color)))
        )
    }
}

// 13. Barista: Prepare 3 coffee orders in exact step sequence
@Composable
fun BaristaGame(job: JobModel, onFinish: (Double) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val ingredients = remember { listOf("Эспрессо", "Молоко", "Сироп", "Пенка") }
    val recipes = remember {
        List(3) { ingredients.shuffled().take(3) }
    }
    var orderIndex by remember { mutableIntStateOf(0) }
    var stepIndex by remember { mutableIntStateOf(0) }
    var mistakes by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var finishDispatched by remember { mutableStateOf(false) }
    var lastTapError by remember { mutableStateOf(false) }

    val totalSteps = recipes.size * 3
    val completedSteps = (orderIndex * 3 + stepIndex).coerceAtMost(totalSteps)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .animateContentSize(spring(dampingRatio = 0.84f, stiffness = 320f)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(job.name, color = Text100, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        AnimatedContent(
            targetState = finished,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.90f))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "barista_finish_anim"
        ) { isDone ->
            if (!isDone) {
                val currentRecipe = recipes[orderIndex]
                val statusColor by animateColorAsState(
                    targetValue = if (lastTapError) AlertRed else GoldAccent,
                    animationSpec = tween(200),
                    label = "barista_status_color"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        JobMetricPill(
                            label = "Заказ ${orderIndex + 1}/3",
                            accent = statusColor,
                            hintTitle = "Сборка напитков",
                            hintDescription = "Нажимайте ингредиенты строго по порядку рецепта, чтобы приготовить три идеальных напитка без ошибок.",
                            icon = Icons.Default.LocalCafe
                        )
                        JobMetricPill(
                            label = "Ошибок: $mistakes",
                            accent = if (mistakes == 0) MoneyGreen else AlertRed,
                            hintTitle = "Точность бариста",
                            hintDescription = "Каждая ошибка снижает итоговые чаевые. Идеальная сборка даёт максимальный множитель выплаты.",
                            icon = Icons.Default.CheckCircle
                        )
                    }

                    JobProgressTrack(
                        progress = completedSteps.toFloat() / totalSteps.toFloat(),
                        color = statusColor
                    )

                    Surface(
                        color = GlassNicheBackground,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AppleLiquidGlassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            currentRecipe.forEachIndexed { idx, ing ->
                                val done = idx < stepIndex
                                val active = idx == stepIndex
                                val chipBg by animateColorAsState(
                                    targetValue = when {
                                        done -> MoneyGreen.copy(alpha = 0.22f)
                                        active -> AppleAccentBlue.copy(alpha = 0.28f)
                                        else -> White08
                                    },
                                    animationSpec = tween(180),
                                    label = "barista_step_bg_$idx"
                                )
                                val chipScale by animateFloatAsState(
                                    targetValue = if (active) 1.05f else 1f,
                                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 400f),
                                    label = "barista_step_scale_$idx"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .graphicsLayer {
                                            scaleX = chipScale
                                            scaleY = chipScale
                                        }
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(chipBg)
                                        .border(
                                            1.dp,
                                            if (active) AppleAccentBlueLight.copy(alpha = 0.7f) else White08,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (done) "✓ $ing" else ing,
                                        color = if (done) MoneyGreen else if (active) Text100 else Text60,
                                        fontSize = 11.sp,
                                        fontWeight = if (active || done) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    ingredients.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            pair.forEach { ing ->
                                val itemShape = RoundedCornerShape(16.dp)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 52.dp)
                                        .clip(itemShape)
                                        .background(GlassNicheBackground)
                                        .border(1.dp, AppleLiquidGlassBorder, itemShape)
                                        .liquidPress(
                                            shape = itemShape,
                                            onClick = {
                                                if (finished) return@liquidPress
                                                if (ing == currentRecipe[stepIndex]) {
                                                    lastTapError = false
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    if (stepIndex + 1 >= currentRecipe.size) {
                                                        if (orderIndex + 1 >= recipes.size) {
                                                            finished = true
                                                        } else {
                                                            orderIndex++
                                                            stepIndex = 0
                                                        }
                                                    } else {
                                                        stepIndex++
                                                    }
                                                } else {
                                                    mistakes++
                                                    lastTapError = true
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                            }
                                        )
                                        .testTag("barista_ingredient_$ing"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ing,
                                        color = Text100,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val mult = (1.35 - mistakes * 0.14).coerceIn(0.65, 1.35)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ВСЕ ЗАКАЗЫ ВЫДАНЫ", color = NeonGreen, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Ошибок: $mistakes • Множитель: ${String.format("%.2f", mult)}x",
                        color = Text85,
                        textAlign = TextAlign.Center
                    )
                    ApplePrimaryButton(
                        text = "Получить оплату",
                        enabled = !finishDispatched,
                        onClick = {
                            if (!finishDispatched) {
                                finishDispatched = true
                                onFinish(mult)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("barista_finish_button")
                    )
                }
            }
        }
    }
}

// 14. Evacuator VIP: Keep winch tension in the green sweet spot
@Composable
fun EvacuatorGame(job: JobModel, onFinish: (Double) -> Unit) {
    var tension by remember { mutableFloatStateOf(0.52f) }
    var ticks by remember { mutableIntStateOf(0) }
    var safeTicks by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var finishDispatched by remember { mutableStateOf(false) }

    val safeRange = 0.38f..0.68f
    val isSafe = tension in safeRange
    val gaugeColor by animateColorAsState(
        targetValue = if (isSafe) NeonGreen else AlertRed,
        animationSpec = tween(220),
        label = "evac_gauge_color"
    )

    LaunchedEffect(Unit) {
        while (ticks < 20 && !finished) {
            delay(420)
            val pull = 0.04f + (Random.nextFloat() - 0.35f) * 0.16f
            tension = (tension + pull).coerceIn(0.05f, 0.96f)
            if (tension in safeRange) safeTicks++
            ticks++
        }
        finished = true
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(job.name, color = Text100, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        AnimatedContent(
            targetState = finished,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.90f))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "evac_finish_anim"
        ) { isDone ->
            if (!isDone) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JobMetricPill(
                            label = "Погрузка $ticks/20",
                            accent = gaugeColor,
                            hintTitle = "Натяжение лебёдки",
                            hintDescription = "Удерживайте стрелку натяжения в зелёной зоне 38–68%, чтобы затянуть суперкар на платформу без повреждений.",
                            icon = Icons.Default.Build
                        )
                        JobMetricPill(
                            label = "В норме: $safeTicks",
                            accent = MoneyGreen,
                            hintTitle = "Аккуратность погрузки",
                            hintDescription = "Чем больше тактов натяжение оставалось в норме, тем выше итоговая премия за смену.",
                            icon = Icons.Default.Verified
                        )
                    }
                    Text(
                        text = "Натяжение троса: ${(tension * 100).toInt()}%",
                        color = gaugeColor,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )
                    JobProgressTrack(progress = tension, color = gaugeColor, safeRange = safeRange)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AppleSecondaryButton(
                            text = "Ослабить",
                            onClick = { tension = (tension - 0.14f).coerceIn(0.05f, 0.96f) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("evac_loosen_button")
                        )
                        ApplePrimaryButton(
                            text = "Подтянуть",
                            onClick = { tension = (tension + 0.12f).coerceIn(0.05f, 0.96f) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("evac_pull_button")
                        )
                    }
                }
            } else {
                val mult = (0.65 + (safeTicks / 20.0) * 0.85).coerceIn(0.65, 1.50)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("АВТО НА ПЛАТФОРМЕ", color = NeonGreen, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Точность погрузки: $safeTicks/20 • Множитель: ${String.format("%.2f", mult)}x",
                        color = Text85,
                        textAlign = TextAlign.Center
                    )
                    ApplePrimaryButton(
                        text = "Завершить рейс",
                        enabled = !finishDispatched,
                        onClick = {
                            if (!finishDispatched) {
                                finishDispatched = true
                                onFinish(mult)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("evac_finish_button")
                    )
                }
            }
        }
    }
}

private data class ArtLot(
    val title: String,
    val signatureOk: Boolean,
    val provenanceOk: Boolean,
    val uvOk: Boolean
) {
    val isAuthentic: Boolean get() = signatureOk && provenanceOk && uvOk
}

// 15. Art Curator: Authenticate 4 luxury auction lots
@Composable
fun ArtCuratorGame(job: JobModel, onFinish: (Double) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val lots = remember {
        val names = listOf(
            "«Закат над Монако»",
            "«Хронограф Империи»",
            "«Скульптура Вектора»",
            "«Ноктюрн Женевы»"
        )
        names.map { title ->
            val real = Random.nextBoolean()
            if (real) {
                ArtLot(title, signatureOk = true, provenanceOk = true, uvOk = true)
            } else {
                val flaw = Random.nextInt(3)
                ArtLot(
                    title = title,
                    signatureOk = flaw != 0,
                    provenanceOk = flaw != 1,
                    uvOk = flaw != 2
                )
            }
        }
    }
    var idx by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var finishDispatched by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .animateContentSize(spring(dampingRatio = 0.84f, stiffness = 320f)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(job.name, color = Text100, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        AnimatedContent(
            targetState = finished,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.90f))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "art_curator_finish_anim"
        ) { isDone ->
            if (!isDone) {
                val lot = lots[idx]
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JobMetricPill(
                            label = "Лот ${idx + 1}/${lots.size}",
                            accent = AppleAccentBlueLight,
                            hintTitle = "Экспертиза лота",
                            hintDescription = "Лот считается оригиналом только если ВСЕ три признака (подпись, провенанс и УФ-тест) подтверждены.",
                            icon = Icons.Default.Palette
                        )
                        JobMetricPill(
                            label = "Верно: $correctCount",
                            accent = MoneyGreen,
                            hintTitle = "Репутация куратора",
                            hintDescription = "Каждое верное заключение повышает комиссию аукциона.",
                            icon = Icons.Default.Verified
                        )
                    }

                    JobProgressTrack(
                        progress = idx.toFloat() / lots.size.toFloat(),
                        color = GoldAccent
                    )

                    AnimatedContent(
                        targetState = idx,
                        transitionSpec = {
                            (fadeIn(tween(200)) + scaleIn(initialScale = 0.95f))
                                .togetherWith(fadeOut(tween(130)))
                        },
                        label = "art_lot_card_anim"
                    ) { currentIdx ->
                        val activeLot = lots[currentIdx]
                        Surface(
                            color = GlassNicheBackground,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, AppleLiquidGlassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = activeLot.title,
                                    color = GoldAccent,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                listOf(
                                    "Подпись мастера" to activeLot.signatureOk,
                                    "Провенанс (архив)" to activeLot.provenanceOk,
                                    "УФ-сканирование" to activeLot.uvOk
                                ).forEach { (label, ok) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(label, color = Text85, fontSize = 13.sp)
                                        Text(
                                            text = if (ok) "Норма" else "Аномалия",
                                            color = if (ok) MoneyGreen else AlertRed,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val answer = { guessReal: Boolean ->
                        if (!finished) {
                            if (guessReal == lot.isAuthentic) {
                                correctCount++
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            if (idx + 1 >= lots.size) {
                                finished = true
                            } else {
                                idx++
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ApplePrimaryButton(
                            text = "Подделка",
                            destructive = true,
                            onClick = { answer(false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("art_fake_button")
                        )
                        ApplePrimaryButton(
                            text = "Оригинал",
                            onClick = { answer(true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("art_real_button")
                        )
                    }
                }
            } else {
                val mult = (0.60 + correctCount * 0.24).coerceIn(0.60, 1.56)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ТОРГИ ЗАВЕРШЕНЫ", color = NeonGreen, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Точных вердиктов: $correctCount/${lots.size} • Множитель: ${String.format("%.2f", mult)}x",
                        color = Text85,
                        textAlign = TextAlign.Center
                    )
                    ApplePrimaryButton(
                        text = "Получить комиссию",
                        enabled = !finishDispatched,
                        onClick = {
                            if (!finishDispatched) {
                                finishDispatched = true
                                onFinish(mult)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("art_finish_button")
                    )
                }
            }
        }
    }
}

// 16. Racing Engineer F1: Rapid 4-wheel pit-stop
@Composable
fun RacingEngineerGame(job: JobModel, onFinish: (Double) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val wheelLabels = remember { listOf("Переднее левое", "Переднее правое", "Заднее левое", "Заднее правое") }
    val wheelDone = remember { mutableStateListOf(false, false, false, false) }
    var elapsedMs by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var finishDispatched by remember { mutableStateOf(false) }

    val allChanged = wheelDone.all { it }
    val doneCount = wheelDone.count { it }

    LaunchedEffect(allChanged, finished) {
        while (!finished && elapsedMs < 9000) {
            delay(100)
            elapsedMs += 100
        }
        if (!finished && elapsedMs >= 9000) {
            finished = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(job.name, color = Text100, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        AnimatedContent(
            targetState = finished,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.90f))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "f1_pit_finish_anim"
        ) { isDone ->
            if (!isDone) {
                val secText = String.format("%.1f", elapsedMs / 1000f)
                val timerColor by animateColorAsState(
                    targetValue = if (elapsedMs < 3500) NeonGreen else if (elapsedMs < 6000) AttentionOrange else AlertRed,
                    animationSpec = tween(180),
                    label = "f1_timer_color"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JobMetricPill(
                            label = "Таймер: ${secText}с",
                            accent = timerColor,
                            hintTitle = "Скорость пит-стопа",
                            hintDescription = "Замените все 4 колеса и выпустите болид на трассу как можно быстрее — до 3.5 сек даёт максимальный бонус.",
                            icon = Icons.Default.Speed
                        )
                        JobMetricPill(
                            label = "Колёса: $doneCount/4",
                            accent = AppleAccentBlueLight,
                            hintTitle = "Замена шин",
                            hintDescription = "Нажмите на каждую шину, чтобы закрутить гайку и перейти к выпуску.",
                            icon = Icons.Default.Build
                        )
                    }

                    JobProgressTrack(
                        progress = (doneCount / 4f).coerceIn(0f, 1f),
                        color = if (allChanged) NeonGreen else AppleAccentBlueLight
                    )

                    listOf(0 to 1, 2 to 3).forEach { (leftIdx, rightIdx) ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(leftIdx, rightIdx).forEach { idx ->
                                val isChanged = wheelDone[idx]
                                val bg by animateColorAsState(
                                    targetValue = if (isChanged) MoneyGreen.copy(alpha = 0.22f) else GlassNicheBackground,
                                    animationSpec = tween(180),
                                    label = "f1_wheel_bg_$idx"
                                )
                                val borderCol by animateColorAsState(
                                    targetValue = if (isChanged) NeonGreen.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.22f),
                                    animationSpec = tween(180),
                                    label = "f1_wheel_border_$idx"
                                )
                                val wheelScale by animateFloatAsState(
                                    targetValue = if (isChanged) 0.97f else 1f,
                                    animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f),
                                    label = "f1_wheel_scale_$idx"
                                )
                                val shape = RoundedCornerShape(16.dp)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 56.dp)
                                        .graphicsLayer {
                                            scaleX = wheelScale
                                            scaleY = wheelScale
                                        }
                                        .clip(shape)
                                        .background(bg)
                                        .border(1.dp, borderCol, shape)
                                        .liquidPress(
                                            enabled = !isChanged,
                                            shape = shape,
                                            onClick = {
                                                if (!wheelDone[idx]) {
                                                    wheelDone[idx] = true
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        )
                                        .testTag("f1_wheel_$idx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isChanged) "✓ Готово" else wheelLabels[idx],
                                        color = if (isChanged) MoneyGreen else Text100,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    ApplePrimaryButton(
                        text = if (allChanged) "Выпустить на трассу!" else "Сначала смените все колёса",
                        enabled = allChanged,
                        onClick = {
                            if (allChanged && !finished) {
                                finished = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("f1_release_button")
                    )
                }
            } else {
                val sec = elapsedMs / 1000.0
                val mult = when {
                    !allChanged -> 0.60
                    sec <= 2.4 -> 1.65
                    sec <= 3.6 -> 1.40
                    sec <= 5.2 -> 1.15
                    else -> 0.90
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (allChanged) "РЕКОРДНЫЙ ПИТ-СТОП" else "ВРЕМЯ ВЫШЛО",
                        color = if (allChanged) NeonGreen else AttentionOrange,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Время: ${String.format("%.1f", sec)}с • Колёс: $doneCount/4\nМножитель: ${String.format("%.2f", mult)}x",
                        color = Text85,
                        textAlign = TextAlign.Center
                    )
                    ApplePrimaryButton(
                        text = "Получить выплату",
                        enabled = !finishDispatched,
                        onClick = {
                            if (!finishDispatched) {
                                finishDispatched = true
                                onFinish(mult)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("f1_finish_button")
                    )
                }
            }
        }
    }
}

// 17. Yacht Captain: Keep heading centered while docking in Monaco
@Composable
fun YachtCaptainGame(job: JobModel, onFinish: (Double) -> Unit) {
    var heading by remember { mutableFloatStateOf(0.5f) } // 0..1, target 0.36..0.64
    var ticks by remember { mutableIntStateOf(0) }
    var centeredTicks by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var finishDispatched by remember { mutableStateOf(false) }

    val safeRange = 0.36f..0.64f
    val onCourse = heading in safeRange
    val courseColor by animateColorAsState(
        targetValue = if (onCourse) AppleAccentBlueLight else AlertRed,
        animationSpec = tween(220),
        label = "yacht_course_color"
    )

    LaunchedEffect(Unit) {
        while (ticks < 22 && !finished) {
            delay(400)
            val drift = (Random.nextFloat() - 0.5f) * 0.18f
            heading = (heading + drift).coerceIn(0.05f, 0.95f)
            if (heading in safeRange) centeredTicks++
            ticks++
        }
        finished = true
    }

    val degrees = ((heading - 0.5f) * 60f).toInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(job.name, color = Text100, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        AnimatedContent(
            targetState = finished,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.90f))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "yacht_finish_anim"
        ) { isDone ->
            if (!isDone) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JobMetricPill(
                            label = "Подход $ticks/22",
                            accent = courseColor,
                            hintTitle = "Курс швартовки",
                            hintDescription = "Морское течение уводит яхту в сторону. Подруливайте, чтобы удерживать отклонение в зелёном коридоре около 0°.",
                            icon = Icons.Default.DirectionsBoat
                        )
                        JobMetricPill(
                            label = "На курсе: $centeredTicks",
                            accent = MoneyGreen,
                            hintTitle = "Плавный манёвр",
                            hintDescription = "Чем точнее швартовка, тем выше чаевые владельца яхты.",
                            icon = Icons.Default.Verified
                        )
                    }
                    Text(
                        text = "Отклонение: ${if (degrees > 0) "+$degrees" else "$degrees"}°",
                        color = courseColor,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    JobProgressTrack(progress = heading, color = courseColor, safeRange = safeRange)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AppleSecondaryButton(
                            text = "◀ Левый борт",
                            onClick = { heading = (heading - 0.12f).coerceIn(0.05f, 0.95f) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("yacht_left_button")
                        )
                        ApplePrimaryButton(
                            text = "Правый борт ▶",
                            onClick = { heading = (heading + 0.12f).coerceIn(0.05f, 0.95f) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("yacht_right_button")
                        )
                    }
                }
            } else {
                val mult = (0.65 + (centeredTicks / 22.0) * 0.95).coerceIn(0.65, 1.60)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ШВАРТОВКА ВЫПОЛНЕНА", color = NeonGreen, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Курс выдержан: $centeredTicks/22 • Множитель: ${String.format("%.2f", mult)}x",
                        color = Text85,
                        textAlign = TextAlign.Center
                    )
                    ApplePrimaryButton(
                        text = "Сдать вахту",
                        enabled = !finishDispatched,
                        onClick = {
                            if (!finishDispatched) {
                                finishDispatched = true
                                onFinish(mult)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("yacht_finish_button")
                    )
                }
            }
        }
    }
}

// 18. Space Director: Pre-launch systems calibration & liftoff
@Composable
fun SpaceDirectorGame(job: JobModel, onFinish: (Double) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val systemNames = remember { listOf("Двигатели", "Криотопливо", "Связь с орбитой", "Навигация") }
    val levels = remember { mutableStateListOf(22, 18, 30, 15) }
    val locked = remember { mutableStateListOf(false, false, false, false) }
    var ticks by remember { mutableIntStateOf(0) }
    var perfectCount by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var finishDispatched by remember { mutableStateOf(false) }

    val allLocked = locked.all { it }

    LaunchedEffect(Unit) {
        while (ticks < 28 && !finished && !allLocked) {
            delay(360)
            for (i in levels.indices) {
                if (!locked[i]) {
                    val next = levels[i] + Random.nextInt(5, 13)
                    levels[i] = if (next > 100) 15 else next
                }
            }
            ticks++
        }
        if (!finished && ticks >= 28) {
            finished = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(job.name, color = Text100, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        AnimatedContent(
            targetState = finished,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.90f))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "space_launch_finish_anim"
        ) { isDone ->
            if (!isDone) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JobMetricPill(
                            label = "Отсчёт: ${28 - ticks}",
                            accent = if (28 - ticks <= 7) AlertRed else GoldAccent,
                            hintTitle = "Предстартовый контроль",
                            hintDescription = "Зафиксируйте каждую систему ракеты, когда её уровень находится в зелёной зоне 70–95%.",
                            icon = Icons.Default.RocketLaunch
                        )
                        JobMetricPill(
                            label = "Идеал: $perfectCount/4",
                            accent = MoneyGreen,
                            hintTitle = "Точность запуска",
                            hintDescription = "Чем больше систем зафиксировано в оптимальном окне, тем выше премия миссии.",
                            icon = Icons.Default.Verified
                        )
                    }

                    systemNames.forEachIndexed { i, title ->
                        val lvl = levels[i]
                        val isLockedSys = locked[i]
                        val inGreenWindow = lvl in 70..95
                        val accentColor by animateColorAsState(
                            targetValue = when {
                                isLockedSys -> NeonGreen
                                inGreenWindow -> MoneyGreen
                                else -> AppleAccentBlueLight
                            },
                            animationSpec = tween(180),
                            label = "space_sys_color_$i"
                        )
                        val animBar by animateFloatAsState(
                            targetValue = (lvl / 100f).coerceIn(0.03f, 1f),
                            animationSpec = spring(dampingRatio = 0.84f, stiffness = 320f),
                            label = "space_sys_bar_$i"
                        )
                        Surface(
                            color = GlassNicheBackground,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.50f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$title • $lvl%",
                                        color = if (isLockedSys) NeonGreen else Text100,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(CircleShape)
                                            .background(White08)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth()
                                                .graphicsLayer {
                                                    scaleX = animBar
                                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                                }
                                                .clip(CircleShape)
                                                .background(accentColor)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.size(10.dp))
                                ApplePrimaryButton(
                                    text = if (isLockedSys) "Ок" else "Пуск",
                                    enabled = !isLockedSys,
                                    fontSize = 12.sp,
                                    minHeight = 40.dp,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    onClick = {
                                        if (!locked[i]) {
                                            locked[i] = true
                                            if (lvl in 70..95) {
                                                perfectCount++
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            } else {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                            if (locked.all { it }) {
                                                finished = true
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("space_lock_$i")
                                )
                            }
                        }
                    }
                }
            } else {
                val mult = (0.65 + perfectCount * 0.25).coerceIn(0.65, 1.65)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("РАКЕТА НА ОРБИТЕ!", color = NeonGreen, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Точных калибровок: $perfectCount/4 • Множитель: ${String.format("%.2f", mult)}x",
                        color = Text85,
                        textAlign = TextAlign.Center
                    )
                    ApplePrimaryButton(
                        text = "Получить контракт",
                        enabled = !finishDispatched,
                        onClick = {
                            if (!finishDispatched) {
                                finishDispatched = true
                                onFinish(mult)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("space_finish_button")
                    )
                }
            }
        }
    }
}
