package com.example.ui.screens

import android.graphics.Paint
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.GameViewModel
import com.example.ui.components.AppleGlassCard
import com.example.ui.components.AppleGlassNiche
import com.example.ui.components.ApplePrimaryButton
import com.example.ui.components.AppleSecondaryButton
import com.example.ui.components.LocalThemeAccentColor
import com.example.ui.components.horizontalScrollEdgeFade
import com.example.ui.components.liquidPress
import com.example.ui.components.verticalScrollEdgeFade
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AppleAccentBlue
import com.example.ui.theme.AppleAccentBlueLight
import com.example.ui.theme.AppleLiquidGlassBorder
import com.example.ui.theme.AppleLiquidGlassBorderSubtle
import com.example.ui.theme.GlassNicheBackground
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MoneyGreen
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.Text100
import com.example.ui.theme.Text35
import com.example.ui.theme.Text60
import com.example.ui.theme.TextLight
import com.example.ui.theme.TextMuted
import com.example.utils.CasinoEngine
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ================== SHARED ANIMATED PLAYING CARD ==================

@Composable
private fun LiquidPlayingCard(
    card: CasinoEngine.PlayingCard?,
    hidden: Boolean = false,
    width: Dp = 64.dp,
    height: Dp = 92.dp,
    accentGlow: Color = LocalThemeAccentColor.current
) {
    val enterScale = remember { Animatable(0.82f) }
    val enterAlpha = remember { Animatable(0f) }
    LaunchedEffect(card?.rank, card?.suit, hidden) {
        enterScale.snapTo(0.84f)
        enterAlpha.snapTo(0f)
        coroutineScope {
            launch {
                enterScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)
                )
            }
            launch {
                enterAlpha.animateTo(1f, animationSpec = tween(180))
            }
        }
    }

    val shape = RoundedCornerShape(14.dp)
    val isRed = card?.isRed == true
    val suitColor = if (isRed) Color(0xFFFF453A) else Color(0xFFEAF2FF)

    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .graphicsLayer {
                scaleX = enterScale.value
                scaleY = enterScale.value
                alpha = enterAlpha.value
            }
            .clip(shape)
            .background(
                if (hidden || card == null) {
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF1A2542),
                            Color(0xFF0E1528),
                            accentGlow.copy(alpha = 0.24f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF1E2942),
                            Color(0xFF101728)
                        )
                    )
                }
            )
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (hidden) 0.45f else 0.72f),
                        if (isRed && !hidden) Color(0xFFFF453A).copy(alpha = 0.40f) else accentGlow.copy(alpha = 0.38f)
                    )
                ),
                shape = shape
            )
            .drawBehind {
                drawLine(
                    color = Color.White.copy(alpha = 0.35f),
                    start = Offset(8f, 1.5f),
                    end = Offset(size.width - 8f, 1.5f),
                    strokeWidth = 1.4f
                )
            }
            .padding(6.dp)
    ) {
        if (hidden || card == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(9.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "❖",
                    color = accentGlow.copy(alpha = 0.85f),
                    fontSize = (width.value * 0.34f).sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            Text(
                text = "${card.rankLabel}${card.suitSymbol}",
                color = suitColor,
                fontSize = (width.value * 0.20f).coerceIn(11f, 16f).sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(Alignment.TopStart),
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
            )
            Text(
                text = card.suitSymbol,
                color = suitColor,
                fontSize = (width.value * 0.40f).coerceIn(20f, 38f).sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
            Text(
                text = card.rankLabel,
                color = suitColor.copy(alpha = 0.88f),
                fontSize = (width.value * 0.19f).coerceIn(10f, 15f).sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomEnd),
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
            )
        }
    }
}

// ================== 1. BLACKJACK 21 TAB ==================

