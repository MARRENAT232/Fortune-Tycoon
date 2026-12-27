package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import com.example.ui.GameViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.GameData
import com.example.utils.JobModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun JobsScreen(
    viewModel: GameViewModel
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val userState by viewModel.userState.collectAsState()
    val activeJobKey by viewModel.activeJobKey.collectAsState()

    var showActiveJobGame by remember { mutableStateOf<JobModel?>(null) }
    var showEnergyErrorDialog by remember { mutableStateOf(false) }
    var energyErrorRequired by remember { mutableStateOf(10) }
    var showEnergyShopDialog by remember { mutableStateOf(false) }
    var isStartingJob by remember { mutableStateOf(false) }
    val sortedJobs = remember {
        GameData.jobs.sortedWith(compareBy<JobModel> { it.minLevel }.thenBy { it.basePay })
    }
    val scope = rememberCoroutineScope()

    // Periodically update active job timers only while Jobs tab is active
    val isTabActive = LocalIsTabActive.current
    var ticker by remember { mutableStateOf(0) }
    LaunchedEffect(isTabActive) {
        if (isTabActive) {
            while (true) {
                delay(1000)
                ticker++
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = LocalTopContentInsetDp.current + 2.dp,
            bottom = 150.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Header
        item {
            val maxEnergy = 100 + userState.level * 5
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Заработок и Карьера",
                        color = Text100,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Выполняйте контракты, получайте опыт и открывайте высокооплачиваемые должности во фракциях. Каждая работа расходует энергию.",
                        color = Text60,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    AppleSecondaryButton(
                        text = "⚡ Бустеры энергии (${userState.energy}/$maxEnergy)",
                        onClick = { showEnergyShopDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("jobs_energy_shop_button")
                    )
                }
            }
        }

        // Season Pass Banner Card (Deep Glass, 1px blue border rgba(10,132,255,.35))
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, AppleAccentBlue.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "СЕЗОННЫЙ БОЕВОЙ ПРОПУСК",
                            color = AppleAccentBlueLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            letterSpacing = 0.3.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        Text(
                            text = "XP: ${userState.seasonPassXp}",
                            color = Text100,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // XP Bar: Gradient #64B5FF -> #0A84FF
                    val rawProgress = ((userState.seasonPassXp % 900) / 900f).coerceIn(0f, 1f)
                    val animSeasonProgress by animateFloatAsState(
                        targetValue = rawProgress.coerceAtLeast(0.02f),
                        animationSpec = spring(dampingRatio = 0.84f, stiffness = 280f),
                        label = "season_pass_xp_anim"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = animSeasonProgress
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                }
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(AppleAccentBlueLight, AppleAccentBlue)
                                    )
                                )
                        )
                    }

                    val claimedSet = userState.seasonPassClaimed.split(",").filter { it.isNotEmpty() }.toSet()

                    Text("Награды сезонов (30 уровней):", color = Text60, fontSize = 11.5.sp)

                    val rewardsListState = rememberLazyListState()
                    val rewards = remember {
                        listOf(
                            "1: 2.5k $" to 2500L,
                            "2: 30 RPC" to 30L,
                            "3: 100 XP" to 100L,
                            "4: 5k $" to 5000L,
                            "5: 60 RPC" to 60L,
                            "6: 12k $" to 12000L,
                            "7: 90 RPC" to 90L,
                            "8: 250 XP" to 250L,
                            "9: 20k $" to 20000L,
                            "10: 140 RPC" to 140L,
                            "11: 35k $" to 35000L,
                            "12: 200 RPC" to 200L,
                            "13: 450 XP" to 450L,
                            "14: 60k $" to 60000L,
                            "15: Camry" to 0L,
                            "16: 80k $" to 80000L,
                            "17: 280 RPC" to 280L,
                            "18: 800 XP" to 800L,
                            "19: 110k $" to 110000L,
                            "20: 360 RPC" to 360L,
                            "21: 150k $" to 150000L,
                            "22: 450 RPC" to 450L,
                            "23: 180k $" to 180000L,
                            "24: 550 RPC" to 550L,
                            "25: 1.5k XP" to 1500L,
                            "26: 220k $" to 220000L,
                            "27: 700 RPC" to 700L,
                            "28: 260k $" to 260000L,
                            "29: 850 RPC" to 850L,
                            "30: BMW 5 +350k$" to 350000L
                        )
                    }

                    LazyRow(
                        state = rewardsListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                val fadeWidth = 28.dp.toPx()
                                // Smooth edge feather fade on the right
                                if (rewardsListState.canScrollForward) {
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(Color.Black, Color.Transparent),
                                            startX = size.width - fadeWidth,
                                            endX = size.width
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                                // Smooth edge feather fade on the left when scrolled
                                if (rewardsListState.canScrollBackward) {
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(Color.Transparent, Color.Black),
                                            startX = 0f,
                                            endX = fadeWidth
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                            },
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(rewards, key = { idx, _ -> idx }) { idx, (rawTitle, _) ->
                            val title = remember(rawTitle) { stripEmojis(rawTitle) }
                            val isClaimed = claimedSet.contains(idx.toString())
                            val reqXp = (idx + 1) * 30
                            val canClaim = userState.seasonPassXp >= reqXp && !isClaimed

                            // Level cells: equal height 134dp, uniform internal padding, 16dp rounded niches
                            AppleGlassNiche(
                                shape = RoundedCornerShape(16.dp),
                                backgroundColor = if (isClaimed) Color(0xCC060911) else GlassNicheBackground,
                                modifier = Modifier
                                    .width(130.dp)
                                    .height(134.dp)
                                    .padding(vertical = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = title,
                                            color = if (isClaimed) Text35 else Text100,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "$reqXp XP",
                                            color = AppleAccentBlueLight,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    val cellState = when {
                                        canClaim -> 2
                                        isClaimed -> 1
                                        else -> 0
                                    }
                                    AnimatedContent(
                                        targetState = cellState,
                                        transitionSpec = {
                                            (fadeIn(tween(200)) + scaleIn(initialScale = 0.88f))
                                                .togetherWith(fadeOut(tween(150)))
                                        },
                                        label = "season_cell_btn_$idx"
                                    ) { stateCode ->
                                        if (stateCode == 2) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(34.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(Color(0xFF34C759), Color(0xFF248A3D))
                                                        )
                                                    )
                                                    .border(
                                                        1.dp,
                                                        Brush.verticalGradient(
                                                            listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.25f))
                                                        ),
                                                        RoundedCornerShape(12.dp)
                                                    )
                                                    .liquidPress(
                                                        onClick = {
                                                            viewModel.claimSeasonPassTier(
                                                                tierIndex = idx,
                                                                onSuccess = { rewardMsg ->
                                                                    android.widget.Toast.makeText(
                                                                        context,
                                                                        "Получено: $rewardMsg",
                                                                        android.widget.Toast.LENGTH_SHORT
                                                                    ).show()
                                                                },
                                                                onError = { err ->
                                                                    android.widget.Toast.makeText(
                                                                        context,
                                                                        err,
                                                                        android.widget.Toast.LENGTH_SHORT
                                                                    ).show()
                                                                }
                                                            )
                                                        },
                                                        shape = RoundedCornerShape(12.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "Забрать награду",
                                                    color = Color.White,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 10.5.sp,
                                                    maxLines = 1,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        } else {
                                            val claimedFlag = stateCode == 1
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(28.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (claimedFlag) Color(0x2230D158) else White08)
                                                    .border(
                                                        1.dp,
                                                        if (claimedFlag) Color(0x4430D158) else Color.White.copy(alpha = 0.08f),
                                                        RoundedCornerShape(10.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (claimedFlag) "✓ Получено" else "Заперто",
                                                    fontSize = 10.5.sp,
                                                    color = if (claimedFlag) Color(0xFF30D158) else Text60,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Jobs Listing (sorted by career level progression)
        items(sortedJobs, key = { it.key }) { job ->
            val isLocked = userState.level < job.minLevel
            val hasLicenseError = job.licenseRequired != null && (
                (job.licenseRequired == "driver" && !userState.hasDriverLicense) ||
                (job.licenseRequired == "luxury" && !userState.hasLuxuryLicense)
            )

            // Calculate active cooldown and register ticker dependency to force recomposition every second
            val currentTicker = ticker
            val isOnCooldown = viewModel.isJobOnCooldown(job.key)
            val remainingSec = if (isOnCooldown) viewModel.getJobCooldownRemaining(job.key) else 0

            JobItemRow(
                job = job,
                isLocked = isLocked,
                hasLicenseError = hasLicenseError,
                isOnCooldown = isOnCooldown,
                remainingCooldown = remainingSec,
                onStartClick = {
                    if (isStartingJob || showActiveJobGame != null || viewModel.isJobOnCooldown(job.key)) {
                        return@JobItemRow
                    }
                    val cost = when (job.key) {
                        "car_wash" -> 10
                        "barista" -> 12
                        "taxi" -> 15
                        "mechanic" -> 20
                        "detailer" -> 18
                        "courier" -> 25
                        "security_vip" -> 24
                        "investor" -> 30
                        "realtor" -> 30
                        "evacuator" -> 32
                        "syndicate" -> 35
                        "art_curator" -> 35
                        "jeweler" -> 35
                        "racing_engineer" -> 38
                        "airline_pilot" -> 40
                        "it_architect" -> 45
                        "yacht_captain" -> 48
                        "space_director" -> 55
                        else -> 12
                    }
                    isStartingJob = true
                    scope.launch {
                        try {
                            if (viewModel.isJobOnCooldown(job.key) || showActiveJobGame != null) {
                                return@launch
                            }
                            val hasEnergy = viewModel.useEnergy(cost)
                            if (hasEnergy) {
                                showActiveJobGame = job
                            } else {
                                energyErrorRequired = cost
                                showEnergyErrorDialog = true
                            }
                        } finally {
                            isStartingJob = false
                        }
                    }
                }
            )
        }
    }

    // --- Energy Warning Dialog ---
    if (showEnergyErrorDialog) {
        GlassDialog(
            onDismissRequest = { showEnergyErrorDialog = false },
            type = GlassDialogType.INFO,
            title = "Недостаточно энергии!",
            text = "Для старта работы требуется: $energyErrorRequired энергии.\nУ вас сейчас: ${userState.energy} энергии.\n\nВы можете быстро пополнить энергию в магазине бустеров за игровые $, подождать авто-восстановления (+1 каждые 30 сек) или забрать Грант поддержки в Профиле.",
            confirmButton = {
                ApplePrimaryButton(
                    text = "Пополнить ⚡",
                    onClick = {
                        showEnergyErrorDialog = false
                        showEnergyShopDialog = true
                    }
                )
            },
            dismissButton = {
                AppleSecondaryButton(
                    text = "Позже",
                    onClick = { showEnergyErrorDialog = false }
                )
            }
        )
    }

    if (showEnergyShopDialog) {
        EnergyShopDialog(
            viewModel = viewModel,
            userState = userState,
            onDismissRequest = { showEnergyShopDialog = false }
        )
    }

    // --- Active Mini Game Popup Overlay ---
    if (showActiveJobGame != null) {
        val job = showActiveJobGame!!
        ModalOverlay(
            onDismissRequest = {},
            dismissOnBackPress = false
        ) {
            var entered by remember(job.key) { mutableStateOf(false) }
            LaunchedEffect(job.key) { entered = true }
            val backdropAlpha by animateFloatAsState(
                targetValue = if (entered) 1f else 0f,
                animationSpec = tween(240),
                label = "minigame_backdrop_alpha"
            )
            val cardScale by animateFloatAsState(
                targetValue = if (entered) 1f else 0.90f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
                label = "minigame_card_scale"
            )
            val cardOffsetY by animateFloatAsState(
                targetValue = if (entered) 0f else 28f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 340f),
                label = "minigame_card_offset"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xA8050812).copy(alpha = 0.62f * backdropAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .systemBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                AppleGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .graphicsLayer {
                            alpha = backdropAlpha
                            scaleX = cardScale
                            scaleY = cardScale
                            translationY = cardOffsetY
                        },
                    shape = RoundedCornerShape(28.dp),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.36f),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    when (job.key) {
                        "car_wash" -> CarWashGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "taxi" -> TaxiGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "mechanic" -> MechanicGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "courier" -> CourierGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "investor" -> InvestorGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "syndicate" -> SyndicateGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "detailer" -> DetailerGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "security_vip" -> SecurityVipGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "realtor" -> RealtorGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "jeweler" -> JewelerGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "airline_pilot" -> AirlinePilotGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "it_architect" -> ItArchitectGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "barista" -> BaristaGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "evacuator" -> EvacuatorGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "art_curator" -> ArtCuratorGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "racing_engineer" -> RacingEngineerGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "yacht_captain" -> YachtCaptainGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                        "space_director" -> SpaceDirectorGame(job = job, onFinish = { factor ->
                            viewModel.completeWork(job.key, factor)
                            showActiveJobGame = null
                        })
                    }
                }
            }
        }
    }
}

@Composable
fun JobItemRow(
    job: JobModel,
    isLocked: Boolean,
    hasLicenseError: Boolean,
    isOnCooldown: Boolean,
    remainingCooldown: Int,
    onStartClick: () -> Unit
) {
    AppleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        borderBrush = if (isLocked || hasLicenseError) Brush.linearGradient(listOf(White08, White08)) else AppleLiquidGlassBorder
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = job.name,
                        color = if (isLocked || hasLicenseError) Text60 else Text100,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = job.description,
                        color = Text60,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    )
                }

                // Reward Badge: Glass capsule with Green #30D158
                Box(
                    modifier = Modifier
                        .infoHint(
                            title = "Оплата за смену",
                            category = "Доход",
                            description = "Базовая ставка до учёта результата мини-игры, бонусов фракции, телефона и перерождения. Чем лучше вы пройдёте смену, тем выше итоговая выплата.",
                            icon = Icons.Default.AttachMoney,
                            accentColor = MoneyGreen,
                            metrics = listOf(
                                InfoHintMetric("База", "+${String.format("%,d", job.basePay)} $", MoneyGreen),
                                InfoHintMetric("Откат", "${job.cooldownSeconds} сек", AppleAccentBlueLight)
                            ),
                            shape = CircleShape,
                            enforceMinTouchTarget = false
                        )
                        .clip(CircleShape)
                        .background(MoneyGreen.copy(alpha = 0.16f))
                        .border(1.dp, MoneyGreen.copy(alpha = 0.40f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "+${String.format("%,d", job.basePay)} $",
                        color = MoneyGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            HorizontalDivider(color = White08, thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Level info
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.infoHint(
                            title = "Требуемый уровень: ${job.minLevel}",
                            category = "Работа",
                            description = "Эта профессия становится доступной по достижении ${job.minLevel}-го уровня игрока. Выполняйте доступные заказы, чтобы быстрее накопить опыт.",
                            icon = Icons.Default.Star,
                            accentColor = if (isLocked) AlertRed else AppleAccentBlueLight,
                            metrics = listOf(
                                InfoHintMetric("Нужно", "Lvl ${job.minLevel}", if (isLocked) AlertRed else MoneyGreen),
                                InfoHintMetric("Статус", if (isLocked) "Закрыто" else "Доступно", if (isLocked) AlertRed else MoneyGreen)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Уровень",
                            tint = if (isLocked) AlertRed else AppleAccentBlueLight,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Lvl ${job.minLevel}",
                            color = if (isLocked) AlertRed else Text85,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // XP info
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.infoHint(
                            title = "Награда опытом (+${job.xpReward} XP)",
                            category = "Опыт",
                            description = "После завершения смены вы получите опыт для повышения уровня. Чем выше уровень, тем больше профессий, выше максимум энергии и престижнее статус.",
                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                            accentColor = AppleAccentBlueLight,
                            metrics = listOf(
                                InfoHintMetric("За смену", "+${job.xpReward} XP", AppleAccentBlueLight)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = "Опыт",
                            tint = AppleAccentBlueLight,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "+${job.xpReward} XP",
                            color = Text85,
                            fontSize = 11.5.sp
                        )
                    }
                }

                // Action button or locked tags
                val actionMode = when {
                    isLocked -> 0
                    hasLicenseError -> 1
                    isOnCooldown -> 2
                    else -> 3
                }
                AnimatedContent(
                    targetState = actionMode,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.90f))
                            .togetherWith(fadeOut(tween(140)))
                    },
                    label = "job_action_state_${job.key}"
                ) { mode ->
                    when (mode) {
                        0 -> Box(
                            modifier = Modifier
                                .infoHint(
                                    title = "Работа пока закрыта",
                                    category = "Доступ",
                                    description = "Чтобы открыть «${job.name}», повысьте уровень до ${job.minLevel}. Зарабатывайте опыт на открытых работах и в бизнесе.",
                                    icon = Icons.Default.Lock,
                                    accentColor = AlertRed,
                                    metrics = listOf(
                                        InfoHintMetric("Нужен уровень", "${job.minLevel}", AlertRed)
                                    ),
                                    shape = CircleShape
                                )
                                .clip(CircleShape)
                                .background(AlertRed.copy(alpha = 0.14f))
                                .border(1.dp, AlertRed.copy(alpha = 0.35f), CircleShape)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Закрыто",
                                color = AlertRed,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        1 -> Box(
                            modifier = Modifier
                                .infoHint(
                                    title = "Требуется лицензия",
                                    category = "Документы",
                                    description = "Для этой работы нужна специальная лицензия или сертификат. Приобрести нужный документ можно в разделе «Магазин» → лицензии/обучение.",
                                    icon = Icons.Default.Badge,
                                    accentColor = AlertRed,
                                    shape = CircleShape
                                )
                                .clip(CircleShape)
                                .background(AlertRed.copy(alpha = 0.14f))
                                .border(1.dp, AlertRed.copy(alpha = 0.35f), CircleShape)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Нет лицензии",
                                color = AlertRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        2 -> Box(
                            modifier = Modifier
                                .infoHint(
                                    title = "Перерыв между сменами",
                                    category = "Откат",
                                    description = "После каждой смены нужен небольшой отдых перед следующим запуском. Фракция «IT-Альянс 'Монолит'» ускоряет перезарядку всех работ на 25%.",
                                    icon = Icons.Default.Schedule,
                                    accentColor = AttentionOrange,
                                    metrics = listOf(
                                        InfoHintMetric("Осталось", "${remainingCooldown} сек", AttentionOrange)
                                    ),
                                    shape = CircleShape
                                )
                                .clip(CircleShape)
                                .background(White08)
                                .border(1.dp, AppleLiquidGlassBorder, CircleShape)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Откат ${remainingCooldown}с",
                                color = Text60,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        else -> ApplePrimaryButton(
                            text = "Начать",
                            enabled = !isOnCooldown && !isLocked && !hasLicenseError,
                            onClick = onStartClick,
                            modifier = Modifier.defaultMinSize(minWidth = 104.dp, minHeight = 42.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

// ================= MINI GAMES =================

// 1. Car Wash: Clicker Game
@Composable
fun CarWashGame(job: JobModel, onFinish: (Double) -> Unit) {
    var clickCount by remember { mutableStateOf(0) }
    var isCompleted by remember { mutableStateOf(false) }
    val maxClicks = 12
    val animScale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val animatedRing by animateFloatAsState(
        targetValue = clickCount.toFloat() / maxClicks.toFloat(),
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f),
        label = "car_wash_ring"
    )
    val carTint by animateColorAsState(
        targetValue = when {
            clickCount < 4 -> Color(0xFF8D6E63)
            clickCount < 9 -> Color(0xFF90A4AE)
            else -> NeonGreen
        },
        animationSpec = tween(240),
        label = "car_wash_tint"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Text(
            text = "АВТОМОЙКА",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Отмойте грязную машину! Нажмите по ней быстро ${maxClicks - clickCount} раз.",
            color = TextLight,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Box(
            modifier = Modifier
                .size(220.dp)
                .clip(CircleShape)
                .clickable(enabled = !isCompleted) {
                    if (!isCompleted && clickCount < maxClicks) {
                        clickCount++
                        scope.launch {
                            animScale.animateTo(0.84f, tween(55))
                            animScale.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 420f))
                        }
                        if (clickCount >= maxClicks) {
                            isCompleted = true
                            onFinish(1.0)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                progress = { animatedRing },
                modifier = Modifier.size(196.dp),
                color = NeonGreen,
                strokeWidth = 7.dp,
                trackColor = SteelGray
            )

            Icon(
                imageVector = Icons.Default.DirectionsCar,
                contentDescription = "Car",
                tint = carTint,
                modifier = Modifier
                    .size(104.dp)
                    .graphicsLayer {
                        scaleX = animScale.value
                        scaleY = animScale.value
                    }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Грязь: ${((maxClicks - clickCount).toFloat() / maxClicks.toFloat() * 100).toInt()}%",
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

// 2. Taxi: Timing Target Game
@Composable
fun TaxiGame(job: JobModel, onFinish: (Double) -> Unit) {
    var pointerProgress by remember { mutableStateOf(0f) }
    var movingForward by remember { mutableStateOf(true) }
    var hasStopped by remember { mutableStateOf(false) }
    var factorResult by remember { mutableStateOf(0.0) }

    LaunchedEffect(hasStopped) {
        if (!hasStopped) {
            while (true) {
                delay(12)
                if (movingForward) {
                    pointerProgress += 0.035f
                    if (pointerProgress >= 1f) {
                        pointerProgress = 1f
                        movingForward = false
                    }
                } else {
                    pointerProgress -= 0.035f
                    if (pointerProgress <= 0f) {
                        pointerProgress = 0f
                        movingForward = true
                    }
                }
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Text(
            text = "СЛУЖБА ТАКСИ",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Нажмите на тормоз в ЗЕЛЕНОЙ зоне реакции!",
            color = TextLight,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Reaction Bar
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(GlassNicheBackground)
                .border(1.dp, AppleLiquidGlassBorder, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.CenterStart
        ) {
            val pointerWidth = 7.dp
            val travelPx = with(androidx.compose.ui.platform.LocalDensity.current) {
                (maxWidth - pointerWidth).coerceAtLeast(0.dp).toPx()
            }

            // Target Green zone (from 42% to 58%)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.16f)
                    .align(Alignment.Center)
                    .background(NeonGreen.copy(alpha = 0.78f))
            )

            // Current sliding pointer (GPU translationX)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(pointerWidth)
                    .graphicsLayer {
                        translationX = travelPx * pointerProgress
                    }
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        AnimatedContent(
            targetState = hasStopped,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.90f, animationSpec = Motion.bouncySpec()))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "taxi_state_anim"
        ) { stopped ->
            if (!stopped) {
                ApplePrimaryButton(
                    text = "ТОРМОЗ!",
                    onClick = {
                        hasStopped = true
                        val diff = kotlin.math.abs(pointerProgress - 0.5f)
                        factorResult = if (diff < 0.08f) {
                            1.2
                        } else if (diff < 0.20f) {
                            0.8
                        } else {
                            0.2
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                val rating = if (factorResult >= 1.1) "ИДЕАЛЬНО (x1.2)!" else if (factorResult >= 0.7) "ХОРОШО (x0.8)" else "ПЛОХО (x0.2)"
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = rating,
                        color = if (factorResult >= 1.0) NeonGreen else AlertRed,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    ApplePrimaryButton(
                        text = "Завершить заказ",
                        onClick = { onFinish(factorResult) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

// 3. Mechanic: Simon Sequence Game
@Composable
fun MechanicGame(job: JobModel, onFinish: (Double) -> Unit) {
    val sequence = remember { listOf("RED", "GREEN", "BLUE").shuffled() }
    val playerInput = remember { mutableStateListOf<String>() }
    var step by remember { mutableStateOf("MEMORIZE") } // MEMORIZE, INPUT, SUCCESS, FAIL

    LaunchedEffect(Unit) {
        delay(2000)
        step = "INPUT"
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Text(
            text = "АВТОМЕХАНИК",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.90f))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "mechanic_step_anim"
        ) { currentStep ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                when (currentStep) {
                    "MEMORIZE" -> {
                        Text(
                            text = "Запомните последовательность ремонта:",
                            color = Color.White,
                            fontSize = 14.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            sequence.forEach { color ->
                                val c = if (color == "RED") AlertRed else if (color == "GREEN") NeonGreen else Color(0xFF0A84FF)
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(c)
                                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                )
                            }
                        }
                    }
                    "INPUT" -> {
                        Text(
                            text = "Повторите последовательность нажатием на кнопки:",
                            color = Color.White,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            listOf("RED", "GREEN", "BLUE").forEach { colorName ->
                                val c = if (colorName == "RED") AlertRed else if (colorName == "GREEN") NeonGreen else Color(0xFF0A84FF)
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .liquidPress(
                                            onClick = {
                                                playerInput.add(colorName)
                                                val currentIdx = playerInput.size - 1
                                                if (playerInput[currentIdx] != sequence[currentIdx]) {
                                                    step = "FAIL"
                                                } else if (playerInput.size == sequence.size) {
                                                    step = "SUCCESS"
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(c)
                                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                )
                            }
                        }
                        Text(
                            text = "Введено: ${playerInput.size}/${sequence.size}",
                            color = TextMuted
                        )
                    }
                    "SUCCESS" -> {
                        Text(
                            text = "РЕМОНТ ВЫПОЛНЕН УСПЕШНО!",
                            color = NeonGreen,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        ApplePrimaryButton(
                            text = "Получить оплату (x1.1)",
                            onClick = { onFinish(1.1) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    else -> {
                        Text(
                            text = "ОШИБКА ПРИ СБОРКЕ!",
                            color = AlertRed,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        AppleSecondaryButton(
                            text = "Завершить со штрафом (x0.3)",
                            onClick = { onFinish(0.3) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

// 4. Courier: Choice and risk progress Game
@Composable
fun CourierGame(job: JobModel, onFinish: (Double) -> Unit) {
    var phase by remember { mutableStateOf("DELIVERING") } // DELIVERING, CHOICE, SUCCESS, AMBUSH
    var progress by remember { mutableStateOf(0f) }
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 100, easing = LinearEasing),
        label = "courier_progress"
    )

    LaunchedEffect(phase) {
        if (phase == "DELIVERING") {
            while (progress < 1.0f) {
                delay(80)
                progress += 0.02f
                if (progress >= 0.5f && phase == "DELIVERING") {
                    phase = "CHOICE"
                    break
                }
            }
        } else if (phase == "FINISHING") {
            while (progress < 1.0f) {
                delay(80)
                progress += 0.02f
            }
            phase = "SUCCESS"
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Text(
            text = "ДОСТАВКА ГРУЗА",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        AnimatedContent(
            targetState = if (phase == "FINISHING") "DELIVERING" else phase,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.92f))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "courier_phase_anim"
        ) { activePhase ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                when (activePhase) {
                    "DELIVERING" -> {
                        Text(text = "Груз транспортируется...", color = Color.White)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(White08)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = animProgress.coerceAtLeast(0.02f)
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(MaterialTheme.colorScheme.primary.lighten(0.25f), MaterialTheme.colorScheme.primary)
                                        )
                                    )
                            )
                        }
                    }
                    "CHOICE" -> {
                        Text(
                            text = "ВНИМАНИЕ! Полицейский патруль впереди!",
                            color = AlertRed,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Выберите стратегию доставки:",
                            color = TextMuted,
                            fontSize = 13.sp
                        )

                        AppleSecondaryButton(
                            text = "Объезд (безопасно, -30% оплаты)",
                            onClick = { phase = "FINISHING" },
                            modifier = Modifier.fillMaxWidth()
                        )

                        ApplePrimaryButton(
                            text = "Идти на прорыв (20% риск провала, полный куш)",
                            onClick = {
                                if (Random.nextInt(100) < 20) {
                                    phase = "AMBUSH"
                                } else {
                                    phase = "FINISHING"
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    "SUCCESS" -> {
                        Text(
                            text = "ДОСТАВКА ВЫПОЛНЕНА!",
                            color = NeonGreen,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        ApplePrimaryButton(
                            text = "Забрать оплату",
                            onClick = { onFinish(1.0) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    else -> {
                        Text(
                            text = "Груз перехвачен и конфискован!",
                            color = AlertRed,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        ApplePrimaryButton(
                            text = "Завершить (0 $)",
                            onClick = { onFinish(0.0) },
                            destructive = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

// 5. Investor: Crypto Trade Chart Canvas Game
@Composable
fun InvestorGame(job: JobModel, onFinish: (Double) -> Unit) {
    val points = remember { mutableStateListOf<Float>() }
    var currentMultiplier by remember { mutableStateOf(1.0f) }
    var isRunning by remember { mutableStateOf(true) }
    var finishedStatus by remember { mutableStateOf("IDLE") } // CLAIMED, CRASHED
    val statusColor by animateColorAsState(
        targetValue = if (finishedStatus == "CRASHED") AlertRed else NeonGreen,
        animationSpec = tween(220),
        label = "investor_color"
    )

    LaunchedEffect(isRunning) {
        if (isRunning) {
            points.add(100f)
            while (isRunning) {
                delay(200)
                val last = points.last()
                val trend = Random.nextFloat() * 16f - 6f
                val next = (last - trend).coerceIn(10f, 280f)
                points.add(next)
                if (points.size > 60) {
                    points.removeAt(0)
                }

                currentMultiplier = (currentMultiplier + 0.05f + (currentMultiplier * 0.01f)).coerceAtMost(5.0f)

                if (currentMultiplier > 1.5f && Random.nextInt(100) < 5) {
                    isRunning = false
                    finishedStatus = "CRASHED"
                }
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Text(
            text = "БИРЖЕВОЙ ИНВЕСТОР",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Следите за курсом и продайте активы вовремя!",
            color = TextLight,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(GlassNicheBackground)
                .border(1.dp, AppleLiquidGlassBorder, RoundedCornerShape(16.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (points.size > 1) {
                    val path = Path()
                    val stepX = size.width / points.size
                    path.moveTo(0f, points[0])
                    for (i in 1 until points.size) {
                        path.lineTo(i * stepX, points[i])
                    }
                    drawPath(
                        path = path,
                        color = statusColor,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    val endX = (points.size - 1) * stepX
                    val endY = points.last()
                    drawCircle(color = statusColor.copy(alpha = 0.28f), radius = 10.dp.toPx(), center = Offset(endX, endY))
                    drawCircle(color = statusColor, radius = 4.dp.toPx(), center = Offset(endX, endY))
                }
            }

            Text(
                text = String.format("%.2fx", currentMultiplier),
                color = statusColor,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
            )
        }

        val stateKey = when {
            isRunning -> 0
            finishedStatus == "CLAIMED" -> 1
            else -> 2
        }
        AnimatedContent(
            targetState = stateKey,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.90f))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "investor_action_anim"
        ) { state ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                when (state) {
                    0 -> ApplePrimaryButton(
                        text = "ПРОДАТЬ АКТИВЫ",
                        onClick = {
                            isRunning = false
                            finishedStatus = "CLAIMED"
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    1 -> {
                        Text(
                            text = "Успешная сделка!",
                            color = NeonGreen,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        ApplePrimaryButton(
                            text = "Получить выплату",
                            onClick = { onFinish(currentMultiplier.toDouble()) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    else -> {
                        Text(
                            text = "РЫНОК РУХНУЛ! Активы обесценились.",
                            color = AlertRed,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        AppleSecondaryButton(
                            text = "Зафиксировать убыток (x0.1)",
                            onClick = { onFinish(0.1) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

// 6. Syndicate Game: Simple click-and-wait simulation
@Composable
fun SyndicateGame(job: JobModel, onFinish: (Double) -> Unit) {
    var currentCarIndex by remember { mutableStateOf(1) } // 1, 2, 3
    var successfullyDeliveredCount by remember { mutableStateOf(0) }
    var totalMultiplier by remember { mutableStateOf(0.2) }
    var gameState by remember { mutableStateOf("START_CAR") }
    var progress by remember { mutableStateOf(0f) }
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 100, easing = LinearEasing),
        label = "syndicate_progress"
    )
    var currentChallengeText by remember { mutableStateOf("") }
    var choice1Text by remember { mutableStateOf("") }
    var choice2Text by remember { mutableStateOf("") }
    var choice1SuccessChance by remember { mutableStateOf(0) }
    var choice1RewardFactor by remember { mutableStateOf(0.5) }
    var choice2SuccessChance by remember { mutableStateOf(0) }
    var choice2RewardFactor by remember { mutableStateOf(0.5) }

    var escapeOutcomeSuccess by remember { mutableStateOf(true) }
    var escapeOutcomeReward by remember { mutableStateOf(0.5) }
    var resultText by remember { mutableStateOf("") }

    val challenges = remember {
        listOf(
            Triple("Сканирование рентгеном", "Дать взятку инспектору (-15% прибыли)", "Использовать свинцовый экран (50% шанс)"),
            Triple("Погоня полицейского вертолета", "Активировать генератор помех (75% шанс)", "Спрятаться под мостом (40% шанс)"),
            Triple("Проверка номеров кузова", "Подделать базу данных таможни (60% шанс)", "Подкупить дежурного (-20% прибыли)")
        )
    }

    LaunchedEffect(gameState) {
        if (gameState == "ESCAPING") {
            progress = 0f
            while (progress < 1.0f) {
                delay(80)
                progress += 0.05f
            }
            if (escapeOutcomeSuccess) {
                successfullyDeliveredCount++
                totalMultiplier += escapeOutcomeReward
                resultText = "УСПЕХ! Автомобиль успешно доставлен на склад синдиката."
            } else {
                resultText = "ПРОВАЛ! Автомобиль конфискован полицией на границе."
            }
            gameState = "RESULT"
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Text(
            text = "СИНДИКАТ: ИМПОРТ",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Партия элитных гиперкаров на границе. Доставьте их все!",
            color = TextLight,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )

        AppleGlassNiche(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Машина: $currentCarIndex из 3", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Множитель: ${String.format("%.2f", totalMultiplier)}x", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }

        AnimatedContent(
            targetState = gameState,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.92f))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "syndicate_state_anim"
        ) { state ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                when (state) {
                    "START_CAR" -> {
                        Text(
                            text = "Подготовка гиперкара №$currentCarIndex к прорыву через таможню...",
                            color = TextLight,
                            textAlign = TextAlign.Center,
                            fontSize = 14.sp
                        )
                        ApplePrimaryButton(
                            text = "Начать прорыв",
                            onClick = {
                                val challenge = challenges[(currentCarIndex - 1) % challenges.size]
                                currentChallengeText = challenge.first
                                choice1Text = challenge.second
                                choice2Text = challenge.third
                                if (currentCarIndex == 1) {
                                    choice1SuccessChance = 100
                                    choice1RewardFactor = 0.35
                                    choice2SuccessChance = 50
                                    choice2RewardFactor = 0.50
                                } else if (currentCarIndex == 2) {
                                    choice1SuccessChance = 75
                                    choice1RewardFactor = 0.50
                                    choice2SuccessChance = 40
                                    choice2RewardFactor = 0.50
                                } else {
                                    choice1SuccessChance = 60
                                    choice1RewardFactor = 0.50
                                    choice2SuccessChance = 100
                                    choice2RewardFactor = 0.30
                                }
                                gameState = "CHALLENGE"
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    "CHALLENGE" -> {
                        Text(
                            text = "ПРЕПЯТСТВИЕ: $currentChallengeText",
                            color = AlertRed,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Выберите способ преодоления преграды:",
                            color = TextLight,
                            fontSize = 13.sp
                        )

                        AppleSecondaryButton(
                            text = choice1Text,
                            onClick = {
                                escapeOutcomeSuccess = (Random.nextInt(100) < choice1SuccessChance)
                                escapeOutcomeReward = choice1RewardFactor
                                gameState = "ESCAPING"
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        ApplePrimaryButton(
                            text = choice2Text,
                            onClick = {
                                escapeOutcomeSuccess = (Random.nextInt(100) < choice2SuccessChance)
                                escapeOutcomeReward = choice2RewardFactor
                                gameState = "ESCAPING"
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    "ESCAPING" -> {
                        Text(text = "Транспортировка в процессе...", color = Color.White)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(White08)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = animProgress.coerceAtLeast(0.02f)
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(MaterialTheme.colorScheme.primary.lighten(0.25f), MaterialTheme.colorScheme.primary)
                                        )
                                    )
                            )
                        }
                    }
                    "RESULT" -> {
                        Text(
                            text = resultText,
                            color = if (escapeOutcomeSuccess) NeonGreen else AlertRed,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        ApplePrimaryButton(
                            text = if (currentCarIndex < 3) "Перейти к следующей машине" else "Показать итоги операции",
                            onClick = {
                                if (currentCarIndex < 3) {
                                    currentCarIndex++
                                    gameState = "START_CAR"
                                } else {
                                    gameState = "GAME_OVER"
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    else -> {
                        Text(
                            text = "ОПЕРАЦИЯ ЗАВЕРШЕНА!",
                            color = NeonGreen,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Успешно доставлено машин: $successfullyDeliveredCount из 3\nИтоговый множитель: ${String.format("%.2f", totalMultiplier)}x",
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )
                        ApplePrimaryButton(
                            text = "Забрать выручку",
                            onClick = { onFinish(totalMultiplier) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// НОВЫЕ ПРОФЕССИИ И МИНИ-ИГРЫ
// ============================================================================

@Composable
fun DetailerGame(job: JobModel, onFinish: (Double) -> Unit) {
    val zones = remember { listOf("Капот", "Крыша", "Двери", "Бампер", "Диски", "Оптика") }
    var stage by remember { mutableIntStateOf(0) } // 0=Пена, 1=Полировка, 2=Керамика
    var completedZones by remember { mutableStateOf(setOf<Int>()) }
    var timeLeft by remember { mutableIntStateOf(16) }
    var perfectStages by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (timeLeft > 0 && !finished) {
            delay(1000)
            timeLeft--
        }
        finished = true
    }

    val stageNames = listOf("1. Активная пена", "2. Абразивная полировка", "3. Защитная керамика")
    val stageColor by animateColorAsState(
        targetValue = when (stage) {
            0 -> Color(0xFF5AC8FA)
            1 -> Color(0xFFFFD60A)
            else -> Color(0xFF30D158)
        },
        animationSpec = tween(260),
        label = "detailer_stage_color"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(job.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Время: $timeLeft сек • Этапов готово: $perfectStages/3", color = TextMuted, fontSize = 13.sp)

        AnimatedContent(
            targetState = finished,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.90f))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "detailer_finish_anim"
        ) { isDoneScreen ->
            if (!isDoneScreen) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = stage,
                        transitionSpec = {
                            (fadeIn(tween(200)) + scaleIn(initialScale = 0.92f))
                                .togetherWith(fadeOut(tween(140)))
                        },
                        label = "detailer_stage_label"
                    ) { curStage ->
                        Text(
                            text = stageNames.getOrElse(curStage) { "" },
                            color = stageColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text("Нажмите на каждую зону кузова для обработки:", color = TextLight, fontSize = 12.sp)

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        zones.chunked(2).forEachIndexed { rowIdx, pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEachIndexed { colIdx, label ->
                                    val idx = rowIdx * 2 + colIdx
                                    val isDone = completedZones.contains(idx)
                                    val zoneBg by animateColorAsState(
                                        targetValue = if (isDone) stageColor.copy(alpha = 0.25f) else GlassNicheBackground,
                                        animationSpec = tween(200),
                                        label = "detail_zone_bg_$idx"
                                    )
                                    val zoneBorder by animateColorAsState(
                                        targetValue = if (isDone) stageColor else Color.White.copy(alpha = 0.16f),
                                        animationSpec = tween(200),
                                        label = "detail_zone_bd_$idx"
                                    )
                                    val zoneScale by animateFloatAsState(
                                        targetValue = if (isDone) 0.97f else 1f,
                                        animationSpec = Motion.bouncySpec(),
                                        label = "detail_zone_scale_$idx"
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp)
                                            .graphicsLayer {
                                                scaleX = zoneScale
                                                scaleY = zoneScale
                                            }
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(enabled = !isDone) {
                                                val updated = completedZones + idx
                                                if (updated.size >= zones.size) {
                                                    perfectStages++
                                                    if (stage < 2) {
                                                        stage++
                                                        completedZones = emptySet()
                                                    } else {
                                                        finished = true
                                                    }
                                                } else {
                                                    completedZones = updated
                                                }
                                            },
                                        color = zoneBg,
                                        border = BorderStroke(1.dp, zoneBorder),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (isDone) "✓ $label" else label,
                                                color = if (isDone) stageColor else Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val mult = (0.6 + perfectStages * 0.3).coerceIn(0.6, 1.5)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (perfectStages >= 3) "ИДЕАЛЬНЫЙ БЛЕСК!" else "РАБОТА СДАНА",
                        color = if (perfectStages >= 2) NeonGreen else GoldAccent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Оценка детейлинга: ${String.format("%.2f", mult)}x",
                        color = Color.White,
                        fontSize = 15.sp
                    )
                    ApplePrimaryButton(
                        text = "Забрать оплату",
                        onClick = { onFinish(mult) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun SecurityVipGame(job: JobModel, onFinish: (Double) -> Unit) {
    var lane by remember { mutableIntStateOf(1) } // 0, 1, 2
    var obstacleLane by remember { mutableIntStateOf(Random.nextInt(3)) }
    var checkpoint by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    LaunchedEffect(finished) {
        while (!finished && checkpoint < 10) {
            delay(950)
            if (lane == obstacleLane) {
                hits++
            }
            checkpoint++
            if (checkpoint >= 10) {
                finished = true
            } else {
                obstacleLane = Random.nextInt(3)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(job.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Участок трассы: $checkpoint/10 • Помех: $hits", color = TextMuted, fontSize = 13.sp)

        AnimatedContent(
            targetState = finished,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.90f))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "security_vip_finish"
        ) { isDone ->
            if (!isDone) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Перестраивайте кортеж в свободную полосу!", color = TextLight, fontSize = 13.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf("Левая", "Центр", "Правая").forEachIndexed { idx, label ->
                            val hasCar = lane == idx
                            val hasObstacle = obstacleLane == idx
                            val laneBg by animateColorAsState(
                                targetValue = when {
                                    hasCar && hasObstacle -> AlertRed.copy(alpha = 0.28f)
                                    hasObstacle -> Color(0x33FF9F0A)
                                    hasCar -> AppleAccentBlue.copy(alpha = 0.25f)
                                    else -> GlassNicheBackground
                                },
                                animationSpec = tween(200),
                                label = "vip_lane_bg_$idx"
                            )
                            val laneBorder by animateColorAsState(
                                targetValue = when {
                                    hasCar -> AppleAccentBlueLight
                                    hasObstacle -> Color(0xFFFF9F0A)
                                    else -> Color.White.copy(alpha = 0.18f)
                                },
                                animationSpec = tween(200),
                                label = "vip_lane_bd_$idx"
                            )
                            val carScale by animateFloatAsState(
                                targetValue = if (hasCar) 1.04f else 0.98f,
                                animationSpec = Motion.bouncySpec(),
                                label = "vip_car_scale_$idx"
                            )
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(140.dp)
                                    .graphicsLayer {
                                        scaleX = carScale
                                        scaleY = carScale
                                    },
                                color = laneBg,
                                border = BorderStroke(1.5.dp, laneBorder),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(8.dp),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(if (hasObstacle) "⚠️ ЗАТОР" else "Свободно", color = if (hasObstacle) Color(0xFFFF9F0A) else TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(label, color = Color.White, fontSize = 12.sp)
                                    Text(if (hasCar) "🚙 VIP" else "—", color = if (hasCar) Color.White else TextMuted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppleSecondaryButton(
                            text = "◄ Влево",
                            onClick = { if (lane > 0) lane-- },
                            modifier = Modifier.weight(1f)
                        )
                        ApplePrimaryButton(
                            text = "Вправо ►",
                            onClick = { if (lane < 2) lane++ },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                val mult = (1.6 - hits * 0.18).coerceIn(0.6, 1.6)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("МАРШРУТ ПРОЙДЕН", color = if (hits <= 2) NeonGreen else GoldAccent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Множитель безопасности: ${String.format("%.2f", mult)}x", color = Color.White, fontSize = 15.sp)
                    ApplePrimaryButton(
                        text = "Завершить смену",
                        onClick = { onFinish(mult) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun RealtorGame(job: JobModel, onFinish: (Double) -> Unit) {
    val scenarios = remember {
        listOf(
            Triple("Клиент ищет тихий пентхаус с лифтом в паркинг.", "Сделать акцент на приватности и личном паркинге", "Предложить торг и базовый вариант"),
            Triple("Инвестор оценивает доходность аренды апартаментов.", "Показать расчёт годовой прибыли 11%", "Похвалить цвет фасада здания"),
            Triple("Покупатель просит быструю сделку за наличные.", "Подготовить VIP-договор с оформлением за 1 день", "Отложить встречу на следующую неделю")
        )
    }
    var step by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(job.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.92f))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "realtor_step_anim"
        ) { curStep ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (curStep < scenarios.size) {
                    val (prompt, goodOpt, weakOpt) = scenarios[curStep]
                    val swapOrder = remember(curStep) { Random.nextBoolean() }
                    Text("Сделка ${curStep + 1} из ${scenarios.size}", color = GoldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    AppleGlassNiche(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Text(
                            text = prompt,
                            color = Color.White,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val options = if (swapOrder) listOf(goodOpt to true, weakOpt to false) else listOf(weakOpt to false, goodOpt to true)
                    options.forEach { (text, isBest) ->
                        ApplePrimaryButton(
                            text = text,
                            onClick = {
                                if (isBest) score++
                                step++
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    val mult = (0.7 + score * 0.3).coerceIn(0.7, 1.6)
                    Text("ПЕРЕГОВОРЫ ЗАВЕРШЕНЫ", color = NeonGreen, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Закрыто удачных этапов: $score/3\nКомиссия: ${String.format("%.2f", mult)}x", color = Color.White, textAlign = TextAlign.Center)
                    ApplePrimaryButton(
                        text = "Получить комиссию",
                        onClick = { onFinish(mult) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun JewelerGame(job: JobModel, onFinish: (Double) -> Unit) {
    val lots = remember {
        listOf(
            Triple("Бриллиант 3.2 ct (VVS1)", "Огранка идеальная, лазерный номер сертификата совпадает с GIA.", true),
            Triple("Хронограф Royal Oak", "Неровный шаг секундной стрелки и ошибка гравировки корпуса.", false),
            Triple("Изумруд Колумбия 4.0 ct", "Природные включения, подтверждённый сертификат лаборатории.", true),
            Triple("Колье «Империя»", "Вес изделия на 14 г ниже нормы золота 750 пробы.", false)
        )
    }
    var index by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(job.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        AnimatedContent(
            targetState = index,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.92f))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "jeweler_lot_anim"
        ) { curIndex ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (curIndex < lots.size) {
                    val (title, details, isReal) = lots[curIndex]
                    Text("Лот ${curIndex + 1} из ${lots.size}", color = GoldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    AppleGlassNiche(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(details, color = TextLight, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        ApplePrimaryButton(
                            text = "Оригинал",
                            onClick = {
                                if (isReal) correct++
                                index++
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ApplePrimaryButton(
                            text = "Подделка",
                            onClick = {
                                if (!isReal) correct++
                                index++
                            },
                            destructive = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    val mult = (0.6 + correct * 0.25).coerceIn(0.6, 1.6)
                    Text("ЭКСПЕРТИЗА ЗАВЕРШЕНА", color = if (correct >= 3) NeonGreen else GoldAccent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Точных оценок: $correct/${lots.size} • Множитель: ${String.format("%.2f", mult)}x", color = Color.White)
                    ApplePrimaryButton(
                        text = "Забрать гонорар",
                        onClick = { onFinish(mult) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun AirlinePilotGame(job: JobModel, onFinish: (Double) -> Unit) {
    var altitude by remember { mutableFloatStateOf(0.5f) } // 0..1, target 0.35..0.65
    var inZoneTicks by remember { mutableIntStateOf(0) }
    var elapsedTicks by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    val animAltitude by animateFloatAsState(
        targetValue = altitude.coerceIn(0.03f, 1f),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 280f),
        label = "pilot_altitude"
    )
    val isSafe = altitude in 0.33f..0.67f
    val trackColor by animateColorAsState(
        targetValue = if (isSafe) NeonGreen else AlertRed,
        animationSpec = tween(220),
        label = "pilot_track_color"
    )

    LaunchedEffect(Unit) {
        while (elapsedTicks < 24 && !finished) {
            delay(400)
            val gust = (Random.nextFloat() - 0.5f) * 0.16f
            altitude = (altitude + gust).coerceIn(0.05f, 0.95f)
            if (altitude in 0.33f..0.67f) {
                inZoneTicks++
            }
            elapsedTicks++
        }
        finished = true
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(job.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        AnimatedContent(
            targetState = finished,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.90f))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "pilot_finish_anim"
        ) { isDone ->
            if (!isDone) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Удерживайте эшелон 33–67% ($elapsedTicks/24)", color = trackColor, fontWeight = FontWeight.Bold)
                    Text("Текущая высота: ${(altitude * 100).toInt()}%", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(CircleShape)
                            .background(White08)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = animAltitude
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                }
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(trackColor.lighten(0.2f), trackColor)))
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        AppleSecondaryButton(
                            text = "▼ Снизиться",
                            onClick = { altitude = (altitude - 0.12f).coerceIn(0.05f, 0.95f) },
                            modifier = Modifier.weight(1f)
                        )
                        ApplePrimaryButton(
                            text = "▲ Набрать высоту",
                            onClick = { altitude = (altitude + 0.12f).coerceIn(0.05f, 0.95f) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                val mult = (0.6 + (inZoneTicks / 24.0)).coerceIn(0.6, 1.6)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ПОСАДКА ВЫПОЛНЕНА", color = NeonGreen, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Стабильность полёта: $inZoneTicks/24 • Множитель: ${String.format("%.2f", mult)}x", color = Color.White)
                    ApplePrimaryButton(
                        text = "Завершить рейс",
                        onClick = { onFinish(mult) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun ItArchitectGame(job: JobModel, onFinish: (Double) -> Unit) {
    var apiLoad by remember { mutableIntStateOf(40) }
    var authLoad by remember { mutableIntStateOf(35) }
    var nodeLoad by remember { mutableIntStateOf(45) }
    var ticks by remember { mutableIntStateOf(0) }
    var balancedClicks by remember { mutableIntStateOf(0) }
    var overheats by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (ticks < 20 && !finished) {
            delay(500)
            apiLoad = (apiLoad + Random.nextInt(6, 18)).coerceAtMost(100)
            authLoad = (authLoad + Random.nextInt(5, 16)).coerceAtMost(100)
            nodeLoad = (nodeLoad + Random.nextInt(7, 20)).coerceAtMost(100)
            if (apiLoad >= 95 || authLoad >= 95 || nodeLoad >= 95) {
                overheats++
            }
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
        Text(job.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        AnimatedContent(
            targetState = finished,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.90f))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "it_arch_finish_anim"
        ) { isDone ->
            if (!isDone) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Сбрасывайте нагрузку с перегруженных узлов ($ticks/20)", color = TextMuted, fontSize = 13.sp)
                    listOf(
                        Triple("API Gateway", apiLoad) { apiLoad = (apiLoad - 35).coerceAtLeast(15); balancedClicks++ },
                        Triple("Auth Cluster", authLoad) { authLoad = (authLoad - 35).coerceAtLeast(15); balancedClicks++ },
                        Triple("Blockchain Node", nodeLoad) { nodeLoad = (nodeLoad - 35).coerceAtLeast(15); balancedClicks++ }
                    ).forEach { (title, load, onReset) ->
                        val isHot = load >= 75
                        val animLoad by animateFloatAsState(
                            targetValue = (load / 100f).coerceIn(0.02f, 1f),
                            animationSpec = spring(dampingRatio = 0.84f, stiffness = 280f),
                            label = "it_load_$title"
                        )
                        val nodeColor by animateColorAsState(
                            targetValue = if (isHot) AlertRed else AppleAccentBlueLight,
                            animationSpec = tween(220),
                            label = "it_color_$title"
                        )
                        val borderColor by animateColorAsState(
                            targetValue = if (isHot) AlertRed else AppleAccentBlue.copy(alpha = 0.45f),
                            animationSpec = tween(220),
                            label = "it_border_$title"
                        )
                        Surface(
                            color = GlassNicheBackground,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("$title • $load%", color = if (isHot) AlertRed else Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(White08)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth()
                                                .graphicsLayer {
                                                    scaleX = animLoad
                                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                                }
                                                .clip(CircleShape)
                                                .background(nodeColor)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                ApplePrimaryButton(
                                    text = "Баланс",
                                    onClick = { onReset() },
                                    destructive = isHot,
                                    fontSize = 12.sp,
                                    minHeight = 38.dp,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                val mult = (0.7 + (balancedClicks * 0.06) - (overheats * 0.1)).coerceIn(0.6, 1.7)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("КЛАСТЕР СТАБИЛИЗИРОВАН", color = NeonGreen, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Перегрузок: $overheats • Оптимизаций: $balancedClicks\nИтог: ${String.format("%.2f", mult)}x", color = Color.White, textAlign = TextAlign.Center)
                    ApplePrimaryButton(
                        text = "Получить выплату",
                        onClick = { onFinish(mult) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
