package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.GameViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.data.effectiveNickname
import com.example.utils.AdminAdaptiveBadgePill
import com.example.utils.AnimatedNicknameText
import com.example.utils.CryptoEngine
import com.example.utils.GameData
import com.example.utils.MiningRigCatalog
import com.example.utils.ProfileStageAvatar
import com.example.utils.SeasonEngine
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class Screen(val title: String, val iconFilled: ImageVector, val iconOutlined: ImageVector) {
    object Profile : Screen("Профиль", Icons.Filled.Person, Icons.Outlined.Person)
    object Jobs : Screen("Работы", Icons.Filled.Work, Icons.Outlined.Work)
    object Shop : Screen("Магазин", Icons.Filled.Store, Icons.Outlined.Store)
    object Casino : Screen("Казино", Icons.Filled.Casino, Icons.Outlined.Casino)
    object Crypto : Screen("Крипто", Icons.AutoMirrored.Filled.TrendingUp, Icons.AutoMirrored.Outlined.TrendingUp)
}

val mainAppScreens = listOf(Screen.Profile, Screen.Jobs, Screen.Shop, Screen.Casino, Screen.Crypto)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreenContainer(
    viewModel: GameViewModel = viewModel(),
    onBeforeSignOut: (suspend () -> Unit)? = null
) {
    val screens = mainAppScreens
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Profile) }
    var isDraggingTab by remember { mutableStateOf(false) }
    var showBankDialog by remember { mutableStateOf(false) }
    var showPhoneDialog by remember { mutableStateOf(false) }
    var showEnergyShopDialog by remember { mutableStateOf(false) }
    var showAdminInfoDialog by remember { mutableStateOf(false) }
    var cryptoExchangeAnim by remember { mutableStateOf<CryptoExchangeAnimEvent?>(null) }
    val userState by viewModel.userState.collectAsState()
    val isUserStateLoaded by viewModel.isUserStateLoaded.collectAsState()
    val isInitialProfileReady by viewModel.isInitialProfileReady.collectAsState()
    var launchFallbackReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(900L)
        launchFallbackReady = true
    }
    val isAppContentReady = isInitialProfileReady || launchFallbackReady
    val incomingVipCall by viewModel.incomingVipCall.collectAsState()
    val activeEpochTheme by viewModel.activeEpochTheme.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val fxGovernor = remember { FxGovernor(context) }
    val modalHostState = remember { ModalHostState() }

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE ||
                event == androidx.lifecycle.Lifecycle.Event.ON_STOP
            ) {
                viewModel.flushCloudSaveOnBackground()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        fxGovernor.startMonitoring()
        onDispose {
            fxGovernor.stopMonitoring()
        }
    }

    MyApplicationTheme(epochTheme = activeEpochTheme) {
        val themePrimary = MaterialTheme.colorScheme.primary
        val themeSecondary = MaterialTheme.colorScheme.secondary

        val rebirthTransition by viewModel.rebirthTransition.collectAsState()
        val isAnyOverlayActive = showBankDialog ||
            showPhoneDialog ||
            showEnergyShopDialog ||
            showAdminInfoDialog ||
            (isAppContentReady && isUserStateLoaded && (!userState.hasAcceptedTOS || !userState.hasCompletedTutorial)) ||
            modalHostState.entries.isNotEmpty() ||
            rebirthTransition != null
        val backdropBlurRadius by animateDpAsState(
            targetValue = if (isAnyOverlayActive) 38.dp else 0.dp,
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
            label = "main_backdrop_blur"
        )
        val contentBlurState = rememberBackdropBlurState(fxGovernor.currentTier)
        val density = LocalDensity.current

        LaunchedEffect(currentScreen, isAppContentReady) {
            contentBlurState.pulseRefresh(260L)
        }

        val infoHintController = rememberInfoHintController()
        CompositionLocalProvider(
            LocalThemeAccentColor provides themePrimary,
            LocalFxTier provides fxGovernor.currentTier,
            LocalFxGovernor provides fxGovernor,
            LocalModalHost provides modalHostState,
            LocalInfoHintController provides infoHintController
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .realBackdropBlur(backdropBlurRadius, fxGovernor.currentTier, allowOnLite = true)
                ) {
                    if (!isAppContentReady) {
                        AppleLiquidGlassBackground(
                            accentColor = themePrimary,
                            modifier = Modifier.fillMaxSize()
                        ) {}
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = !isAppContentReady,
                        enter = fadeIn(tween(140)),
                        exit = fadeOut(tween(220, easing = FastOutSlowInEasing)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = themePrimary.copy(alpha = 0.78f),
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = isAppContentReady,
                        enter = fadeIn(tween(durationMillis = 380, easing = FastOutSlowInEasing)) +
                            scaleIn(
                                initialScale = 0.96f,
                                animationSpec = spring(
                                    dampingRatio = 0.86f,
                                    stiffness = 280f
                                )
                            ),
                        exit = fadeOut(tween(180)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        SubcomposeLayout(modifier = Modifier.fillMaxSize()) { constraints ->
                            val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
                            val topBarPlaceables = subcompose("topBar") {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .graphicsLayer {
                                                compositingStrategy = CompositingStrategy.Offscreen
                                            }
                                            .drawWithContent {
                                                drawContent()
                                                val h = size.height.coerceAtLeast(1f)
                                                val fadeStart = ((h - 32.dp.toPx()) / h).coerceIn(0.45f, 0.88f)
                                                val fadeMid1 = (fadeStart + (1f - fadeStart) * 0.44f).coerceIn(0f, 1f)
                                                val fadeMid2 = (fadeStart + (1f - fadeStart) * 0.78f).coerceIn(0f, 1f)
                                                drawRect(
                                                    brush = Brush.verticalGradient(
                                                        0.0f to Color.Black,
                                                        fadeStart to Color.Black,
                                                        fadeMid1 to Color.Black.copy(alpha = 0.68f),
                                                        fadeMid2 to Color.Black.copy(alpha = 0.22f),
                                                        1.0f to Color.Transparent
                                                    ),
                                                    blendMode = BlendMode.DstIn
                                                )
                                            }
                                    ) {
                                        FrostedBackdropLayer(
                                            blurState = contentBlurState,
                                            blurRadius = GlassTokens.thickBlur,
                                            shape = RectangleShape,
                                            tintBrush = Brush.verticalGradient(
                                                0.0f to Color(0xBC090F1E),
                                                0.55f to Color(0x9C0A1122),
                                                0.84f to Color(0x660B1224),
                                                1.0f to Color(0x000B1224)
                                            ),
                                            frostOverlayBrush = Brush.verticalGradient(
                                                0.0f to Color.White.copy(alpha = 0.08f),
                                                0.68f to Color.White.copy(alpha = 0.03f),
                                                1.0f to Color.Transparent
                                            ),
                                            fallbackBrush = Brush.verticalGradient(
                                                0.0f to Color(0xEE0B1224),
                                                0.68f to Color(0xCC0B1224),
                                                1.0f to Color(0x000B1224)
                                            ),
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .statusBarsPadding()
                                            .drawBehind {
                                                // Subtle top specular hairline only (bottom feathers smoothly via DstIn blur skirt)
                                                drawLine(
                                                    color = Color.White.copy(alpha = 0.24f),
                                                    start = Offset(0f, 1f),
                                                    end = Offset(size.width, 1f),
                                                    strokeWidth = 1.5f
                                                )
                                            }
                                    ) {
                        // Animated cash & rpc for smooth counter ticks (< 500ms)
                        val animatedBalance by animateFloatAsState(
                            targetValue = userState.balance.toFloat(),
                            animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
                            label = "cash_anim"
                        )
                        val rpcRaw = userState.cryptoBalance / 1_000_000L
                        val animatedRpc by animateFloatAsState(
                            targetValue = rpcRaw.toFloat(),
                            animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
                            label = "rpc_anim"
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 0.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. Level & Nickname Apple Glass Capsule (full space next to Phone & Bank so nickname + ADMIN never clip)
                            val reqXp = viewModel.requiredXpForLevel(userState.level)
                            val xpProgress = (userState.xp.toFloat() / reqXp.toFloat()).coerceIn(0f, 1f)
                            val animatedXpProgress by animateFloatAsState(
                                targetValue = xpProgress.coerceAtLeast(0.03f),
                                animationSpec = spring(dampingRatio = 0.84f, stiffness = 280f),
                                label = "topbar_xp_anim"
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp)
                                    .liquidPress(onClick = { currentScreen = Screen.Profile }, shape = RoundedCornerShape(23.dp))
                                    .clip(RoundedCornerShape(23.dp))
                                    .background(Color(0x1F22283C))
                                    .border(
                                        BorderStroke(1.dp, AppleLiquidGlassBorder),
                                        RoundedCornerShape(23.dp)
                                    )
                                    .padding(start = 7.dp, end = 10.dp, top = 5.dp, bottom = 5.dp)
                            ) {
                                ProfileStageAvatar(
                                    avatarPath = userState.avatarUri,
                                    frameKey = userState.activeFrame,
                                    auraKey = userState.activeAvatarAura,
                                    size = 30.dp,
                                    showBadgeIcon = false,
                                    animate = true
                                )

                                Column(
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (userState.isAdminUnlocked && userState.showAdminBadge && userState.adminBadgeBeforeNick) {
                                            AdminAdaptiveBadgePill(
                                                userState = userState,
                                                compact = true,
                                                animate = true,
                                                onClick = { showAdminInfoDialog = true }
                                            )
                                        }

                                        AnimatedNicknameText(
                                            nickname = userState.effectiveNickname,
                                            effectKey = userState.activeNickEffect,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            animate = true,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )

                                        if (userState.isAdminUnlocked && userState.showAdminBadge && !userState.adminBadgeBeforeNick) {
                                            AdminAdaptiveBadgePill(
                                                userState = userState,
                                                compact = true,
                                                animate = true,
                                                onClick = { showAdminInfoDialog = true }
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(3.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                                                .infoHint(
                                                    title = "Уровень ${userState.level}",
                                                    category = "Прогресс",
                                                    description = "Повышай уровень на работах и в бизнесе, чтобы открывать более прибыльные профессии, фракции, автомобили и увеличивать максимум энергии.",
                                                    icon = Icons.Filled.Star,
                                                    accentColor = themePrimary,
                                                    metrics = listOf(
                                                        InfoHintMetric("Макс. энергия", "${100 + userState.level * 5} ⚡", GoldAccent),
                                                        InfoHintMetric("Престиж", "x${userState.prestigeLevel}", AppleAccentBlueLight)
                                                    ),
                                                    shape = CircleShape,
                                                    enforceMinTouchTarget = false
                                                )
                                                .background(
                                                    brush = Brush.linearGradient(
                                                        listOf(themePrimary, themePrimary.lighten(0.2f))
                                                    ),
                                                    shape = CircleShape
                                                )
                                                .border(0.8.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                                .padding(horizontal = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            AnimatedContent(
                                                targetState = userState.level,
                                                transitionSpec = {
                                                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.8f))
                                                        .togetherWith(fadeOut(tween(140)))
                                                },
                                                label = "hud_level_anim"
                                            ) { lvl ->
                                                Text(
                                                    text = lvl.toString(),
                                                    color = getDynamicOnButtonTextColor(themePrimary),
                                                    style = TextStyle(
                                                        fontSize = 9.sp,
                                                        lineHeight = 9.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }

                                        AnimatedVisibility(
                                            visible = userState.prestigeLevel > 0,
                                            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.85f),
                                            exit = fadeOut(tween(150))
                                        ) {
                                            Text(
                                                text = "⭐x${userState.prestigeLevel}",
                                                color = themePrimary.lighten(0.25f),
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier
                                                    .infoHint(
                                                        title = "Престиж (Перерождение)",
                                                        category = "Статус",
                                                        description = "Количество перерождений аккаунта. Каждый уровень престижа открывает элитные темы оформления, бейджи и усиливает постоянные бонусы к доходу.",
                                                        icon = Icons.Filled.AutoAwesome,
                                                        accentColor = GoldAccent,
                                                        metrics = listOf(
                                                            InfoHintMetric("Уровень престижа", "x${userState.prestigeLevel}", GoldAccent)
                                                        ),
                                                        shape = RoundedCornerShape(6.dp),
                                                        enforceMinTouchTarget = false
                                                    )
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .widthIn(min = 14.dp)
                                                .height(3.5.dp)
                                                .clip(CircleShape)
                                                .background(White08)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .fillMaxWidth()
                                                    .graphicsLayer {
                                                        scaleX = animatedXpProgress
                                                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                                                    }
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(themePrimary.lighten(0.25f), themePrimary)
                                                        )
                                                    )
                                            )
                                        }
                                    }
                                }
                            }

                            // 2. Quick Action Circles (Phone & Bank) on Row 1
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                // Phone Quick Action (38dp visual inside 48dp touch target)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .liquidPress(onClick = { showPhoneDialog = true }, shape = CircleShape)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.verticalGradient(listOf(Color(0x28262E46), Color(0x12141824)))
                                            )
                                            .border(
                                                BorderStroke(1.dp, AppleLiquidGlassBorder),
                                                CircleShape
                                            )
                                            .drawBehind {
                                                drawLine(
                                                    brush = Brush.horizontalGradient(
                                                        listOf(Color.Transparent, Color.White.copy(alpha = 0.36f), Color.Transparent)
                                                    ),
                                                    start = Offset(size.width * 0.22f, 1.2f),
                                                    end = Offset(size.width * 0.78f, 1.2f),
                                                    strokeWidth = 1f
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Phone,
                                            contentDescription = "Телефон",
                                            tint = AppleAccentBlueLight,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }

                                // Bank Quick Action (38dp visual inside 48dp touch target)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .liquidPress(onClick = { showBankDialog = true }, shape = CircleShape)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(Brush.verticalGradient(listOf(Color(0x28262E46), Color(0x12141824))))
                                            .border(BorderStroke(1.dp, AppleLiquidGlassBorder), CircleShape)
                                            .drawBehind {
                                                drawLine(
                                                    brush = Brush.horizontalGradient(
                                                        listOf(Color.Transparent, Color.White.copy(alpha = 0.36f), Color.Transparent)
                                                    ),
                                                    start = Offset(size.width * 0.22f, 1.2f),
                                                    end = Offset(size.width * 0.78f, 1.2f),
                                                    strokeWidth = 1f
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AccountBalance,
                                            contentDescription = "Банк",
                                            tint = Text100,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 3. Row 2: Currency Chips (Cash & RPC) + Compact iOS Energy Widget
                        val maxEnergy = 100 + userState.level * 5
                        val energyPct = (userState.energy.toFloat() / maxEnergy.toFloat()).coerceIn(0f, 1f)
                        val animatedEnergyPct by animateFloatAsState(
                            targetValue = energyPct,
                            animationSpec = spring(
                                stiffness = Spring.StiffnessLow,
                                dampingRatio = Spring.DampingRatioLowBouncy
                            ),
                            label = "energy_anim"
                        )
                        val formattedCash = formatHeaderCash(animatedBalance.toLong())
                        val formattedRpc = formatHeaderRpc(animatedRpc.toLong())

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Cash Balance Chip (Green #30D158, 30dp visual inside 48dp touch target)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .liquidPress(onClick = { showBankDialog = true }, shape = RoundedCornerShape(15.dp))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(Brush.verticalGradient(listOf(Color(0x28262E46), Color(0x12141824))))
                                        .border(
                                            BorderStroke(1.dp, AppleLiquidGlassBorder),
                                            RoundedCornerShape(15.dp)
                                        )
                                        .drawBehind {
                                            drawLine(
                                                brush = Brush.horizontalGradient(
                                                    listOf(Color.Transparent, Color.White.copy(alpha = 0.34f), Color.Transparent)
                                                ),
                                                start = Offset(size.width * 0.14f, 1.2f),
                                                end = Offset(size.width * 0.86f, 1.2f),
                                                strokeWidth = 1f
                                            )
                                        }
                                        .padding(horizontal = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MonetizationOn,
                                        contentDescription = "Баланс",
                                        tint = MoneyGreen,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = formattedCash,
                                        color = MoneyGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Crypto RPC Chip (Teal #64D2FF, 30dp visual inside 48dp touch target)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .liquidPress(onClick = { currentScreen = Screen.Crypto }, shape = RoundedCornerShape(15.dp))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(Brush.verticalGradient(listOf(Color(0x28262E46), Color(0x12141824))))
                                        .border(
                                            BorderStroke(1.dp, AppleLiquidGlassBorder),
                                            RoundedCornerShape(15.dp)
                                        )
                                        .drawBehind {
                                            drawLine(
                                                brush = Brush.horizontalGradient(
                                                    listOf(Color.Transparent, Color.White.copy(alpha = 0.34f), Color.Transparent)
                                                ),
                                                start = Offset(size.width * 0.14f, 1.2f),
                                                end = Offset(size.width * 0.86f, 1.2f),
                                                strokeWidth = 1f
                                            )
                                        }
                                        .padding(horizontal = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Diamond,
                                        contentDescription = "Кристаллы",
                                        tint = CrystalTeal,
                                        modifier = Modifier.size(12.5.dp)
                                    )
                                    Text(
                                        text = formattedRpc,
                                        color = CrystalTeal,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Energy Bar + Counter + Quick Shop Button
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clickable { showEnergyShopDialog = true }
                                    .padding(start = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = "Энергия",
                                    tint = GoldAccent.copy(alpha = 0.9f),
                                    modifier = Modifier.size(14.dp)
                                )

                        // Thin capsule progress bar animated via scaleX (transform-origin: left)
                        val isEnergyLow = userState.energy < 15
                        val energyStartColor by animateColorAsState(
                            targetValue = if (isEnergyLow) AttentionOrange else themePrimary.lighten(0.2f),
                            animationSpec = tween(280),
                            label = "energy_color_start"
                        )
                        val energyEndColor by animateColorAsState(
                            targetValue = if (isEnergyLow) AttentionOrange else themePrimary,
                            animationSpec = tween(280),
                            label = "energy_color_end"
                        )
                        val energyBrush = Brush.horizontalGradient(listOf(energyStartColor, energyEndColor))
                        val energyTextColor by animateColorAsState(
                            targetValue = when {
                                userState.energy > maxEnergy -> Color(0xFF00F5D4)
                                isEnergyLow -> AttentionOrange
                                else -> Color.White.copy(alpha = 0.72f)
                            },
                            animationSpec = tween(260),
                            label = "energy_text_color"
                        )
                        val lowEnergyPulse = if (isEnergyLow && fxGovernor.currentTier != FxTier.LITE) {
                            val inf = rememberInfiniteTransition(label = "low_energy_pulse")
                            inf.animateFloat(
                                initialValue = 0.96f,
                                targetValue = 1.08f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(700, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "low_energy_pill_scale"
                            ).value
                        } else {
                            1f
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(White08)
                                .border(0.5.dp, White08, CircleShape)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = animatedEnergyPct
                                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                                    }
                                    .clip(CircleShape)
                                    .background(energyBrush)
                                    .drawBehind {
                                        val w = this.size.width
                                        val h = this.size.height
                                        // Subtle top specular sheen reflection
                                        drawLine(
                                            color = Color.White.copy(alpha = 0.48f),
                                            start = Offset(0f, 0.6f),
                                            end = Offset(w, 0.6f),
                                            strokeWidth = 1f
                                        )
                                        // Soft leading tip highlight
                                        if (w > 8f) {
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                                                    center = Offset(w - 2f, h * 0.5f),
                                                    radius = h * 1.4f
                                                ),
                                                radius = h * 1.4f,
                                                center = Offset(w - 2f, h * 0.5f)
                                            )
                                        }
                                    }
                            )
                        }

                        Text(
                            text = "${userState.energy}/$maxEnergy",
                            color = energyTextColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )

                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = lowEnergyPulse
                                    scaleY = lowEnergyPulse
                                }
                                .clip(CircleShape)
                                .background(
                                    if (isEnergyLow) AttentionOrange.copy(alpha = 0.22f)
                                    else GoldAccent.copy(alpha = 0.16f)
                                )
                                .border(
                                    0.8.dp,
                                    if (isEnergyLow) AttentionOrange.copy(alpha = 0.60f)
                                    else GoldAccent.copy(alpha = 0.45f),
                                    CircleShape
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                .testTag("hud_energy_shop_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+⚡",
                                color = if (isEnergyLow) AttentionOrange else GoldAccent,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }.map { it.measure(looseConstraints) }
            val topBarHeightPx = topBarPlaceables.maxOfOrNull { it.height } ?: 0
            val topBarHeightDp = with(density) { topBarHeightPx.toDp() }
            val contentTopInsetDp = (topBarHeightDp - 2.dp).coerceAtLeast(0.dp)

            val bottomBarPlaceables = subcompose("bottomBar") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color(0x24060912),
                                    Color(0x6405070D)
                                )
                            )
                        )
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Apple Floating Liquid Glass Dock (single-owner continuous Animatable for buttery tap & drag)
                    val screens = remember { listOf(Screen.Profile, Screen.Jobs, Screen.Shop, Screen.Casino, Screen.Crypto) }
                    val selectedIndex = screens.indexOf(currentScreen).coerceAtLeast(0)
                    val haptic = LocalHapticFeedback.current
                    val dockDensity = LocalDensity.current
                    val pillIndexAnim = remember { Animatable(selectedIndex.toFloat()) }
                    var dragTargetIndex by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
                    var lastTickTabIndex by remember { mutableIntStateOf(selectedIndex) }
                    var pillVisualVelocity by remember { mutableFloatStateOf(0f) }
                    var releaseVelocity by remember { mutableFloatStateOf(0f) }

                    // Track pill velocity softly ONLY while dragging or animating so idle frames cost zero CPU
                    LaunchedEffect(isDraggingTab, pillIndexAnim.isRunning) {
                        if (!isDraggingTab && !pillIndexAnim.isRunning) {
                            pillVisualVelocity = 0f
                            return@LaunchedEffect
                        }
                        var lastPos = pillIndexAnim.value
                        var lastTimeNanos = 0L
                        while (isDraggingTab || pillIndexAnim.isRunning) {
                            withFrameNanos { frameTime ->
                                val curPos = pillIndexAnim.value
                                if (lastTimeNanos != 0L) {
                                    val dt = ((frameTime - lastTimeNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                                    val instantVel = ((curPos - lastPos) / dt).coerceIn(-14f, 14f)
                                    pillVisualVelocity += (instantVel - pillVisualVelocity) * 0.25f
                                }
                                lastPos = curPos
                                lastTimeNanos = frameTime
                            }
                        }
                        pillVisualVelocity = 0f
                    }

                    // Smooth frame-rate-independent finger tracking while dragging (zero queued/cancelled springs!)
                    LaunchedEffect(isDraggingTab) {
                        if (isDraggingTab) {
                            var lastTimeNanos = 0L
                            while (isDraggingTab) {
                                val nextPos = withFrameNanos { frameTime ->
                                    val dt = if (lastTimeNanos == 0L) 0.016f
                                    else ((frameTime - lastTimeNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                                    lastTimeNanos = frameTime
                                    val cur = pillIndexAnim.value
                                    val target = dragTargetIndex
                                    val blend = (1f - kotlin.math.exp(-22f * dt)).coerceIn(0f, 1f)
                                    cur + (target - cur) * blend
                                }
                                pillIndexAnim.snapTo(nextPos)
                            }
                        }
                    }

                    // Single-owner spring settle on tap, content swipe, OR drag release (preserves release velocity!)
                    LaunchedEffect(selectedIndex, isDraggingTab) {
                        if (!isDraggingTab) {
                            dragTargetIndex = selectedIndex.toFloat()
                            lastTickTabIndex = selectedIndex
                            val v0 = releaseVelocity.coerceIn(-10f, 10f)
                            releaseVelocity = 0f
                            pillIndexAnim.animateTo(
                                targetValue = selectedIndex.toFloat(),
                                initialVelocity = v0,
                                animationSpec = spring(
                                    dampingRatio = 0.86f,
                                    stiffness = 210f
                                )
                            )
                        }
                    }

                    val animatedIndex = pillIndexAnim.value
                    val loupeLift by animateFloatAsState(
                        targetValue = if (isDraggingTab) 1f else 0f,
                        animationSpec = spring(dampingRatio = 0.84f, stiffness = 240f),
                        label = "loupe_lift"
                    )
                    val smoothedSpeed = kotlin.math.abs(pillVisualVelocity)
                    val stretchX = (1f + 0.055f * loupeLift) + (smoothedSpeed * 0.014f).coerceAtMost(0.10f)
                    val stretchY = (1f + 0.042f * loupeLift) - (smoothedSpeed * 0.005f).coerceAtMost(0.032f)
                    val glareShift = (pillVisualVelocity * 0.042f).coerceIn(-0.34f, 0.34f)
                    val activeMotionGlow = (smoothedSpeed * 0.075f).coerceIn(0f, 0.22f) + (loupeLift * 0.14f)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(30.dp))
                            .testTag("bottom_liquid_glass_nav")
                    ) {
                        FrostedBackdropLayer(
                            blurState = contentBlurState,
                            blurRadius = GlassTokens.thickBlur,
                            shape = RoundedCornerShape(30.dp),
                            tintBrush = Brush.verticalGradient(
                                listOf(
                                    Color(0x8815203A),
                                    Color(0xA40A1020)
                                )
                            ),
                            frostOverlayBrush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.18f),
                                    Color.White.copy(alpha = 0.04f),
                                    themePrimary.copy(alpha = 0.09f)
                                )
                            ),
                            fallbackBrush = Brush.verticalGradient(
                                listOf(
                                    Color(0xE8161F36),
                                    Color(0xF20D1324)
                                )
                            ),
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        Brush.linearGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.52f),
                                                themePrimary.copy(alpha = 0.30f),
                                                Color.White.copy(alpha = 0.18f)
                                            )
                                        )
                                    ),
                                    RoundedCornerShape(30.dp)
                                )
                                .drawBehind {
                                    drawLine(
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                Color.Transparent,
                                                Color.White.copy(alpha = 0.42f),
                                                Color.Transparent
                                            )
                                        ),
                                        start = Offset(24f, 1.5f),
                                        end = Offset(size.width - 24f, 1.5f),
                                        strokeWidth = 1.6f
                                    )
                                    drawLine(
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                Color.Transparent,
                                                Color.White.copy(alpha = 0.14f),
                                                Color.Transparent
                                            )
                                        ),
                                        start = Offset(32f, size.height - 1.5f),
                                        end = Offset(size.width - 32f, size.height - 1.5f),
                                        strokeWidth = 1f
                                    )
                                }
                        )
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            val tabWidth = maxWidth / screens.size
                            val tabWidthPx = with(dockDensity) { tabWidth.toPx() }.coerceAtLeast(1f)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(screens.size, tabWidthPx) {
                                    var prevOffsetX = 0f
                                    var prevTimeMs = 0L
                                    var flingVelTabsPerSec = 0f

                                    detectHorizontalDragGestures(
                                        onDragStart = { startOffset ->
                                            isDraggingTab = true
                                            releaseVelocity = 0f
                                            prevOffsetX = startOffset.x
                                            prevTimeMs = android.os.SystemClock.uptimeMillis()
                                            flingVelTabsPerSec = 0f
                                            val startIdx = ((startOffset.x - tabWidthPx * 0.5f) / tabWidthPx)
                                                .coerceIn(0f, (screens.size - 1).toFloat())
                                            dragTargetIndex = startIdx
                                            val snapped = startIdx.roundToInt().coerceIn(0, screens.lastIndex)
                                            if (lastTickTabIndex != snapped) {
                                                lastTickTabIndex = snapped
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        },
                                        onHorizontalDrag = { change, _ ->
                                            change.consume()
                                            val nowMs = android.os.SystemClock.uptimeMillis()
                                            val dtSec = ((nowMs - prevTimeMs) / 1000f).coerceIn(0.004f, 0.1f)
                                            val dxTabs = (change.position.x - prevOffsetX) / tabWidthPx
                                            val instantVel = (dxTabs / dtSec).coerceIn(-16f, 16f)
                                            flingVelTabsPerSec += (instantVel - flingVelTabsPerSec) * 0.35f
                                            prevOffsetX = change.position.x
                                            prevTimeMs = nowMs

                                            val nextFloat = ((change.position.x - tabWidthPx * 0.5f) / tabWidthPx)
                                                .coerceIn(0f, (screens.size - 1).toFloat())
                                            dragTargetIndex = nextFloat
                                            val snapped = nextFloat.roundToInt().coerceIn(0, screens.lastIndex)
                                            if (snapped != lastTickTabIndex) {
                                                lastTickTabIndex = snapped
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        },
                                        onDragEnd = {
                                            val idleMs = android.os.SystemClock.uptimeMillis() - prevTimeMs
                                            val effectiveVel = if (idleMs > 90L) 0f else flingVelTabsPerSec
                                            // Gentle flick projection lets a quick swipe land naturally on the next tab
                                            val projected = (dragTargetIndex + effectiveVel * 0.08f)
                                                .coerceIn(0f, (screens.size - 1).toFloat())
                                            val snapped = projected.roundToInt().coerceIn(0, screens.lastIndex)
                                            releaseVelocity = effectiveVel
                                            currentScreen = screens[snapped]
                                            isDraggingTab = false
                                        },
                                        onDragCancel = {
                                            val snapped = dragTargetIndex.roundToInt().coerceIn(0, screens.lastIndex)
                                            releaseVelocity = pillVisualVelocity
                                            currentScreen = screens[snapped]
                                            isDraggingTab = false
                                        }
                                    )
                                }
                        ) {
                            // Smooth sliding indicator pill (GPU translationX, velocity-smoothed scale & glare)
                            val pillShape = RoundedCornerShape(22.dp)
                            val prismCyan = remember { Color(0xFF7ADFFF) }
                            Box(
                                modifier = Modifier
                                    .width(tabWidth)
                                    .height(54.dp)
                                    .graphicsLayer {
                                        translationX = tabWidthPx * animatedIndex
                                        translationY = -2.dp.toPx() * loupeLift
                                        scaleX = stretchX
                                        scaleY = stretchY
                                    }
                                    .clip(pillShape)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.16f + 0.08f * loupeLift),
                                                themePrimary.copy(alpha = 0.26f + 0.10f * loupeLift + activeMotionGlow * 0.35f),
                                                themePrimary.copy(alpha = 0.13f + 0.06f * loupeLift)
                                            )
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        Brush.linearGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.78f + 0.16f * loupeLift),
                                                prismCyan.copy(alpha = 0.24f + 0.18f * loupeLift + activeMotionGlow * 0.4f),
                                                Color.White.copy(alpha = 0.16f),
                                                themePrimary.copy(alpha = 0.46f)
                                            )
                                        ),
                                        pillShape
                                    )
                                    .drawBehind {
                                        val w = this.size.width
                                        val h = this.size.height
                                        val glareX = this.center.x + (w * glareShift)
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = 0.36f + activeMotionGlow * 0.5f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(glareX, h * 0.24f),
                                                radius = w * 0.48f
                                            )
                                        )
                                        drawLine(
                                            brush = Brush.horizontalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = 0.56f),
                                                    Color.Transparent
                                                )
                                            ),
                                            start = Offset(w * 0.16f, 2f),
                                            end = Offset(w * 0.84f, 2f),
                                            strokeWidth = 1.5f
                                        )
                                        drawLine(
                                            brush = Brush.horizontalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = 0.22f),
                                                    Color.Transparent
                                                )
                                            ),
                                            start = Offset(w * 0.22f, h - 2f),
                                            end = Offset(w * 0.78f, h - 2f),
                                            strokeWidth = 1.1f
                                        )
                                    }
                            )

                            // Tab items row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                screens.forEachIndexed { index, screen ->
                                    val proximity = (1f - kotlin.math.abs(animatedIndex - index)).coerceIn(0f, 1f)
                                    val isSelected = if (isDraggingTab) {
                                        dragTargetIndex.roundToInt().coerceIn(0, screens.lastIndex) == index
                                    } else {
                                        currentScreen == screen
                                    }
                                    val interactionSource = remember { MutableInteractionSource() }
                                    val isPressed by interactionSource.collectIsPressedAsState()
                                    val tabScale by animateFloatAsState(
                                        targetValue = when {
                                            isPressed -> 0.92f
                                            isDraggingTab -> 0.98f + 0.09f * proximity
                                            isSelected -> 1.04f
                                            else -> 1.0f
                                        },
                                        animationSpec = spring(
                                            dampingRatio = 0.78f,
                                            stiffness = 280f
                                        ),
                                        label = "tab_scale_${screen.title}"
                                    )

                                    val tabTint by animateColorAsState(
                                        targetValue = if (isSelected || proximity > 0.55f) Text100 else Text60,
                                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                        label = "tab_tint_${screen.title}"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp)
                                            .testTag("bottom_tab_${screen.title}")
                                            .graphicsLayer {
                                                scaleX = tabScale
                                                scaleY = tabScale
                                                translationY = (-1.5f * proximity).dp.toPx()
                                            }
                                            .clickable(
                                                interactionSource = interactionSource,
                                                indication = null
                                            ) {
                                                if (currentScreen != screen) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    currentScreen = screen
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.padding(horizontal = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isSelected) screen.iconFilled else screen.iconOutlined,
                                                contentDescription = screen.title,
                                                tint = tabTint,
                                                modifier = Modifier.size(21.dp)
                                            )
                                            Text(
                                                text = screen.title,
                                                style = TextStyle(
                                                    color = tabTint,
                                                    fontSize = 11.5.sp,
                                                    lineHeight = 12.sp,
                                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                                    letterSpacing = (-0.2).sp,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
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
            }
            }.map { it.measure(looseConstraints) }
            val bottomBarHeightPx = bottomBarPlaceables.maxOfOrNull { it.height } ?: 0

            val bodyPlaceables = subcompose("body") {
                val activeTabIndex = screens.indexOf(currentScreen).coerceAtLeast(0)
                val tabDirectionState = remember { intArrayOf(activeTabIndex, 1) }
                if (tabDirectionState[0] != activeTabIndex) {
                    tabDirectionState[1] = if (activeTabIndex > tabDirectionState[0]) 1 else -1
                    tabDirectionState[0] = activeTabIndex
                }
                val activeDirection = tabDirectionState[1]

                AppleLiquidGlassBackground(
                    accentColor = themePrimary,
                    modifier = Modifier
                        .fillMaxSize()
                        .backdropBlurSource(contentBlurState, blurRadius = GlassTokens.regularBlur)
                ) {
                    CompositionLocalProvider(LocalTopContentInsetDp provides contentTopInsetDp) {
                        val swipeHaptic = LocalHapticFeedback.current
                        val swipeDensity = LocalDensity.current
                        val swipeThresholdPx = with(swipeDensity) { 64.dp.toPx() }
                        val swipeVerticalSlopPx = with(swipeDensity) { 12.dp.toPx() }
                        val swipeHorizontalSlopPx = with(swipeDensity) { 14.dp.toPx() }
                        val swipeResistanceMaxPx = with(swipeDensity) { 42.dp.toPx() }
                        var swipeOffsetPx by remember { mutableFloatStateOf(0f) }
                        val animatedSwipeOffset by animateFloatAsState(
                            targetValue = swipeOffsetPx,
                            animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
                            label = "screen_swipe_offset"
                        )
                        val latestScreenIndex by rememberUpdatedState(activeTabIndex)
                        val latestOverlayActive by rememberUpdatedState(isAnyOverlayActive)
                        val latestDraggingTab by rememberUpdatedState(isDraggingTab)

                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            // Watch final pass so child sub-tab swipes, horizontal scrolls, sliders & charts win first
                                            val downEvent = awaitPointerEvent(PointerEventPass.Final)
                                            val down = downEvent.changes.firstOrNull { it.pressed && !it.previousPressed }
                                                ?: continue
                                            if (latestOverlayActive || latestDraggingTab || down.isConsumed) continue

                                            val pointerId = down.id
                                            val startPos = down.position
                                            var totalDx = 0f
                                            var totalDy = 0f
                                            var isHorizontalSwipe = false
                                            var cancelledByChild = false

                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Final)
                                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                                if (!change.pressed) {
                                                    break
                                                }
                                                if (change.isConsumed) {
                                                    cancelledByChild = true
                                                    break
                                                }
                                                totalDx = change.position.x - startPos.x
                                                totalDy = change.position.y - startPos.y

                                                if (!isHorizontalSwipe) {
                                                    val absX = kotlin.math.abs(totalDx)
                                                    val absY = kotlin.math.abs(totalDy)
                                                    if (absY > swipeVerticalSlopPx && absY > absX * 0.9f) {
                                                        cancelledByChild = true
                                                        break
                                                    }
                                                    if (absX > swipeHorizontalSlopPx && absX > absY * 1.45f) {
                                                        isHorizontalSwipe = true
                                                    }
                                                }

                                                if (isHorizontalSwipe) {
                                                    val idx = latestScreenIndex
                                                    val atEdge = (idx == 0 && totalDx > 0f) ||
                                                        (idx == screens.lastIndex && totalDx < 0f)
                                                    val factor = if (atEdge) 0.14f else 0.32f
                                                    swipeOffsetPx = (totalDx * factor)
                                                        .coerceIn(-swipeResistanceMaxPx, swipeResistanceMaxPx)
                                                }
                                            }

                                            if (!cancelledByChild && isHorizontalSwipe && !latestOverlayActive && !latestDraggingTab) {
                                                val idx = latestScreenIndex
                                                if (totalDx <= -swipeThresholdPx && idx < screens.lastIndex) {
                                                    currentScreen = screens[idx + 1]
                                                    swipeHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                } else if (totalDx >= swipeThresholdPx && idx > 0) {
                                                    currentScreen = screens[idx - 1]
                                                    swipeHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                            swipeOffsetPx = 0f
                                        }
                                    }
                                }
                                .graphicsLayer {
                                    translationX = animatedSwipeOffset
                                }
                        ) {
                        val slideMaxPx = with(LocalDensity.current) { (maxWidth * 0.085f).toPx() }
            val visitedScreens = remember { mutableStateListOf<Screen>(Screen.Profile) }
            var currentlyWarmingScreen by remember { mutableStateOf<Screen?>(null) }

            LaunchedEffect(currentScreen) {
                if (!visitedScreens.contains(currentScreen)) {
                    visitedScreens.add(currentScreen)
                }
                if (currentlyWarmingScreen == currentScreen) {
                    currentlyWarmingScreen = null
                }
            }

            // Staggered off-peak pre-warming so first tab switches right after launch are already warm & lag-free
            LaunchedEffect(Unit) {
                withContext(Dispatchers.Default) {
                    GameData.cars
                    GameData.businesses
                    GameData.properties
                    GameData.jobs
                    GameData.factions
                    GameData.uniqueAuctionItems
                    CryptoEngine.NFT_TEMPLATES
                    MiningRigCatalog.rigs
                    SeasonEngine.getCurrentSeason()
                }
                delay(320L)
                val preloadOrder = listOf(Screen.Jobs, Screen.Shop, Screen.Casino, Screen.Crypto)
                for (screen in preloadOrder) {
                    snapshotFlow { isDraggingTab }.first { !it }
                    if (!visitedScreens.contains(screen)) {
                        currentlyWarmingScreen = screen
                        visitedScreens.add(screen)
                        withFrameNanos { }
                        withFrameNanos { }
                        if (currentlyWarmingScreen == screen) {
                            currentlyWarmingScreen = null
                        }
                        delay(140L)
                    }
                }
            }

            visitedScreens.forEach { screen ->
                key(screen.title) {
                    val screenIndex = screens.indexOf(screen).coerceAtLeast(0)
                    val isActive = currentScreen == screen
                    val isWarming = (currentlyWarmingScreen == screen) && !isActive
                    val tabProgress = remember {
                        Animatable(if (screen == Screen.Profile) 1f else 0f)
                    }
                    LaunchedEffect(isActive) {
                        if (isActive) {
                            tabProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = 0.90f,
                                    stiffness = 240f
                                )
                            )
                        } else {
                            tabProgress.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = 0.94f,
                                    stiffness = 290f
                                )
                            )
                        }
                    }

                    // Derived boolean changes only at start/end of transition -> ZERO per-frame recomposition/relayout
                    val isDetached by remember(isActive, isWarming) {
                        derivedStateOf { !isActive && !isWarming && tabProgress.value <= 0.008f }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(if (isActive) 1f else -1f)
                            .layout { measurable, constraints ->
                                if (isDetached) {
                                    layout(0, 0) {}
                                } else {
                                    val placeable = measurable.measure(constraints)
                                    layout(placeable.width, placeable.height) {
                                        placeable.placeRelative(0, 0)
                                    }
                                }
                            }
                            .pointerInput(isActive) {
                                if (!isActive) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                                            ev.changes.forEach { it.consume() }
                                        }
                                    }
                                }
                            }
                            .graphicsLayer {
                                if (isWarming) {
                                    alpha = 0f
                                    scaleX = 1f
                                    scaleY = 1f
                                    translationX = 0f
                                } else {
                                    val p = tabProgress.value.coerceIn(0f, 1f)
                                    val slideSign = if (isActive) {
                                        activeDirection.toFloat()
                                    } else {
                                        if (screenIndex < activeTabIndex) -1f else 1f
                                    }
                                    val scaleVal = if (isActive) {
                                        0.962f + 0.038f * p
                                    } else {
                                        0.975f + 0.025f * p
                                    }
                                    val tx = if (isActive) {
                                        (1f - p) * slideSign * slideMaxPx
                                    } else {
                                        (1f - p) * slideSign * (slideMaxPx * 0.72f)
                                    }
                                    alpha = p
                                    scaleX = scaleVal
                                    scaleY = scaleVal
                                    translationX = tx
                                }
                            }
                    ) {
                        CompositionLocalProvider(LocalIsTabActive provides isActive) {
                            when (screen) {
                                Screen.Profile -> ProfileScreen(
                                    viewModel = viewModel,
                                    onBeforeSignOut = onBeforeSignOut
                                )
                                Screen.Jobs -> JobsScreen(viewModel = viewModel)
                                Screen.Shop -> ShopScreen(viewModel = viewModel)
                                Screen.Casino -> CasinoScreen(viewModel = viewModel)
                                Screen.Crypto -> CryptoScreen(
                                    viewModel = viewModel,
                                    onCryptoExchange = { isBuyCrypto, paidText, receivedText ->
                                        cryptoExchangeAnim = CryptoExchangeAnimEvent(
                                            id = System.nanoTime(),
                                            isBuyCrypto = isBuyCrypto,
                                            paidText = paidText,
                                            receivedText = receivedText
                                        )
                                    }
                                )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
            }.map {
                it.measure(
                    Constraints.fixed(
                        width = constraints.maxWidth,
                        height = constraints.maxHeight
                    )
                )
            }

            layout(constraints.maxWidth, constraints.maxHeight) {
                bodyPlaceables.forEach { it.placeRelative(0, 0) }
                topBarPlaceables.forEach { it.placeRelative(0, 0) }
                bottomBarPlaceables.forEach {
                    it.placeRelative(0, constraints.maxHeight - bottomBarHeightPx)
                }
            }
                        }
                    }
                }

    // --- BANKING & INVESTMENT DIALOG ---
    if (showBankDialog) {
        BankDialog(
            viewModel = viewModel,
            userState = userState,
            onDismissRequest = { showBankDialog = false }
        )
    }

    // --- SMARTPHONE & CELLULAR SIM DIALOG ---
    if (showPhoneDialog) {
        SmartphoneDialog(
            viewModel = viewModel,
            onDismiss = { showPhoneDialog = false }
        )
    }

    // --- ENERGY RECOVERY & BOOSTERS SHOP DIALOG ---
    if (showEnergyShopDialog) {
        EnergyShopDialog(
            viewModel = viewModel,
            userState = userState,
            onDismissRequest = { showEnergyShopDialog = false }
        )
    }



    // --- USER AGREEMENT & STEP-BY-STEP ONBOARDING TUTORIAL ---
    if (isAppContentReady && isUserStateLoaded && !userState.hasAcceptedTOS) {
        GlassDialog(
            onDismissRequest = {},
            dismissOnBackPress = false,
            type = GlassDialogType.NEUTRAL,
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(themePrimary.copy(alpha = 0.18f))
                        .border(1.dp, themePrimary.copy(alpha = 0.40f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = "Соглашение",
                        tint = themePrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            },
            title = "ПОЛЬЗОВАТЕЛЬСКОЕ СОГЛАШЕНИЕ",
            dismissButton = {
                AppleSecondaryButton(
                    text = "Отказаться",
                    onClick = { (context as? android.app.Activity)?.finishAffinity() }
                )
            },
            confirmButton = {
                ApplePrimaryButton(
                    text = "Принять",
                    onClick = { viewModel.acceptTOS() }
                )
            }
        ) {
            val tosScrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScrollEdgeFade(tosScrollState, topFade = 18.dp, bottomFade = 28.dp)
                    .verticalScroll(tosScrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppleGlassNiche(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Уважаемый игрок!",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Данная игра является виртуальным симулятором и создана исключительно в развлекательных целях. Все игровые механики, валюты, кейсы, криптоактивы и призы носят исключительно виртуальный характер и не имеют отношения к реальным азартным играм на деньги.",
                            color = TextLight,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                        Text(
                            text = "Приложение не поощряет реальный азарт, демонстрирует математическую природу вероятностей в безопасной среде и создано для приятного досуга без каких-либо финансовых рисков.",
                            color = TextLight,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                Text(
                    text = "Нажимая «Принять», вы соглашаетесь с правилами симулятора. При отказе приложение закроется.",
                    color = TextMuted,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 14.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    } else if (isAppContentReady && isUserStateLoaded && !userState.hasCompletedTutorial) {
        var tutorialStep by remember { mutableStateOf(1) }
        val totalSteps = 5

        val stepIcon = when (tutorialStep) {
            1 -> Icons.Filled.Person
            2 -> Icons.Filled.Bolt
            3 -> Icons.Filled.DirectionsCar
            4 -> Icons.Filled.Casino
            else -> Icons.Filled.Stars
        }

        val stepTitle = when (tutorialStep) {
            1 -> "Добро пожаловать в симулятор!"
            2 -> "Энергия и Работы"
            3 -> "Автомобили и Тюнинг"
            4 -> "Режимы Казино"
            else -> "Престиж и Перерождение"
        }

        val stepBody = when (tutorialStep) {
            1 -> "Ваш путь начинается с первых шагов к успеху. В гараже вас ждёт классический ВАЗ-2101, а на счету — стартовые 5 000 $. Постройте свою финансовую империю!"
            2 -> "Каждая работа во вкладке «Работы» расходует Энергию. Она восстанавливается автоматически на 1 ед. каждые 30 секунд."
            3 -> "Зарабатывайте капитал и приобретайте редкие автомобили в «Магазине». Устанавливайте тюнинг и коллекционные номера в «Профиле»!"
            4 -> "Испытывайте удачу в казино (Crash, Апгрейдер авто, Колесо фортуны, Кейсы). Результаты рассчитываются честно и прозрачно!"
            else -> "Достигнув высоких результатов, используйте «Перерождение» в Профиле, чтобы получить постоянный множитель дохода +50%!"
        }

        GlassDialog(
            onDismissRequest = {},
            dismissOnBackPress = false,
            type = GlassDialogType.NEUTRAL,
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(AppleAccentBlue.copy(alpha = 0.16f))
                        .border(1.dp, AppleAccentBlueLight.copy(alpha = 0.40f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = stepIcon,
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.72f, animationSpec = Motion.bouncySpec()))
                                .togetherWith(fadeOut(tween(140)) + scaleOut(targetScale = 0.8f))
                        },
                        label = "tutorial_icon_anim"
                    ) { iconVec ->
                        Icon(
                            imageVector = iconVec,
                            contentDescription = "Иконка обучения",
                            tint = AppleAccentBlueLight,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            },
            title = "ОБУЧЕНИЕ ($tutorialStep/$totalSteps)",
            dismissButton = if (tutorialStep < totalSteps) {
                {
                    AppleSecondaryButton(
                        text = "Пропустить",
                        onClick = { viewModel.completeTutorial() }
                    )
                }
            } else null,
            confirmButton = {
                ApplePrimaryButton(
                    text = if (tutorialStep < totalSteps) "Далее" else "Начать играть!",
                    onClick = {
                        if (tutorialStep < totalSteps) {
                            tutorialStep++
                        } else {
                            viewModel.completeTutorial()
                        }
                    }
                )
            }
        ) {
            AnimatedContent(
                targetState = tutorialStep,
                transitionSpec = {
                    (fadeIn(tween(200)) + slideInHorizontally(initialOffsetX = { it / 8 }))
                        .togetherWith(fadeOut(tween(150)) + slideOutHorizontally(targetOffsetX = { -it / 8 }))
                },
                label = "tutorial_step_anim"
            ) { _ ->
                val tutScrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScrollEdgeFade(tutScrollState, topFade = 18.dp, bottomFade = 28.dp)
                        .verticalScroll(tutScrollState),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppleGlassNiche(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stepTitle,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = stepBody,
                                color = TextLight,
                                fontSize = 12.sp,
                                lineHeight = 16.5.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdminInfoDialog) {
        GlassDialog(
            onDismissRequest = { showAdminInfoDialog = false },
            type = GlassDialogType.INFO,
            title = "Статус ADMIN",
            confirmButton = {
                ApplePrimaryButton(
                    text = "Понятно",
                    onClick = { showAdminInfoDialog = false },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        ) {
            AppleGlassNiche(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Привилегированный значок администратора Fortune Tycoon.",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• Доступен секретный набор оформления профиля (платино-графитовый стиль)\n• Настройка отображения и положения значка рядом с ником\n• Отметка доверенного администратора в интерфейсе игры",
                        color = TextLight,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }

    ModalOverlayHost(hostState = modalHostState)

    GlassInfoHintOverlay(controller = infoHintController)

    // Rebirth transition screen overlay with isReady barrier check!
    rebirthTransition?.let { transition ->
        RebirthTransitionScreen(
            transition = transition,
            onDismiss = { viewModel.rebirthTransition.value = null }
        )
    }

    cryptoExchangeAnim?.let { animEvent ->
        CryptoExchangeFullscreenOverlay(
            event = animEvent,
            onDismiss = {
                if (cryptoExchangeAnim?.id == animEvent.id) {
                    cryptoExchangeAnim = null
                }
            }
        )
    }
            }
        }
    }
}

@Composable
fun RebirthTransitionScreen(
    transition: com.example.ui.RebirthTransition,
    onDismiss: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "portal")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )

    val scale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    var portalEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { portalEntered = true }
    val portalAlpha by animateFloatAsState(
        targetValue = if (portalEntered) 1f else 0f,
        animationSpec = tween(320),
        label = "portal_enter_alpha"
    )
    val portalEnterScale by animateFloatAsState(
        targetValue = if (portalEntered) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 280f),
        label = "portal_enter_scale"
    )

    val themePrimary = MaterialTheme.colorScheme.primary
    val themeSecondary = MaterialTheme.colorScheme.secondary

    val fxTier = LocalFxTier.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = portalAlpha
                scaleX = portalEnterScale
                scaleY = portalEnterScale
            }
            .background(Color(0xCE03070E))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ), // block taps on bottom views
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(320.dp)
                .realBackdropBlur(30.dp, fxTier, allowOnLite = true)
                .background(
                    Brush.radialGradient(
                        listOf(
                            themePrimary.copy(alpha = 0.24f),
                            themeSecondary.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    ),
                    CircleShape
                )
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = "ВРЕМЕННОЙ ПЕРЕХОД",
                color = themePrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Сдвиг в новое измерение времени",
                color = TextMuted,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Rotating Portal / Cosmic Vortex Canvas
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .graphicsLayer(
                        rotationZ = angle,
                        scaleX = scale,
                        scaleY = scale
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 5.dp.toPx()
                    
                    // Draw outer neon arcs of time portal
                    drawArc(
                        color = themePrimary,
                        startAngle = 0f,
                        sweepAngle = 100f,
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
                    )
                    drawArc(
                        color = themeSecondary,
                        startAngle = 130f,
                        sweepAngle = 100f,
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
                    )
                    drawArc(
                        color = themePrimary.copy(alpha = 0.5f),
                        startAngle = 250f,
                        sweepAngle = 80f,
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth / 2)
                    )
                }

                // Center icon / galaxy core
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .background(
                            brush = Brush.radialGradient(
                                listOf(themePrimary.copy(alpha = 0.3f), Color.Transparent)
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.HourglassEmpty,
                        contentDescription = "Time Portal Core",
                        tint = themePrimary,
                        modifier = Modifier.size(42.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Era shift visualization card
            AppleGlassNiche(
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("БЫЛО", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(transition.oldEpochName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "to",
                        tint = themePrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("СТАНЕТ", color = themePrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(transition.newEpochName, color = themePrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Sync status with barrier check!
            AnimatedContent(
                targetState = transition.isReady,
                transitionSpec = {
                    (fadeIn(tween(260)) + scaleIn(initialScale = 0.92f))
                        .togetherWith(fadeOut(tween(180)))
                },
                label = "rebirth_ready_anim"
            ) { ready ->
                if (!ready) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = themeSecondary,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Синхронизация временного континуума...",
                            color = TextMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "✨ Континуум стабилизирован! Тема готова.",
                            color = NeonGreen,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        ApplePrimaryButton(
                            text = "ВОЙТИ В ЭПОХУ ${transition.newEpochName.uppercase()}",
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth(0.82f)
                        )
                    }
                }
            }
        }
    }
}

private fun formatHeaderCash(amount: Long): String {
    return when {
        amount >= 1_000_000_000_000L -> String.format(java.util.Locale.US, "%.1fT", amount / 1_000_000_000_000.0)
        amount >= 1_000_000_000L -> String.format(java.util.Locale.US, "%.1fB", amount / 1_000_000_000.0)
        amount >= 100_000_000L -> String.format(java.util.Locale.US, "%.0fM", amount / 1_000_000.0)
        amount >= 1_000_000L -> String.format(java.util.Locale.US, "%.1fM", amount / 1_000_000.0)
        else -> String.format(java.util.Locale.US, "%,d", amount).replace(',', ' ')
    }
}

private fun formatHeaderRpc(amountRpc: Long): String {
    return when {
        amountRpc >= 1_000_000_000_000L -> String.format(java.util.Locale.US, "%.1fT", amountRpc / 1_000_000_000_000.0)
        amountRpc >= 1_000_000_000L -> String.format(java.util.Locale.US, "%.1fB", amountRpc / 1_000_000_000.0)
        amountRpc >= 1_000_000L -> String.format(java.util.Locale.US, "%.1fM", amountRpc / 1_000_000.0)
        amountRpc >= 1_000L -> String.format(java.util.Locale.US, "%.1fK", amountRpc / 1_000.0)
        else -> "$amountRpc"
    }
}