@Composable
fun BlackjackTab(viewModel: GameViewModel) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val themeAccent = LocalThemeAccentColor.current

    val userState by viewModel.userState.collectAsState()
    val status by viewModel.blackjackStatus.collectAsState()
    val playerHand by viewModel.blackjackPlayerHand.collectAsState()
    val dealerHand by viewModel.blackjackDealerHand.collectAsState()
    val betAmount by viewModel.blackjackBetAmount.collectAsState()
    val payout by viewModel.blackjackPayout.collectAsState()
    val dealerRevealed by viewModel.blackjackDealerRevealed.collectAsState()
    val isBusy by viewModel.blackjackIsBusy.collectAsState()

    var betInput by remember(betAmount) { mutableStateOf(betAmount.toString()) }
    val isPlaying = status == "PLAYING" || status == "DEALER_TURN"

    val (playerScore, playerSoft) = remember(playerHand) {
        if (playerHand.isEmpty()) 0 to false else CasinoEngine.calculateBlackjackHand(playerHand)
    }
    val (dealerScore, _) = remember(dealerHand, dealerRevealed) {
        if (dealerHand.isEmpty()) {
            0 to false
        } else if (dealerRevealed) {
            CasinoEngine.calculateBlackjackHand(dealerHand)
        } else {
            CasinoEngine.calculateBlackjackHand(listOf(dealerHand.first()))
        }
    }

    val listState = rememberLazyListState()
    var prevBlackjackStatus by remember { mutableStateOf(status) }
    LaunchedEffect(status) {
        if ((prevBlackjackStatus == "PLAYING" || prevBlackjackStatus == "DEALER_TURN") &&
            (status == "WIN" || status == "BLACKJACK" || status == "PUSH" || status == "LOST")
        ) {
            delay(400L)
            listState.animateScrollToItem(0)
        }
        prevBlackjackStatus = status
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollEdgeFade(listState, topFade = 18.dp, bottomFade = 0.dp),
        contentPadding = PaddingValues(bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.30f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "♠️ БЛЭКДЖЕК 21",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Блэкджек платит x2.5 • Дилер добирает до 17",
                                color = Text60,
                                fontSize = 11.5.sp
                            )
                        }
                        val statusBadgeText = when (status) {
                            "PLAYING" -> "Ваш ход"
                            "DEALER_TURN" -> "Ход дилера"
                            "BLACKJACK" -> "BLACKJACK!"
                            "WIN" -> "Победа"
                            "PUSH" -> "Ничья"
                            "LOST" -> "Проигрыш"
                            else -> "Готов"
                        }
                        val statusBadgeColor = when (status) {
                            "BLACKJACK" -> GoldAccent
                            "WIN" -> NeonGreen
                            "PUSH" -> AppleAccentBlueLight
                            "LOST" -> AlertRed
                            else -> themeAccent
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(statusBadgeColor.copy(alpha = 0.18f))
                                .border(1.dp, statusBadgeColor.copy(alpha = 0.45f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = statusBadgeText,
                                color = statusBadgeColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Liquid Glass Felt Table
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x660B2B23),
                                        Color(0x88081B18),
                                        Color(0xAA07121A)
                                    )
                                )
                            )
                            .border(
                                1.2.dp,
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.24f), GoldAccent.copy(alpha = 0.25f))
                                ),
                                RoundedCornerShape(22.dp)
                            )
                            .padding(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Dealer Hand
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ДИЛЕР",
                                    color = Text60,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (dealerHand.isEmpty()) "0" else if (dealerRevealed) "$dealerScore" else "$dealerScore + ?",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (dealerHand.isEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LiquidPlayingCard(card = null, hidden = true)
                                    LiquidPlayingCard(card = null, hidden = true)
                                }
                            } else {
                                val dealerRowState = rememberLazyListState()
                                LazyRow(
                                    state = dealerRowState,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScrollEdgeFade(dealerRowState, startFade = 14.dp, endFade = 14.dp)
                                ) {
                                    itemsIndexed(dealerHand) { index, card ->
                                        val isHidden = !dealerRevealed && index == 1
                                        LiquidPlayingCard(card = card, hidden = isHidden)
                                    }
                                }
                            }

                            // Divider + Bet Badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.dp)
                                        .background(Color.White.copy(alpha = 0.10f))
                                )
                                Text(
                                    text = "Ставка: ${String.format("%,d", betAmount)} $",
                                    color = GoldAccent,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.dp)
                                        .background(Color.White.copy(alpha = 0.10f))
                                )
                            }

                            // Player Hand
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ВАША РУКА",
                                    color = Text60,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                )
                                val scoreColor = when {
                                    playerScore > 21 -> AlertRed
                                    playerScore == 21 -> GoldAccent
                                    else -> NeonGreen
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(scoreColor.copy(alpha = 0.16f))
                                        .border(1.dp, scoreColor.copy(alpha = 0.42f), CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (playerHand.isEmpty()) "0" else if (playerSoft && playerScore < 21) "$playerScore (мягк.)" else "$playerScore",
                                        color = scoreColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            if (playerHand.isEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LiquidPlayingCard(card = null, hidden = true)
                                    LiquidPlayingCard(card = null, hidden = true)
                                }
                            } else {
                                val playerRowState = rememberLazyListState()
                                LazyRow(
                                    state = playerRowState,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScrollEdgeFade(playerRowState, startFade = 14.dp, endFade = 14.dp)
                                ) {
                                    itemsIndexed(playerHand) { _, card ->
                                        LiquidPlayingCard(card = card, hidden = false)
                                    }
                                }
                            }
                        }
                    }

                    // Outcome Banner
                    AnimatedVisibility(
                        visible = status in listOf("WIN", "BLACKJACK", "PUSH", "LOST"),
                        enter = fadeIn(tween(240)) + expandVertically(spring(dampingRatio = 0.85f, stiffness = 360f)),
                        exit = fadeOut(tween(150)) + shrinkVertically()
                    ) {
                        val isWin = status == "WIN" || status == "BLACKJACK"
                        val isPush = status == "PUSH"
                        val bannerColor = when {
                            status == "BLACKJACK" -> GoldAccent
                            isWin -> NeonGreen
                            isPush -> AppleAccentBlueLight
                            else -> AlertRed
                        }
                        AppleGlassNiche(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            borderColor = bannerColor.copy(alpha = 0.50f),
                            backgroundColor = bannerColor.copy(alpha = 0.14f)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = when (status) {
                                        "BLACKJACK" -> "👑 BLACKJACK 21! (+${String.format("%,d", payout)} $)"
                                        "WIN" -> "🏆 ПОБЕДА! (+${String.format("%,d", payout)} $)"
                                        "PUSH" -> "🤝 НИЧЬЯ — ставка ${String.format("%,d", payout)} $ возвращена"
                                        else -> if (playerScore > 21) "💥 ПЕРЕБОР ($playerScore)! Ставка сгорела" else "❌ ДИЛЕР ПОБЕДИЛ ($dealerScore : $playerScore)"
                                    },
                                    color = bannerColor,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Action Buttons
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = {
                            (fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.85f, stiffness = 320f)))
                                .togetherWith(fadeOut(tween(170)) + scaleOut(targetScale = 0.97f))
                                .using(SizeTransform(clip = false))
                        },
                        label = "blackjack_controls_anim"
                    ) { activeRound ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (activeRound) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ApplePrimaryButton(
                                        text = "ЕЩЁ (+1)",
                                        enabled = status == "PLAYING" && !isBusy,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.hitBlackjack()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("blackjack_hit_button")
                                    )
                                    AppleSecondaryButton(
                                        text = "ХВАТИТ",
                                        enabled = status == "PLAYING" && !isBusy,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.standBlackjack()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("blackjack_stand_button")
                                    )
                                }
                                AnimatedVisibility(
                                    visible = playerHand.size == 2 && status == "PLAYING",
                                    enter = fadeIn(tween(200)) + expandVertically(),
                                    exit = fadeOut(tween(150)) + shrinkVertically()
                                ) {
                                    AppleSecondaryButton(
                                        text = "⚡ УДВОИТЬ x2 (+${String.format("%,d", betAmount)} $)",
                                        enabled = !isBusy && userState.balance >= betAmount,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.doubleBlackjack { err ->
                                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("blackjack_double_button")
                                    )
                                }
                            } else {
                                CasinoBetInputSection(
                                    label = "Ставка на раздачу ($):",
                                    valueText = betInput,
                                    onValueChange = { raw ->
                                        betInput = raw
                                        viewModel.setBlackjackBetAmount(raw.toLongOrNull() ?: 0L)
                                    },
                                    presets = listOf(
                                        "500" to 500L,
                                        "2.5k" to 2500L,
                                        "10k" to 10000L,
                                        "50k" to 50000L
                                    ),
                                    onPresetSelect = { amt ->
                                        betInput = amt.toString()
                                        viewModel.setBlackjackBetAmount(amt)
                                    },
                                    enabled = !isBusy,
                                    balance = userState.balance
                                )

                                ApplePrimaryButton(
                                    text = if (status == "IDLE") "РАЗДАТЬ КАРТЫ ♠️" else "НОВАЯ РАЗДАЧА ♠️",
                                    enabled = !isBusy,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.startBlackjackGame { err ->
                                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("blackjack_deal_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ================== 2. EUROPEAN ROULETTE TAB ==================

@Composable
fun RouletteTab(viewModel: GameViewModel) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val themeAccent = LocalThemeAccentColor.current

    val userState by viewModel.userState.collectAsState()
    val status by viewModel.rouletteStatus.collectAsState()
    val betAmount by viewModel.rouletteBetAmount.collectAsState()
    val betType by viewModel.rouletteBetType.collectAsState()
    val chosenNumber by viewModel.rouletteChosenNumber.collectAsState()
    val lastResult by viewModel.rouletteLastResult.collectAsState()
    val history by viewModel.rouletteHistory.collectAsState()

    var betInput by remember(betAmount) { mutableStateOf(betAmount.toString()) }
    val isSpinning = status == "SPINNING"

    // Smooth synced wheel + orbiting silver ball animations
    val wheelRotation = remember { Animatable(0f) }
    val ballAngle = remember { Animatable(-90f) }
    val ballDropProgress = remember { Animatable(1f) }
    var lastAnimatedSpinId by remember { mutableStateOf<Long?>(null) }

    val numberPaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
    }

    LaunchedEffect(lastResult?.spinId) {
        val res = lastResult ?: return@LaunchedEffect
        if (lastAnimatedSpinId == res.spinId) return@LaunchedEffect
        lastAnimatedSpinId = res.spinId

        val sectorSweep = 360f / CasinoEngine.ROULETTE_WHEEL_ORDER.size.toFloat()
        val baseSectorCenter = -90f + res.sectorIndex * sectorSweep
        if (status != "SPINNING") {
            wheelRotation.snapTo(0f)
            ballAngle.snapTo(baseSectorCenter)
            ballDropProgress.snapTo(1f)
            return@LaunchedEffect
        }

        val startWheel = wheelRotation.value
        val endWheel = startWheel + (360f * 4f) + (res.sectorIndex * 11f % 180f)
        val exactLandingAngle = endWheel + baseSectorCenter
        val startBall = ballAngle.value
        // Make ball spin counter-clockwise multiple turns before landing exactly in the winning pocket
        val normalizedDiff = ((exactLandingAngle - startBall) % 360f + 360f) % 360f
        val endBall = startBall + normalizedDiff - (360f * 5f)

        ballDropProgress.snapTo(0f)
        coroutineScope {
            launch {
                wheelRotation.animateTo(
                    targetValue = endWheel,
                    animationSpec = tween(
                        durationMillis = 3300,
                        easing = CubicBezierEasing(0.12f, 0.85f, 0.16f, 1.0f)
                    )
                )
            }
            launch {
                ballAngle.animateTo(
                    targetValue = endBall,
                    animationSpec = tween(
                        durationMillis = 3300,
                        easing = CubicBezierEasing(0.15f, 0.88f, 0.22f, 1.0f)
                    )
                )
            }
            launch {
                ballDropProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 3300,
                        easing = FastOutSlowInEasing
                    )
                )
            }
        }
    }

    val listState = rememberLazyListState()
    var prevRouletteStatus by remember { mutableStateOf(status) }
    LaunchedEffect(status) {
        if (prevRouletteStatus == "SPINNING" && status == "RESULT") {
            delay(420L)
            listState.animateScrollToItem(0)
        }
        prevRouletteStatus = status
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollEdgeFade(listState, topFade = 18.dp, bottomFade = 0.dp),
        contentPadding = PaddingValues(bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, AppleAccentBlue.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🎡 ЕВРОПЕЙСКАЯ РУЛЕТКА",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "37 секторов (0–36) • Точное число x36",
                                color = Text60,
                                fontSize = 11.5.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(themeAccent.copy(alpha = 0.18f))
                                .border(1.dp, themeAccent.copy(alpha = 0.45f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "x${betType.multiplier.toInt()}",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // History strip of real spins
                    if (history.isNotEmpty()) {
                        val historyRowState = rememberLazyListState()
                        LazyRow(
                            state = historyRowState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScrollEdgeFade(historyRowState, startFade = 14.dp, endFade = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(history) { idx, num ->
                                val c = CasinoEngine.getRouletteNumberColor(num)
                                val bg = when (c) {
                                    CasinoEngine.RouletteColor.GREEN -> Color(0xFF30D158)
                                    CasinoEngine.RouletteColor.RED -> Color(0xFFFF375F)
                                    CasinoEngine.RouletteColor.BLACK -> Color(0xFF1E2638)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(bg.copy(alpha = if (idx == 0) 0.95f else 0.72f))
                                        .border(
                                            width = if (idx == 0) 1.5.dp else 0.8.dp,
                                            color = if (idx == 0) GoldAccent else Color.White.copy(alpha = 0.30f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = num.toString(),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Canvas European Roulette Wheel + Ball
                    Box(
                        modifier = Modifier.size(258.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val outerRadius = size.minDimension / 2f - 4.dp.toPx()
                            val trackRadius = outerRadius * 0.87f
                            val pocketOuter = outerRadius * 0.78f
                            val pocketInner = outerRadius * 0.42f
                            val sectorCount = CasinoEngine.ROULETTE_WHEEL_ORDER.size
                            val sectorSweep = 360f / sectorCount.toFloat()

                            // Outer metallic rim
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFF141B2D), Color(0xFF0A0E19)),
                                    center = center,
                                    radius = outerRadius
                                ),
                                radius = outerRadius,
                                center = center
                            )
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    listOf(
                                        GoldAccent.copy(alpha = 0.70f),
                                        Color.White.copy(alpha = 0.45f),
                                        GoldAccent.copy(alpha = 0.70f)
                                    )
                                ),
                                radius = outerRadius,
                                center = center,
                                style = Stroke(width = 2.5.dp.toPx())
                            )

                            // Rotating pockets & numbers
                            rotate(wheelRotation.value, pivot = center) {
                                CasinoEngine.ROULETTE_WHEEL_ORDER.forEachIndexed { idx, num ->
                                    val startAngle = -90f + idx * sectorSweep - (sectorSweep / 2f)
                                    val numColor = CasinoEngine.getRouletteNumberColor(num)
                                    val pocketColor = when (numColor) {
                                        CasinoEngine.RouletteColor.GREEN -> Color(0xFF28B44D)
                                        CasinoEngine.RouletteColor.RED -> Color(0xFFD62849)
                                        CasinoEngine.RouletteColor.BLACK -> Color(0xFF151C2C)
                                    }

                                    // Sector wedge ring
                                    val ringRadius = (pocketOuter + pocketInner) / 2f
                                    val ringStroke = pocketOuter - pocketInner
                                    drawArc(
                                        color = pocketColor,
                                        startAngle = startAngle,
                                        sweepAngle = sectorSweep,
                                        useCenter = false,
                                        topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                                        size = Size(ringRadius * 2f, ringRadius * 2f),
                                        style = Stroke(width = ringStroke)
                                    )

                                    // Gold divider spoke
                                    val rad = (startAngle * PI / 180.0).toFloat()
                                    drawLine(
                                        color = GoldAccent.copy(alpha = 0.55f),
                                        start = Offset(
                                            center.x + cos(rad) * pocketInner,
                                            center.y + sin(rad) * pocketInner
                                        ),
                                        end = Offset(
                                            center.x + cos(rad) * pocketOuter,
                                            center.y + sin(rad) * pocketOuter
                                        ),
                                        strokeWidth = 1.dp.toPx()
                                    )

                                    // Number inside pocket
                                    val midRad = ((-90f + idx * sectorSweep) * PI / 180.0).toFloat()
                                    val textRadius = (pocketOuter + pocketInner) * 0.52f
                                    val tx = center.x + cos(midRad) * textRadius
                                    val ty = center.y + sin(midRad) * textRadius
                                    drawIntoCanvas { canvas ->
                                        numberPaint.textSize = 8.2.dp.toPx()
                                        canvas.nativeCanvas.save()
                                        canvas.nativeCanvas.rotate(-90f + idx * sectorSweep + 90f, tx, ty)
                                        canvas.nativeCanvas.drawText(
                                            num.toString(),
                                            tx,
                                            ty + (numberPaint.textSize * 0.35f),
                                            numberPaint
                                        )
                                        canvas.nativeCanvas.restore()
                                    }
                                }
                            }

                            // Inner metallic border
                            drawCircle(
                                color = GoldAccent.copy(alpha = 0.72f),
                                radius = pocketOuter,
                                center = center,
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                            drawCircle(
                                color = GoldAccent.copy(alpha = 0.72f),
                                radius = pocketInner,
                                center = center,
                                style = Stroke(width = 1.5.dp.toPx())
                            )

                            // Orbiting silver pearl ball
                            val drop = ballDropProgress.value
                            val dropEase = if (drop < 0.68f) 0f else ((drop - 0.68f) / 0.32f).coerceIn(0f, 1f)
                            val pocketRadius = pocketInner + (pocketOuter - pocketInner) * 0.24f
                            val ballRadiusOrbit = trackRadius + (pocketRadius - trackRadius) * dropEase
                            val bRad = (ballAngle.value * PI / 180.0).toFloat()
                            val bx = center.x + cos(bRad) * ballRadiusOrbit
                            val by = center.y + sin(bRad) * ballRadiusOrbit

                            drawCircle(
                                color = Color.White.copy(alpha = 0.35f),
                                radius = 7.dp.toPx(),
                                center = Offset(bx, by)
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(Color.White, Color(0xFFB8C7E0)),
                                    center = Offset(bx - 1.5f, by - 1.5f),
                                    radius = 5.5.dp.toPx()
                                ),
                                radius = 5.2.dp.toPx(),
                                center = Offset(bx, by)
                            )
                        }

                        // Frosted center hub showing current/winning number
                        val displayRes = if (!isSpinning) lastResult else null
                        val hubColor = when (displayRes?.color) {
                            CasinoEngine.RouletteColor.GREEN -> Color(0xFF30D158)
                            CasinoEngine.RouletteColor.RED -> Color(0xFFFF375F)
                            CasinoEngine.RouletteColor.BLACK -> Color(0xFF1F293D)
                            null -> Color(0xFF111829)
                        }
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(hubColor.copy(alpha = 0.95f), Color(0xFF0A0F1D))
                                    )
                                )
                                .border(2.dp, GoldAccent.copy(alpha = 0.80f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isSpinning) "..." else displayRes?.winningNumber?.toString() ?: "0–36",
                                color = Color.White,
                                fontSize = if (displayRes != null) 24.sp else 16.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    // Outcome Banner
                    AnimatedVisibility(
                        visible = status == "RESULT" && lastResult != null,
                        enter = fadeIn(tween(240)) + expandVertically(spring(dampingRatio = 0.85f, stiffness = 360f)),
                        exit = fadeOut(tween(140)) + shrinkVertically()
                    ) {
                        lastResult?.let { res ->
                            val bannerColor = if (res.isWin) NeonGreen else AlertRed
                            val colorLabel = when (res.color) {
                                CasinoEngine.RouletteColor.GREEN -> "Зеро"
                                CasinoEngine.RouletteColor.RED -> "Красное"
                                CasinoEngine.RouletteColor.BLACK -> "Чёрное"
                            }
                            AppleGlassNiche(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                borderColor = bannerColor.copy(alpha = 0.50f),
                                backgroundColor = bannerColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (res.isWin) {
                                        "🎉 Выпало ${res.winningNumber} ($colorLabel)! Выигрыш: +${String.format("%,d", res.payout)} $ (x${res.multiplier.toInt()})"
                                    } else {
                                        "Выпало ${res.winningNumber} ($colorLabel) — ставка не сыграла"
                                    },
                                    color = bannerColor,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Bet Choice Grid
                    Text(
                        text = "Выберите сектор ставки:",
                        color = TextLight,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val betRows = remember {
                        listOf(
                            listOf(
                                CasinoEngine.RouletteBetType.RED to "🔴 Красн.",
                                CasinoEngine.RouletteBetType.BLACK to "⚫ Чёрн.",
                                CasinoEngine.RouletteBetType.GREEN to "🟢 Зеро"
                            ),
                            listOf(
                                CasinoEngine.RouletteBetType.EVEN to "Чётное",
                                CasinoEngine.RouletteBetType.ODD to "Нечётное",
                                CasinoEngine.RouletteBetType.EXACT_NUMBER to "🎯 Число"
                            ),
                            listOf(
                                CasinoEngine.RouletteBetType.LOW_1_18 to "1–18",
                                CasinoEngine.RouletteBetType.HIGH_19_36 to "19–36"
                            ),
                            listOf(
                                CasinoEngine.RouletteBetType.DOZEN_1 to "1–12",
                                CasinoEngine.RouletteBetType.DOZEN_2 to "13–24",
                                CasinoEngine.RouletteBetType.DOZEN_3 to "25–36"
                            )
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        betRows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { (type, label) ->
                                    CasinoGlassOptionChip(
                                        title = label,
                                        subtitle = "x${type.multiplier.toInt()}",
                                        isSelected = betType == type,
                                        enabled = !isSpinning,
                                        accentColor = when (type) {
                                            CasinoEngine.RouletteBetType.RED -> Color(0xFFFF375F)
                                            CasinoEngine.RouletteBetType.GREEN -> Color(0xFF30D158)
                                            else -> themeAccent
                                        },
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.setRouletteBetType(type) }
                                    )
                                }
                            }
                        }
                    }

                    // Exact Number Selector Grid (0..36)
                    AnimatedVisibility(visible = betType == CasinoEngine.RouletteBetType.EXACT_NUMBER) {
                        AppleGlassNiche(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Выбрано число: $chosenNumber (выплата x36)",
                                    color = GoldAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                val numbersRowState = rememberLazyListState()
                                LazyRow(
                                    state = numbersRowState,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScrollEdgeFade(numbersRowState, startFade = 16.dp, endFade = 16.dp)
                                ) {
                                    itemsIndexed((0..36).toList()) { _, num ->
                                        val selected = chosenNumber == num
                                        val c = CasinoEngine.getRouletteNumberColor(num)
                                        val bg = when (c) {
                                            CasinoEngine.RouletteColor.GREEN -> Color(0xFF30D158)
                                            CasinoEngine.RouletteColor.RED -> Color(0xFFFF375F)
                                            CasinoEngine.RouletteColor.BLACK -> Color(0xFF1C2538)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(bg.copy(alpha = if (selected) 0.92f else 0.45f))
                                                .border(
                                                    width = if (selected) 1.8.dp else 1.dp,
                                                    color = if (selected) GoldAccent else Color.White.copy(alpha = 0.22f),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable(enabled = !isSpinning) {
                                                    viewModel.setRouletteChosenNumber(num)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = num.toString(),
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    CasinoBetInputSection(
                        label = "Сумма ставки ($):",
                        valueText = betInput,
                        onValueChange = { raw ->
                            betInput = raw
                            viewModel.setRouletteBetAmount(raw.toLongOrNull() ?: 0L)
                        },
                        presets = listOf(
                            "500" to 500L,
                            "2.5k" to 2500L,
                            "10k" to 10000L,
                            "50k" to 50000L
                        ),
                        onPresetSelect = { amt ->
                            betInput = amt.toString()
                            viewModel.setRouletteBetAmount(amt)
                        },
                        enabled = !isSpinning,
                        balance = userState.balance
                    )

                    ApplePrimaryButton(
                        text = if (isSpinning) "ШАРИК КРУТИТСЯ..." else "КРУТИТЬ РУЛЕТКУ 🎡",
                        enabled = !isSpinning,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.spinRoulette { err ->
                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("roulette_spin_button")
                    )
                }
            }
        }
    }
}

// ================== 3. HI-LO STREAK TAB ==================

@Composable
fun HiLoTab(viewModel: GameViewModel) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val themeAccent = LocalThemeAccentColor.current

    val userState by viewModel.userState.collectAsState()
    val status by viewModel.hiloStatus.collectAsState()
    val betAmount by viewModel.hiloBetAmount.collectAsState()
    val currentCard by viewModel.hiloCurrentCard.collectAsState()
    val history by viewModel.hiloHistory.collectAsState()
    val streak by viewModel.hiloStreak.collectAsState()
    val multiplier by viewModel.hiloMultiplier.collectAsState()
    val skipsLeft by viewModel.hiloSkipsLeft.collectAsState()
    val lastPayout by viewModel.hiloLastPayout.collectAsState()
    val isBusy by viewModel.hiloIsBusy.collectAsState()

    var betInput by remember(betAmount) { mutableStateOf(betAmount.toString()) }
    val isPlaying = status == "PLAYING"
    val potentialCashout = (betAmount * multiplier).toLong()

    val listState = rememberLazyListState()
    var prevHiLoStatus by remember { mutableStateOf(status) }
    LaunchedEffect(status) {
        if (prevHiLoStatus == "PLAYING" && (status == "WIN" || status == "LOST")) {
            delay(380L)
            listState.animateScrollToItem(0)
        }
        prevHiLoStatus = status
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollEdgeFade(listState, topFade = 18.dp, bottomFade = 0.dp),
        contentPadding = PaddingValues(bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, AppleAccentBlueLight.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🃏 БОЛЬШЕ / МЕНЬШЕ",
                                color = Color.White,
                                fontSize = 17.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Угадайте следующую карту и растите множитель",
                                color = Text60,
                                fontSize = 11.5.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(GoldAccent.copy(alpha = 0.18f))
                                .border(1.dp, GoldAccent.copy(alpha = 0.45f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "x${String.format("%.2f", multiplier)}",
                                color = GoldAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Live streak & payout bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppleGlassNiche(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("СЕРИЯ", color = Text60, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                Text("$streak карт", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        AppleGlassNiche(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("НА ЗАБОР", color = Text60, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (isPlaying && streak > 0) "${String.format("%,d", potentialCashout)} $" else "${String.format("%,d", betAmount)} $",
                                    color = MoneyGreen,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Hero Card Stage with smooth spring flip/slide
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        themeAccent.copy(alpha = 0.16f),
                                        Color(0x99080E1E)
                                    )
                                )
                            )
                            .border(1.dp, AppleLiquidGlassBorderSubtle, RoundedCornerShape(22.dp))
                            .padding(vertical = 18.dp, horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AnimatedContent(
                                targetState = currentCard,
                                transitionSpec = {
                                    (fadeIn(tween(220)) +
                                        slideInVertically(spring(dampingRatio = 0.80f, stiffness = 380f)) { -it / 4 } +
                                        scaleIn(spring(dampingRatio = 0.82f, stiffness = 380f), initialScale = 0.88f))
                                        .togetherWith(
                                            fadeOut(tween(150)) +
                                                slideOutVertically(tween(150)) { it / 5 } +
                                                scaleOut(tween(150), targetScale = 0.90f)
                                        )
                                },
                                label = "hilo_hero_card"
                            ) { shownCard ->
                                LiquidPlayingCard(
                                    card = shownCard,
                                    hidden = shownCard == null,
                                    width = 104.dp,
                                    height = 146.dp,
                                    accentGlow = themeAccent
                                )
                            }

                            if (history.size > 1) {
                                val hiloHistRowState = rememberLazyListState()
                                LazyRow(
                                    state = hiloHistRowState,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScrollEdgeFade(hiloHistRowState, startFade = 14.dp, endFade = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    itemsIndexed(history.dropLast(1)) { _, past ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.White.copy(alpha = 0.08f))
                                                .border(0.8.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "${past.rankLabel}${past.suitSymbol}",
                                                color = if (past.isRed) Color(0xFFFF6961) else Color(0xFFEAF2FF),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Outcome Banner
                    AnimatedVisibility(
                        visible = status == "WIN" || status == "LOST",
                        enter = fadeIn(tween(240)) + expandVertically(spring(dampingRatio = 0.85f, stiffness = 360f)),
                        exit = fadeOut(tween(140)) + shrinkVertically()
                    ) {
                        val won = status == "WIN"
                        val color = if (won) NeonGreen else AlertRed
                        AppleGlassNiche(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            borderColor = color.copy(alpha = 0.50f),
                            backgroundColor = color.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (won) {
                                    "🏆 Забрали серию ($streak)! Выплата: +${String.format("%,d", lastPayout)} $"
                                } else {
                                    "💥 Не угадали! Серия прервалась на $streak карт."
                                },
                                color = color,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = isPlaying && currentCard != null,
                        transitionSpec = {
                            (fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.85f, stiffness = 320f)))
                                .togetherWith(fadeOut(tween(170)) + scaleOut(targetScale = 0.97f))
                                .using(SizeTransform(clip = false))
                        },
                        label = "hilo_controls_anim"
                    ) { activeRound ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val cur = currentCard
                            if (activeRound && cur != null) {
                                val higherOpt = CasinoEngine.calculateHiLoOption(cur.rank, "HIGHER")
                                val lowerOpt = CasinoEngine.calculateHiLoOption(cur.rank, "LOWER")
                                val equalOpt = CasinoEngine.calculateHiLoOption(cur.rank, "EQUAL")

                                val higherLabel = if (cur.rank == 2) "ВЫШЕ (3–A)" else "ВЫШЕ или ="
                                val lowerLabel = if (cur.rank == 14) "НИЖЕ (2–K)" else "НИЖЕ или ="

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HiLoActionGlassButton(
                                        title = higherLabel,
                                        subtitle = if (higherOpt.enabled) {
                                            "${String.format("%.0f", higherOpt.chancePercent)}% • x${String.format("%.2f", higherOpt.multiplier)}"
                                        } else "Туз — макс.",
                                        icon = Icons.Filled.ArrowUpward,
                                        accent = NeonGreen,
                                        enabled = higherOpt.enabled && !isBusy,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.pickHiLo("HIGHER")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("hilo_higher_button")
                                    )
                                    HiLoActionGlassButton(
                                        title = lowerLabel,
                                        subtitle = if (lowerOpt.enabled) {
                                            "${String.format("%.0f", lowerOpt.chancePercent)}% • x${String.format("%.2f", lowerOpt.multiplier)}"
                                        } else "Двойка — мин.",
                                        icon = Icons.Filled.ArrowDownward,
                                        accent = AppleAccentBlueLight,
                                        enabled = lowerOpt.enabled && !isBusy,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.pickHiLo("LOWER")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("hilo_lower_button")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HiLoActionGlassButton(
                                        title = "РАВНО (${cur.rankLabel})",
                                        subtitle = "7.7% • x${String.format("%.2f", equalOpt.multiplier)}",
                                        icon = Icons.Filled.Casino,
                                        accent = GoldAccent,
                                        enabled = equalOpt.enabled && !isBusy,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.pickHiLo("EQUAL")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("hilo_equal_button")
                                    )
                                    HiLoActionGlassButton(
                                        title = "ПРОПУСК",
                                        subtitle = "Осталось: $skipsLeft",
                                        icon = Icons.Filled.SkipNext,
                                        accent = Color.White,
                                        enabled = skipsLeft > 0 && !isBusy,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.skipHiLoCard()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("hilo_skip_button")
                                    )
                                }

                                AnimatedVisibility(
                                    visible = streak > 0,
                                    enter = fadeIn(tween(220)) + expandVertically(),
                                    exit = fadeOut(tween(150)) + shrinkVertically()
                                ) {
                                    ApplePrimaryButton(
                                        text = "💰 ЗАБРАТЬ ${String.format("%,d", potentialCashout)} $",
                                        enabled = !isBusy,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.cashoutHiLo()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("hilo_cashout_button")
                                    )
                                }
                            } else {
                                CasinoBetInputSection(
                                    label = "Ставка на серию ($):",
                                    valueText = betInput,
                                    onValueChange = { raw ->
                                        betInput = raw
                                        viewModel.setHiLoBetAmount(raw.toLongOrNull() ?: 0L)
                                    },
                                    presets = listOf(
                                        "500" to 500L,
                                        "2.5k" to 2500L,
                                        "10k" to 10000L,
                                        "50k" to 50000L
                                    ),
                                    onPresetSelect = { amt ->
                                        betInput = amt.toString()
                                        viewModel.setHiLoBetAmount(amt)
                                    },
                                    enabled = !isBusy,
                                    balance = userState.balance
                                )

                                ApplePrimaryButton(
                                    text = if (status == "IDLE") "НАЧАТЬ СЕРИЮ 🃏" else "НОВАЯ ИГРА 🃏",
                                    enabled = !isBusy,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.startHiLoGame { err ->
                                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("hilo_start_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HiLoActionGlassButton(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    val alphaFactor = if (enabled) 1f else 0.42f
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = 0.22f * alphaFactor),
                        accent.copy(alpha = 0.08f * alphaFactor)
                    )
                )
            )
            .border(
                1.1.dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.48f * alphaFactor),
                        accent.copy(alpha = 0.40f * alphaFactor)
                    )
                ),
                shape
            )
            .liquidPress(
                onClick = onClick,
                enabled = enabled,
                shape = shape
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (enabled) accent else Text35,
                modifier = Modifier.size(18.dp)
            )
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = title,
                    color = if (enabled) Color.White else Text35,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = if (enabled) TextLight else Text35,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
