package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OwnedPhoneNumber
import com.example.ui.GameViewModel
import com.example.ui.theme.*
import com.example.utils.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SmartphoneDialog(
    viewModel: GameViewModel,
    onDismiss: () -> Unit,
    initialTab: String = "SIM_ROLL" // SIM_ROLL, MY_NUMBERS, SALON, SMS
) {
    val themeAccent = LocalThemeAccentColor.current
    val userState by viewModel.userState.collectAsState()
    val ownedPhoneNumbers by viewModel.ownedPhoneNumbers.collectAsState()
    val isSimRolling by viewModel.isSimRolling.collectAsState()
    val lastRollResult by viewModel.lastSimRollResult.collectAsState()

    var activeTab by remember { mutableStateOf(initialTab) }
    var notificationMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showSellConfirmNumber by remember { mutableStateOf<OwnedPhoneNumber?>(null) }
    var pendingPhonePurchase by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }

    val scope = rememberCoroutineScope()

    val ownedPhoneKeys = remember(userState.ownedPhones) {
        userState.ownedPhones.split(",").filter { it.isNotBlank() }
    }
    val activePhone = remember(userState.activePhoneKey) {
        PhoneCatalog.phones.find { it.key == userState.activePhoneKey }
    }
    val activeNumber = remember(ownedPhoneNumbers) {
        ownedPhoneNumbers.find { it.isEquipped }
    }

    var currentTime by remember {
        mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()))
    }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            delay(15_000L)
        }
    }

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val phoneScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.90f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow),
        label = "phone_open_scale"
    )
    val phoneAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 240),
        label = "phone_open_alpha"
    )
    val phoneSlideY by animateFloatAsState(
        targetValue = if (entered) 0f else 64f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
        label = "phone_open_slide"
    )

    ModalOverlay(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.44f * phoneAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .systemBarsPadding()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            // Sleek iOS 26 Liquid Glass Smartphone Chassis
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.96f)
                    .graphicsLayer {
                        scaleX = phoneScale
                        scaleY = phoneScale
                        alpha = phoneAlpha
                        translationY = phoneSlideY
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .clip(RoundedCornerShape(40.dp))
                    .background(Color(0xC8080D1B))
                    .border(
                        BorderStroke(
                            1.5.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.55f),
                                    themeAccent.copy(alpha = 0.35f),
                                    Color.White.copy(alpha = 0.14f)
                                )
                            )
                        ),
                        RoundedCornerShape(40.dp)
                    )
                    .drawBehind {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(themeAccent.copy(alpha = 0.22f), Color.Transparent),
                                startY = 0f,
                                endY = size.height * 0.28f
                            )
                        )
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF101930),
                                    Color(0xFF080D18),
                                    Color(0xFF050811)
                                )
                            )
                        )
                ) {
                    // --- Phone Notch & Status Bar ---
                    PhoneStatusBar(
                        carrier = if (activePhone != null) "Atlant 5G VIP" else "Нет SIM",
                        time = currentTime,
                        batteryPercent = 98,
                        onClose = onDismiss
                    )

                    // --- Dynamic Island / Active Phone Card ---
                    ActivePhoneBanner(
                        activePhone = activePhone,
                        activeNumber = activeNumber,
                        ownedCount = ownedPhoneNumbers.size,
                        incomeMultiplier = viewModel.getActivePhoneIncomeMultiplier(),
                        onSwitchPhone = { activeTab = "SALON" }
                    )

                    // Mutually exclusive Liquid Glass notification / error banner
                    val bannerState: Pair<Boolean, String>? = when {
                        errorMessage != null -> false to (errorMessage ?: "")
                        notificationMessage != null -> true to (notificationMessage ?: "")
                        else -> null
                    }
                    AnimatedVisibility(
                        visible = bannerState != null,
                        enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                        exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
                    ) {
                        bannerState?.let { (isSuccess, msg) ->
                            val bannerColor = if (isSuccess) MoneyGreen else ErrorRed
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bannerColor.copy(alpha = 0.18f))
                                    .border(1.dp, bannerColor.copy(alpha = 0.48f), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = msg,
                                        color = bannerColor,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .liquidPress(
                                                onClick = {
                                                    notificationMessage = null
                                                    errorMessage = null
                                                },
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.08f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = "Закрыть",
                                                tint = TextLight,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // --- Smartphone App Navigation Tabs (Apple Liquid Glass Track) ---
                    val tabScrollState = rememberScrollState()
                    val tabPositions = remember { mutableStateMapOf<String, Pair<Int, Int>>() }
                    var tabViewportWidth by remember { mutableIntStateOf(0) }
                    LaunchedEffect(activeTab, tabViewportWidth, tabPositions.size) {
                        val pos = tabPositions[activeTab] ?: return@LaunchedEffect
                        if (tabViewportWidth <= 0) return@LaunchedEffect
                        val targetScroll = (pos.first + pos.second / 2 - tabViewportWidth / 2)
                            .coerceIn(0, tabScrollState.maxValue)
                        tabScrollState.animateScrollTo(
                            value = targetScroll,
                            animationSpec = spring(dampingRatio = 0.85f, stiffness = 320f)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x3310121C))
                            .border(
                                1.dp,
                                AppleLiquidGlassBorder,
                                RoundedCornerShape(16.dp)
                            )
                            .onGloballyPositioned { tabViewportWidth = it.size.width }
                            .horizontalScrollEdgeFade(tabScrollState, startFade = 16.dp, endFade = 16.dp)
                            .horizontalScroll(tabScrollState)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        listOf(
                            Triple("SIM_ROLL", "🎰 Выбить SIM", false),
                            Triple("MY_NUMBERS", "💳 Мои (${ownedPhoneNumbers.size})", false),
                            Triple("SALON", "🏪 Салон", false),
                            Triple("SMS", "💬 СМС", false)
                        ).forEach { (tabKey, title, hasBadge) ->
                            val isSelected = activeTab == tabKey
                            val selectedProgress by animateFloatAsState(
                                targetValue = if (isSelected) 1f else 0f,
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                                label = "phone_tab_progress"
                            )
                            val labelColor by animateColorAsState(
                                targetValue = if (isSelected) Color.White else Text60,
                                animationSpec = Motion.smoothSpec(),
                                label = "phone_tab_text"
                            )

                            Box(
                                modifier = Modifier
                                    .onGloballyPositioned { coords ->
                                        tabPositions[tabKey] = coords.positionInParent().x.toInt() to coords.size.width
                                    }
                                    .graphicsLayer {
                                        val s = 0.97f + 0.03f * selectedProgress
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .liquidPress(
                                        onClick = {
                                            activeTab = tabKey
                                            errorMessage = null
                                            notificationMessage = null
                                        },
                                        shape = RoundedCornerShape(13.dp)
                                    )
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                themeAccent.copy(alpha = 0.45f * selectedProgress),
                                                themeAccent.copy(alpha = 0.30f * selectedProgress)
                                            )
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.65f * selectedProgress),
                                                themeAccent.copy(alpha = 0.28f * selectedProgress)
                                            )
                                        ),
                                        RoundedCornerShape(13.dp)
                                    )
                                    .drawBehind {
                                        if (selectedProgress > 0.01f) {
                                            drawRect(
                                                brush = Brush.verticalGradient(
                                                    listOf(Color.White.copy(alpha = 0.25f * selectedProgress), Color.Transparent),
                                                    startY = 0f,
                                                    endY = size.height * 0.5f
                                                )
                                            )
                                        }
                                    }
                                    .padding(horizontal = 11.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = title,
                                        color = labelColor,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    if (hasBadge) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(ErrorRed)
                                                .border(1.dp, Color.White, CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // --- Smartphone App Content Area (AnimatedContent) ---
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                    ) {
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = {
                                (fadeIn(tween(220)) + slideInHorizontally(
                                    animationSpec = tween(240),
                                    initialOffsetX = { it / 10 }
                                )).togetherWith(
                                    fadeOut(tween(150)) + slideOutHorizontally(
                                        animationSpec = tween(200),
                                        targetOffsetX = { -it / 10 }
                                    )
                                )
                            },
                            label = "smartphone_tab_anim"
                        ) { targetTab ->
                            when (targetTab) {
                                "SIM_ROLL" -> SimRollTab(
                                    activePhone = activePhone,
                                    isRolling = isSimRolling,
                                    lastResult = lastRollResult,
                                    ownedCount = ownedPhoneNumbers.size,
                                    onDismissResult = { viewModel.dismissSimRollResult() },
                                    onRoll = { tier ->
                                        val discount = activePhone?.luckyDrawDiscountPercent ?: 0
                                        val cost = (tier.baseCost * (100 - discount) / 100L)
                                        val executeRoll = {
                                            viewModel.rollSimCard(tier, onSuccess = { newNum ->
                                                errorMessage = null
                                                notificationMessage = "Выбит новый номер: ${newNum.formattedNumber} (${newNum.patternType})!"
                                            }, onError = { err ->
                                                notificationMessage = null
                                                errorMessage = err
                                            })
                                        }
                                        if (cost >= 25_000L) {
                                            pendingPhonePurchase = Triple(
                                                "Подтверждение покупки SIM",
                                                "Выбить SIM-карту тарифа «${tier.title}» за ${String.format("%,d", cost)} $?",
                                                executeRoll
                                            )
                                        } else {
                                            executeRoll()
                                        }
                                    }
                                )
                                "MY_NUMBERS" -> MyNumbersTab(
                                    phoneNumbers = ownedPhoneNumbers,
                                    activePhone = activePhone,
                                    onEquip = { id ->
                                        viewModel.equipPhoneNumber(id, onSuccess = {
                                            errorMessage = null
                                            notificationMessage = "Активный номер успешно изменён!"
                                        }, onError = { err ->
                                            notificationMessage = null
                                            errorMessage = err
                                        })
                                    },
                                    onSellRequest = { num ->
                                        showSellConfirmNumber = num
                                    }
                                )
                                "SALON" -> SalonTab(
                                    viewModel = viewModel,
                                    activePhoneKey = userState.activePhoneKey,
                                    ownedPhoneKeys = ownedPhoneKeys,
                                    onRequestConfirm = { title, desc, action ->
                                        pendingPhonePurchase = Triple(title, desc, action)
                                    },
                                    onPhoneBought = {
                                        errorMessage = null
                                        notificationMessage = "Телефон успешно куплен и готов к работе!"
                                    },
                                    onPhoneSelected = {
                                        errorMessage = null
                                        notificationMessage = "Активная модель телефона переключена!"
                                    },
                                    onShowcaseBought = {
                                        errorMessage = null
                                        notificationMessage = "Престижный VIP-номер успешно приобретён!"
                                    },
                                    onError = { err ->
                                        notificationMessage = null
                                        errorMessage = err
                                    }
                                )
                                "SMS" -> SmsTab(
                                    activePhone = activePhone,
                                    activeNumber = activeNumber
                                )
                            }
                        }
                    }
                }
            }

            // Sell Confirmation Dialog
            showSellConfirmNumber?.let { num ->
                GlassDialog(
                    onDismissRequest = { showSellConfirmNumber = null },
                    title = "Продажа номера",
                    confirmButton = {
                        ApplePrimaryButton(
                            text = "Продать",
                            destructive = true,
                            onClick = {
                                viewModel.sellPhoneNumber(num.id, onSuccess = { price ->
                                    errorMessage = null
                                    notificationMessage = "Номер ${num.formattedNumber} продан за ${String.format("%,d", price)} $!"
                                    showSellConfirmNumber = null
                                }, onError = { err ->
                                    notificationMessage = null
                                    errorMessage = err
                                    showSellConfirmNumber = null
                                })
                            }
                        )
                    },
                    dismissButton = {
                        AppleSecondaryButton(
                            text = "Отмена",
                            onClick = { showSellConfirmNumber = null }
                        )
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Продать SIM-карту на бирже номеров:",
                            color = Text60,
                            fontSize = 13.sp
                        )
                        Text(
                            text = num.formattedNumber,
                            color = themeAccent,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Редкость: ${num.rarity} (${num.patternType})",
                            color = Color.White,
                            fontSize = 12.sp
                        )
                        val refundPrice = num.marketPrice.coerceAtLeast(1000L)
                        Text(
                            text = "Рыночная цена биржи (выплата 100%):",
                            color = Text60,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "Вы получите: ${String.format("%,d", refundPrice)} $",
                            color = MoneyGreen,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Expensive Purchase Confirmation Dialog
            pendingPhonePurchase?.let { (title, details, onConfirm) ->
                GlassDialog(
                    onDismissRequest = { pendingPhonePurchase = null },
                    type = GlassDialogType.CONFIRM,
                    title = title,
                    text = details,
                    confirmButton = {
                        ApplePrimaryButton(
                            text = "Подтвердить",
                            onClick = {
                                pendingPhonePurchase = null
                                onConfirm()
                            }
                        )
                    },
                    dismissButton = {
                        AppleSecondaryButton(
                            text = "Отмена",
                            onClick = { pendingPhonePurchase = null }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun PhoneStatusBar(
    carrier: String,
    time: String,
    batteryPercent: Int,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = time,
                color = TextLight,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "• $carrier",
                color = TextMuted,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Dynamic Island with subtle camera lens & gated active LED indicator
        val fxTier = LocalFxTier.current
        val ledAlpha = if (fxTier != FxTier.LITE) {
            val ledPulse = rememberInfiniteTransition(label = "phone_led")
            val v by ledPulse.animateFloat(
                initialValue = 0.55f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1400, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "phone_led_alpha"
            )
            v
        } else 0.9f
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.Black)
                .border(0.8.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .graphicsLayer {
                        alpha = ledAlpha
                        scaleX = 0.92f + 0.14f * ledAlpha
                        scaleY = 0.92f + 0.14f * ledAlpha
                    }
                    .clip(CircleShape)
                    .background(MoneyGreen)
            )
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A2238))
                    .border(1.dp, Color(0xFF39507A), CircleShape)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "$batteryPercent%",
                color = TextLight,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Icon(
                Icons.Filled.BatteryFull,
                contentDescription = "Батарея",
                tint = EmeraldMint,
                modifier = Modifier.size(16.dp)
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .liquidPress(onClick = onClose, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Свернуть телефон",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivePhoneBanner(
    activePhone: PhoneModel?,
    activeNumber: OwnedPhoneNumber?,
    ownedCount: Int,
    incomeMultiplier: Double,
    onSwitchPhone: () -> Unit
) {
    val themeAccent = LocalThemeAccentColor.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0x3310182E))
            .border(1.dp, AppleLiquidGlassBorder, RoundedCornerShape(24.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                PhoneBrandLogo(
                    brand = activePhone?.brand ?: "",
                    phoneKey = activePhone?.key ?: "",
                    modifier = Modifier.size(44.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = activePhone?.name ?: "Телефон не подключен",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (activeNumber != null) {
                        Text(
                            text = activeNumber.formattedNumber,
                            color = themeAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace
                        )
                    } else {
                        Text(
                            text = "Нет активной SIM",
                            color = Color(0xFFFF9F0A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SIM: $ownedCount/${activePhone?.maxSimSlots ?: 0}",
                            color = Text60,
                            fontSize = 10.5.sp
                        )
                        if (incomeMultiplier > 0.0) {
                            Text(
                                text = "• Доход +${(incomeMultiplier * 100).toInt()}%",
                                color = MoneyGreen,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp, minWidth = 72.dp)
                    .liquidPress(onClick = onSwitchPhone, shape = CircleShape)
                    .clip(CircleShape)
                    .background(Color(0x28FFFFFF))
                    .border(1.dp, AppleLiquidGlassBorder, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Сменить",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.90f),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}





@Composable
private fun SimRollTab(
    activePhone: PhoneModel?,
    isRolling: Boolean,
    lastResult: NumberPatternResult?,
    ownedCount: Int,
    onDismissResult: () -> Unit,
    onRoll: (SimRollTier) -> Unit
) {
    val themeAccent = LocalThemeAccentColor.current

    val simListState = androidx.compose.foundation.lazy.rememberLazyListState()
    LazyColumn(
        state = simListState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollEdgeFade(simListState, topFade = 18.dp, bottomFade = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 10.dp)
    ) {
        item {
            // Header info
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x28FFFFFF))
                    .border(1.dp, AppleLiquidGlassBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "🎰 Выбивание Номеров (SIM-Лотерея)",
                        color = themeAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Испытайте удачу в открытии номеров! Совпадения одинаковых цифр (777, 8888, 7x одинаковых) повышают рыночную стоимость номера до $500,000,000!",
                        color = Text60,
                        fontSize = 11.sp
                    )
                    if (activePhone != null && activePhone.luckyDrawDiscountPercent > 0) {
                        Text(
                            text = "🎁 Скидка телефона ${activePhone.name}: -${activePhone.luckyDrawDiscountPercent}% на все паки!",
                            color = MoneyGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Live roll result display with smooth expand/reveal animation
        item(key = "sim_roll_live_result") {
            AnimatedVisibility(
                visible = isRolling || lastResult != null,
                enter = fadeIn(Motion.smoothSpec()) +
                    expandVertically(Motion.smoothSpec()) +
                    scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f)),
                exit = fadeOut(Motion.snappySpec()) + shrinkVertically(Motion.smoothSpec())
            ) {
                val rarityColor = if (lastResult != null) {
                    Color(android.graphics.Color.parseColor(lastResult.rarity.colorHex))
                } else themeAccent
                val cardBorderColor by animateColorAsState(
                    targetValue = if (isRolling) themeAccent else rarityColor,
                    animationSpec = Motion.smoothSpec(),
                    label = "sim_roll_border"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0x3310182E))
                        .border(
                            BorderStroke(1.5.dp, cardBorderColor),
                            RoundedCornerShape(20.dp)
                        )
                        .padding(16.dp)
                ) {
                    if (!isRolling && lastResult != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(48.dp)
                                .liquidPress(onClick = onDismissResult, shape = CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Скрыть карточку номера",
                                    tint = TextLight,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = isRolling to lastResult?.formattedNumber,
                        transitionSpec = {
                            (fadeIn(tween(240)) + scaleIn(
                                initialScale = 0.92f,
                                animationSpec = spring(dampingRatio = 0.76f, stiffness = 360f)
                            )).togetherWith(fadeOut(tween(150)))
                        },
                        label = "sim_roll_inner_reveal"
                    ) { (rolling, _) ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (rolling) {
                                CircularProgressIndicator(
                                    color = themeAccent,
                                    modifier = Modifier.size(36.dp),
                                    strokeWidth = 3.dp
                                )
                                Text(
                                    text = "Генерация и печать SIM-карты...",
                                    color = Text60,
                                    fontSize = 12.sp
                                )
                            } else if (lastResult != null) {
                                Text(
                                    text = "ВЫБИТЫЙ НОМЕР:",
                                    color = Text60,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = lastResult.formattedNumber,
                                    color = rarityColor,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Surface(
                                    color = rarityColor.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${lastResult.rarity.title} • ${lastResult.patternName}",
                                        color = rarityColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Оценка: ${String.format("%,d", lastResult.marketPrice)} $",
                                        color = MoneyGreen,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Бонус: +${lastResult.incomeBonusPercent}%",
                                        color = themeAccent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Draw packs
        items(SimRollTier.entries) { tier ->
            val discount = activePhone?.luckyDrawDiscountPercent ?: 0
            val cost = (tier.baseCost * (100 - discount) / 100L)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x28FFFFFF))
                    .border(
                        1.dp,
                        if (tier == SimRollTier.OLIGARCH) SolidColor(themeAccent.copy(alpha = 0.6f)) else AppleLiquidGlassBorderSubtle,
                        RoundedCornerShape(18.dp)
                    )
                    .padding(14.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = tier.icon, fontSize = 24.sp)
                            Column {
                                Text(
                                    text = tier.title,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tier.description,
                                    color = Text60,
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Стоимость попытки:",
                                color = Text60,
                                fontSize = 10.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${String.format("%,d", cost)} $",
                                    color = themeAccent,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (discount > 0) {
                                    Text(
                                        text = "(-$discount%)",
                                        color = MoneyGreen,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        ApplePrimaryButton(
                            text = "Выбить",
                            onClick = { onRoll(tier) },
                            enabled = !isRolling,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyNumbersTab(
    phoneNumbers: List<OwnedPhoneNumber>,
    activePhone: PhoneModel?,
    onEquip: (Long) -> Unit,
    onSellRequest: (OwnedPhoneNumber) -> Unit
) {
    val themeAccent = LocalThemeAccentColor.current

    AnimatedContent(
        targetState = phoneNumbers.isEmpty(),
        transitionSpec = { fadeIn(Motion.smoothSpec()).togetherWith(fadeOut(Motion.snappySpec())) },
        label = "my_numbers_empty_state"
    ) { isEmpty ->
        if (isEmpty) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(text = "📭", fontSize = 48.sp)
                    Text(
                        text = "У вас пока нет номеров телефонов",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Перейдите во вкладку 'Выбить SIM' или 'Салон связи', чтобы получить красивый номер!",
                        color = Text60,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val myNumsListState = androidx.compose.foundation.lazy.rememberLazyListState()
            LazyColumn(
                state = myNumsListState,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScrollEdgeFade(myNumsListState, topFade = 18.dp, bottomFade = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Коллекция SIM (${phoneNumbers.size}/${activePhone?.maxSimSlots ?: 0})",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        Text(
                            text = "${String.format("%,d", phoneNumbers.sumOf { it.marketPrice })} $",
                            color = MoneyGreen,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                items(phoneNumbers, key = { it.id }) { num ->
                    val rarityColor = remember(num.rarity) {
                        val r = NumberRarity.entries.find { it.name == num.rarity }
                        Color(android.graphics.Color.parseColor(r?.colorHex ?: "#9E9E9E"))
                    }
                    val cardBg by animateColorAsState(
                        targetValue = if (num.isEquipped) themeAccent.copy(alpha = 0.16f) else Color(0x28FFFFFF),
                        animationSpec = Motion.smoothSpec(),
                        label = "sim_card_bg_${num.id}"
                    )
                    val cardBorder by animateColorAsState(
                        targetValue = if (num.isEquipped) themeAccent else rarityColor.copy(alpha = 0.40f),
                        animationSpec = Motion.smoothSpec(),
                        label = "sim_card_border_${num.id}"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(cardBg)
                            .border(
                                if (num.isEquipped) 1.5.dp else 1.dp,
                                cardBorder,
                                RoundedCornerShape(16.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = num.formattedNumber,
                                    color = rarityColor,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                AnimatedVisibility(
                                    visible = num.isEquipped,
                                    enter = fadeIn(Motion.smoothSpec()) + scaleIn(initialScale = 0.85f),
                                    exit = fadeOut(Motion.snappySpec()) + scaleOut(targetScale = 0.85f)
                                ) {
                                    Surface(
                                        color = themeAccent,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "АКТИВЕН",
                                            color = getDynamicOnButtonTextColor(themeAccent),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = rarityColor.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = num.patternType,
                                        color = rarityColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "• Доход: +${num.incomeBonusPercent}%",
                                    color = MoneyGreen,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val refundPrice = num.marketPrice.coerceAtLeast(1000L)
                                Text(
                                    text = "Биржа (100%): ${String.format("%,d", refundPrice)} $",
                                    color = MoneyGreen,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AnimatedVisibility(
                                        visible = !num.isEquipped,
                                        enter = fadeIn(Motion.smoothSpec()) + expandHorizontally(),
                                        exit = fadeOut(Motion.snappySpec()) + shrinkHorizontally()
                                    ) {
                                        AppleGlassPill(
                                            onClick = { onEquip(num.id) },
                                            shape = RoundedCornerShape(10.dp),
                                            backgroundColor = Color(0x33FFFFFF)
                                        ) {
                                            Text("Надеть", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                                        }
                                    }

                                    AppleGlassButton(
                                        text = "Продать",
                                        onClick = { onSellRequest(num) },
                                        variant = AppleButtonVariant.Destructive,
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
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

@Composable
private fun SalonTab(
    viewModel: GameViewModel,
    activePhoneKey: String?,
    ownedPhoneKeys: List<String>,
    onRequestConfirm: (String, String, () -> Unit) -> Unit,
    onPhoneBought: () -> Unit,
    onPhoneSelected: () -> Unit,
    onShowcaseBought: () -> Unit,
    onError: (String) -> Unit
) {
    val themeAccent = LocalThemeAccentColor.current
    var subTab by remember { mutableStateOf("PHONES") } // PHONES, SHOWCASE

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Sub-tabs (Apple Segmented Lens)
        AppleSegmentedControl(
            items = listOf(
                "PHONES" to "📱 Смартфоны",
                "SHOWCASE" to "💎 Витрина VIP"
            ),
            selectedItem = subTab,
            onItemSelected = { subTab = it },
            modifier = Modifier.fillMaxWidth()
        )

        val salonTabOrder = listOf("PHONES", "SHOWCASE")
        AnimatedContent(
            targetState = subTab,
            transitionSpec = {
                val oldIdx = salonTabOrder.indexOf(initialState).coerceAtLeast(0)
                val newIdx = salonTabOrder.indexOf(targetState).coerceAtLeast(0)
                com.example.ui.theme.iosTabContentTransition(if (newIdx >= oldIdx) 1 else -1)
            },
            label = "salon_subtab_anim"
        ) { targetSubTab ->
            val sortedPhones = remember { PhoneCatalog.phones.sortedBy { it.price } }
            val sortedShowcase = remember { PhoneCatalog.showcaseNumbers.sortedBy { it.price } }
            val salonListState = androidx.compose.foundation.lazy.rememberLazyListState()
            LazyColumn(
                state = salonListState,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScrollEdgeFade(salonListState, topFade = 18.dp, bottomFade = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                if (targetSubTab == "PHONES") {
                items(sortedPhones, key = { it.key }) { phone ->
                    val isOwned = ownedPhoneKeys.contains(phone.key)
                    val isActive = activePhoneKey == phone.key
                    val cardBg by animateColorAsState(
                        targetValue = if (isActive) themeAccent.copy(alpha = 0.16f) else Color(0x28FFFFFF),
                        animationSpec = Motion.smoothSpec(),
                        label = "salon_phone_bg_${phone.key}"
                    )
                    val cardBorder by animateColorAsState(
                        targetValue = if (isActive) themeAccent else Color.White.copy(alpha = 0.16f),
                        animationSpec = Motion.smoothSpec(),
                        label = "salon_phone_border_${phone.key}"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(cardBg)
                            .border(
                                if (isActive) 1.5.dp else 1.dp,
                                cardBorder,
                                RoundedCornerShape(18.dp)
                            )
                            .padding(14.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    PhoneBrandLogo(brand = phone.brand, phoneKey = phone.key, modifier = Modifier.size(38.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = phone.name,
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Бренд: ${phone.brand} • Ур. ${phone.minLevel}",
                                            color = Text60,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                AnimatedVisibility(
                                    visible = isActive,
                                    enter = fadeIn(Motion.smoothSpec()) + scaleIn(initialScale = 0.85f),
                                    exit = fadeOut(Motion.snappySpec()) + scaleOut(targetScale = 0.85f)
                                ) {
                                    Surface(color = themeAccent, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            text = "В РУКАХ",
                                            color = getDynamicOnButtonTextColor(themeAccent),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = phone.description,
                                color = Text60,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )

                            // Specs row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "SIM-слотов: ${phone.maxSimSlots}", color = themeAccent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                Text(text = "Доход: +${phone.incomeBonusPercent}%", color = MoneyGreen, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (phone.luckyDrawDiscountPercent > 0) "Скидка SIM: -${phone.luckyDrawDiscountPercent}%" else "Стандарт SIM",
                                    color = themeAccent,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isOwned) "Куплено" else "${String.format("%,d", phone.price)} $",
                                    color = if (isOwned) MoneyGreen else themeAccent,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                val actionState = when {
                                    !isOwned -> "BUY"
                                    !isActive -> "SELECT"
                                    else -> "ACTIVE"
                                }
                                AnimatedContent(
                                    targetState = actionState,
                                    transitionSpec = { fadeIn(Motion.smoothSpec()).togetherWith(fadeOut(Motion.snappySpec())) },
                                    label = "salon_phone_action_${phone.key}"
                                ) { st ->
                                    when (st) {
                                        "BUY" -> ApplePrimaryButton(
                                            text = "Купить телефон",
                                            onClick = {
                                                val executeBuy = {
                                                    viewModel.buyPhone(phone, onSuccess = onPhoneBought, onError = onError)
                                                }
                                                if (phone.price >= 25_000L) {
                                                    onRequestConfirm(
                                                        "Подтверждение покупки",
                                                        "Купить смартфон «${phone.name}» за ${String.format("%,d", phone.price)} $?",
                                                        executeBuy
                                                    )
                                                } else {
                                                    executeBuy()
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                        "SELECT" -> AppleGlassPill(
                                            onClick = {
                                                viewModel.selectActivePhone(phone.key, onSuccess = onPhoneSelected, onError = onError)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            backgroundColor = Color(0x33FFFFFF)
                                        ) {
                                            Text("Выбрать активным", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        else -> Spacer(modifier = Modifier.size(1.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                items(sortedShowcase, key = { it.id }) { showcase ->
                    val rarityColor = Color(android.graphics.Color.parseColor(showcase.rarity.colorHex))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0x28FFFFFF))
                            .border(1.dp, rarityColor.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                            .padding(14.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = showcase.formattedNumber,
                                    color = rarityColor,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Surface(
                                    color = rarityColor.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = showcase.rarity.title,
                                        color = rarityColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Text(
                                text = "${showcase.patternName}: ${showcase.description}",
                                color = Text60,
                                fontSize = 11.sp
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${String.format("%,d", showcase.price)} $",
                                        color = themeAccent,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Бонус к доходу: +${showcase.incomeBonusPercent}%",
                                        color = MoneyGreen,
                                        fontSize = 10.5.sp
                                    )
                                }

                                ApplePrimaryButton(
                                    text = "Купить номер",
                                    onClick = {
                                        val executeBuy = {
                                            viewModel.buyShowcaseNumber(showcase, onSuccess = onShowcaseBought, onError = onError)
                                        }
                                        if (showcase.price >= 25_000L) {
                                            onRequestConfirm(
                                                "Подтверждение покупки VIP-номера",
                                                "Приобрести номер ${showcase.formattedNumber} за ${String.format("%,d", showcase.price)} $?",
                                                executeBuy
                                            )
                                        } else {
                                            executeBuy()
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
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

@Composable
private fun SmsTab(
    activePhone: PhoneModel?,
    activeNumber: OwnedPhoneNumber?
) {
    val themeAccent = LocalThemeAccentColor.current
    val smsList = listOf(
        Triple("Atlant Telecom", "10:14", "Ваш тариф «Бизнес 5G» активен. Все новые SIM-карты автоматически подключаются к бирже номеров."),
        Triple("Fortune Private Bank", "09:42", "Уведомление: по вкладу начисляются проценты каждую минуту. Текущая ставка 0.05%/мин."),
        Triple("Служба защиты SIM", "Вчера", "Номер ${activeNumber?.formattedNumber ?: "не выбран"} закреплён за вашим устройством (${activePhone?.name ?: "Базовый терминал"})."),
        Triple("Биржа красивых номеров", "Вчера", "Повторяющиеся цифры (777, 8888, палиндромы) приносят наибольший пассивный доход и высокую цену выкупа.")
    )

    val smsListState = androidx.compose.foundation.lazy.rememberLazyListState()
    LazyColumn(
        state = smsListState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollEdgeFade(smsListState, topFade = 18.dp, bottomFade = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 10.dp)
    ) {
        items(smsList) { (sender, timeStr, text) ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0x28FFFFFF))
                    .border(1.dp, AppleLiquidGlassBorderSubtle, RoundedCornerShape(20.dp))
                    .padding(14.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(themeAccent)
                            )
                            Text(text = sender, color = themeAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(text = timeStr, color = Text60, fontSize = 10.5.sp)
                    }
                    Text(text = text, color = Color.White.copy(alpha = 0.90f), fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
        }
    }
}
