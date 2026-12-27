package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.credentials.CredentialManager
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.InventoryCar
import com.example.data.OwnedBusiness
import com.example.data.effectiveNickname
import com.example.ui.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.AdminAdaptiveBadgePill
import com.example.utils.AnimatedNicknameText
import com.example.utils.AvatarStorage
import com.example.utils.DailyQuestEngine
import com.example.utils.FloatingCollectibleItem
import com.example.utils.GameData
import com.example.utils.ProfileBannerBackground
import com.example.utils.ProfileCosmeticsCatalog
import com.example.utils.ProfileFloatingAvatarStage
import com.example.utils.ProfileStageAvatar
import com.example.utils.ProfileStatusBadgePill
import com.example.utils.ProfileStylePreset
import com.example.utils.SeasonEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    viewModel: GameViewModel,
    onBeforeSignOut: (suspend () -> Unit)? = null
) {
    val userState by viewModel.userState.collectAsState()
    val activeEpoch by viewModel.activeEpochTheme.collectAsState()
    val ownedCars by viewModel.inventoryCars.collectAsState()
    val ownedBusinesses by viewModel.ownedBusinesses.collectAsState()
    val ownedNfts by viewModel.ownedNfts.collectAsState()
    val ownedPhoneNumbers by viewModel.ownedPhoneNumbers.collectAsState()
    val cloudSyncState by viewModel.cloudSyncState.collectAsState()
    val lastCloudSyncAt by viewModel.lastCloudSyncAt.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val isTabActive = LocalIsTabActive.current

    LaunchedEffect(Unit) {
        viewModel.syncDailyQuestResetIfNeeded()
    }

    val floatingItems = remember(ownedNfts, userState.wonAuctionItems) {
        ProfileCosmeticsCatalog.buildFloatingCollectibles(ownedNfts, userState)
    }

    var activeProfileTab by remember { mutableStateOf("GARAGE") }
    var activeCustomDialog by remember { mutableStateOf<String?>(null) }
    var inspectedFloatingBubble by remember { mutableStateOf<FloatingCollectibleItem?>(null) }

    var showPlateDialogForCar by remember { mutableStateOf<InventoryCar?>(null) }
    var customPlateText by remember { mutableStateOf("") }
    var plateErrorText by remember { mutableStateOf("") }

    var selectedInspectCar by remember { mutableStateOf<InventoryCar?>(null) }

    // State controllers for item sale confirmations
    var carToSell by remember { mutableStateOf<InventoryCar?>(null) }
    var propertyToSell by remember { mutableStateOf<com.example.utils.PropertyModel?>(null) }
    var businessToSell by remember { mutableStateOf<com.example.data.OwnedBusiness?>(null) }
    var plateToSellForCar by remember { mutableStateOf<InventoryCar?>(null) }

    // Dialog state controllers for prestige, grant, energy shop, and cloud sync
    var showPrestigeConfirmDialog by remember { mutableStateOf(false) }
    var showPrestigeSuccessDialog by remember { mutableStateOf(false) }
    var showGrantSuccessDialog by remember { mutableStateOf(false) }
    var grantSuccessAmount by remember { mutableStateOf(0L) }
    var showGrantErrorDialog by remember { mutableStateOf<String?>(null) }
    var cloudRestoreSummary by remember { mutableStateOf<com.example.utils.BackupSummary?>(null) }
    var showSignOutConfirmDialog by remember { mutableStateOf(false) }
    var isCloudActionBusy by remember { mutableStateOf(false) }
    var isLinkingGoogleInProfile by remember { mutableStateOf(false) }
    var showEnergyShopDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameInputText by remember { mutableStateOf("") }

    // Promo code state controllers
    var promoInputText by remember { mutableStateOf("") }
    var showPromoSuccessDialog by remember { mutableStateOf(false) }
    var promoSuccessReward by remember { mutableStateOf<com.example.ui.PromoReward?>(null) }
    var showPromoErrorDialog by remember { mutableStateOf(false) }
    var promoErrorMsg by remember { mutableStateOf("") }
    var showSmartphoneDialog by remember { mutableStateOf(false) }

    // Confirmation state for expensive purchases in Profile
    var pendingProfilePurchase by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }
    var isSavingAvatar by remember { mutableStateOf(false) }
    var showAdminInfoDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isSavingAvatar = true
            scope.launch {
                val savedPath = AvatarStorage.saveAvatarFromUri(context, uri)
                isSavingAvatar = false
                if (savedPath != null) {
                    viewModel.setCustomAvatar(savedPath)
                    Toast.makeText(context, "Фото профиля обновлено!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Не удалось загрузить изображение", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = LocalTopContentInsetDp.current + 2.dp,
            bottom = 150.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- 1. User Profile Header Card (Apple Liquid Glass Card, Radius 28dp) ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = ObsidianCard.copy(alpha = 0.85f)),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, AppleLiquidGlassBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            val h = this.size.height
                            // Physical top specular sheen reflection (Reference 1 & 2)
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.12f),
                                        Color.White.copy(alpha = 0.02f),
                                        Color.Transparent
                                    ),
                                    startY = 0f,
                                    endY = h * 0.35f
                                )
                            )
                        }
                ) {
                    ProfileBannerBackground(
                        bannerKey = userState.activeBannerTheme,
                        animate = isTabActive,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Interactive Profile Orbit Stage with NFT / Collectible bubbles & Avatar Picker
                        val hasAura = userState.activeAvatarAura != null
                        val targetHeroStageSize = when {
                            floatingItems.isNotEmpty() -> 196.dp
                            hasAura -> 114.dp
                            else -> 98.dp
                        }
                        val heroStageSize by animateDpAsState(
                            targetValue = targetHeroStageSize,
                            animationSpec = spring(
                                dampingRatio = 0.82f,
                                stiffness = 260f
                            ),
                            label = "hero_stage_size"
                        )
                        Box(
                            modifier = Modifier
                                .size(heroStageSize)
                                .testTag("profile_avatar_picker"),
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileFloatingAvatarStage(
                                avatarPath = userState.avatarUri,
                                frameKey = userState.activeFrame,
                                auraKey = userState.activeAvatarAura,
                                floatingItems = floatingItems,
                                animate = isTabActive,
                                onAvatarClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onBubbleClick = { inspectedFloatingBubble = it },
                                stageSize = heroStageSize,
                                avatarSize = 88.dp
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .offset(x = 31.dp, y = 31.dp)
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(AppleAccentBlue)
                                        .border(1.5.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = "Выбрать фото профиля",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        // Nickname, Admin pill, status badge, edit button & Epoch label
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AnimatedVisibility(
                                    visible = userState.isAdminUnlocked && userState.showAdminBadge && userState.adminBadgeBeforeNick,
                                    enter = fadeIn(tween(240)) + expandHorizontally(spring(dampingRatio = 0.84f, stiffness = 320f)),
                                    exit = fadeOut(tween(180)) + shrinkHorizontally(tween(200))
                                ) {
                                    AdminAdaptiveBadgePill(
                                        userState = userState,
                                        compact = false,
                                        animate = isTabActive,
                                        onClick = { showAdminInfoDialog = true }
                                    )
                                }

                                AnimatedNicknameText(
                                    nickname = userState.effectiveNickname,
                                    effectKey = userState.activeNickEffect,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    animate = isTabActive,
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                AnimatedVisibility(
                                    visible = userState.isAdminUnlocked && userState.showAdminBadge && !userState.adminBadgeBeforeNick,
                                    enter = fadeIn(tween(240)) + expandHorizontally(spring(dampingRatio = 0.84f, stiffness = 320f)),
                                    exit = fadeOut(tween(180)) + shrinkHorizontally(tween(200))
                                ) {
                                    AdminAdaptiveBadgePill(
                                        userState = userState,
                                        compact = false,
                                        animate = isTabActive,
                                        onClick = { showAdminInfoDialog = true }
                                    )
                                }

                                // Pencil: round glass button with 48.dp touch target & liquidPress
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .liquidPress(
                                            onClick = {
                                                renameInputText = userState.nickname
                                                showRenameDialog = true
                                            },
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x1F22283C))
                                            .border(BorderStroke(1.dp, AppleLiquidGlassBorder), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Изменить имя",
                                            tint = AppleAccentBlueLight,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            val faction = GameData.factions.find { it.key == userState.factionId }
                            AnimatedVisibility(
                                visible = userState.activeStatusBadge != null || faction != null,
                                enter = fadeIn(tween(260)) +
                                    expandVertically(spring(dampingRatio = 0.85f, stiffness = 300f)) +
                                    scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.85f, stiffness = 300f)),
                                exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (userState.activeStatusBadge != null) {
                                        val badgeMeta = ProfileCosmeticsCatalog.findStatusBadge(userState.activeStatusBadge)
                                        Box(
                                            modifier = Modifier.infoHint(
                                                title = badgeMeta?.title ?: "Бейдж статуса",
                                                category = "Статусный бейдж",
                                                description = badgeMeta?.description?.takeIf { it.isNotBlank() }
                                                    ?: "Декоративный значок, отображаемый рядом с вашим ником и в таблице лидеров. Новые бейджи открываются за уровень, престиж и достижения.",
                                                icon = Icons.Default.WorkspacePremium,
                                                accentColor = badgeMeta?.glowColor ?: GoldAccent,
                                                shape = CircleShape
                                            )
                                        ) {
                                            ProfileStatusBadgePill(
                                                badgeKey = userState.activeStatusBadge,
                                                compact = false,
                                                animate = isTabActive
                                            )
                                        }
                                    }
                                    if (faction != null) {
                                        Box(
                                            modifier = Modifier.infoHint(
                                                title = faction.name,
                                                category = "Фракция • ${faction.tag}",
                                                description = faction.description,
                                                icon = Icons.Default.Shield,
                                                accentColor = LocalThemeAccentColor.current,
                                                metrics = listOf(
                                                    InfoHintMetric("Тег", faction.tag, LocalThemeAccentColor.current),
                                                    InfoHintMetric("Мин. уровень", "Lvl ${faction.minLevel}", GoldAccent)
                                                ),
                                                shape = CircleShape
                                            )
                                        ) {
                                            com.example.utils.ProfileFactionBadgePill(
                                                faction = faction,
                                                userState = userState,
                                                compact = false,
                                                animate = isTabActive
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "Уровень ${userState.level} • ${getPlayerTitle(userState.level)}",
                                color = Text60,
                                fontSize = 13.sp
                            )
                        }

                        // Divider (White 8%)
                        HorizontalDivider(color = White08, thickness = 0.5.dp)

                        // "Баланс" and "Имущество" in two frosted Liquid Glass capsules
                        val totalProperty = viewModel.calculateTotalPropertyValue()
                        val balanceStr = String.format("%,d $", userState.balance)
                        val propertyStr = String.format("%,d $", totalProperty)
                        val statFontSize = if (maxOf(balanceStr.length, propertyStr.length) >= 13) 14.5.sp else 17.sp
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .infoHint(
                                        title = "Баланс (наличные)",
                                        category = "Финансы",
                                        description = "Доступные игровые доллары, которые можно сразу тратить в автосалоне, на кейсы, тюнинг, бизнесы и покупку криптовалюты RPCoin.",
                                        icon = Icons.Default.MonetizationOn,
                                        accentColor = MoneyGreen,
                                        metrics = listOf(
                                            InfoHintMetric("Сейчас", balanceStr, MoneyGreen)
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        enforceMinTouchTarget = false
                                    ),
                                color = Color(0x1EFFFFFF),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.16f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(text = "Баланс", color = Text60, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = balanceStr,
                                        color = MoneyGreen,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = statFontSize,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .infoHint(
                                        title = "Общее имущество",
                                        category = "Состояние",
                                        description = "Суммарная оценка всех ваших активов: наличных денег, автомобилей с тюнингом, недвижимости, яхт, бизнесов и криптовалюты RPCoin.",
                                        icon = Icons.Default.AccountBalanceWallet,
                                        accentColor = PropertyWhite,
                                        metrics = listOf(
                                            InfoHintMetric("Оценка", propertyStr, PropertyWhite)
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        enforceMinTouchTarget = false
                                    ),
                                color = Color(0x1EFFFFFF),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.16f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(text = "Имущество", color = Text60, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = propertyStr,
                                        color = PropertyWhite,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = statFontSize,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // 5. Active Phone & SIM Banner (Frosted Liquid Glass matching theme & active device)
                        val activePhone = remember(userState.activePhoneKey) {
                            com.example.utils.PhoneCatalog.phones.find { it.key == userState.activePhoneKey }
                        }
                        val incomeBonus = viewModel.getActivePhoneIncomeMultiplier()
                        val themeAccent = MaterialTheme.colorScheme.primary
                        val phoneAccentColor = remember(activePhone, themeAccent) {
                            if (activePhone != null) {
                                runCatching {
                                    Color(android.graphics.Color.parseColor(activePhone.accentColorHex))
                                }.getOrDefault(themeAccent)
                            } else {
                                themeAccent
                            }
                        }
                        val animatedPhoneAccent by animateColorAsState(
                            targetValue = phoneAccentColor,
                            animationSpec = Motion.smoothSpec(),
                            label = "profile_phone_accent"
                        )
                        val phoneTileTintAlpha by animateFloatAsState(
                            targetValue = if (activePhone != null) 0.16f else 0.08f,
                            animationSpec = Motion.smoothSpec(),
                            label = "profile_phone_tint_alpha"
                        )
                        val phoneBorderAlpha by animateFloatAsState(
                            targetValue = if (activePhone != null) 0.44f else 0.24f,
                            animationSpec = Motion.smoothSpec(),
                            label = "profile_phone_border_alpha"
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                                .liquidPress(
                                    onClick = { showSmartphoneDialog = true },
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0x58060E20),
                                            animatedPhoneAccent.copy(alpha = phoneTileTintAlpha)
                                        )
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    brush = Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.28f),
                                            animatedPhoneAccent.copy(alpha = phoneBorderAlpha),
                                            Color.White.copy(alpha = 0.10f)
                                        )
                                    ),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .drawBehind {
                                    drawLine(
                                        color = Color.White.copy(alpha = 0.24f),
                                        start = Offset(12f, 1f),
                                        end = Offset(size.width - 12f, 1f),
                                        strokeWidth = 1f
                                    )
                                }
                                .testTag("profile_phone_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    PhoneBrandLogo(
                                        brand = activePhone?.brand ?: "",
                                        phoneKey = activePhone?.key ?: "",
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = activePhone?.name ?: "Телефон не подключен",
                                            color = Text100,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = when {
                                                !userState.activePhoneNumber.isNullOrBlank() -> userState.activePhoneNumber!!
                                                activePhone != null -> "Нажмите, чтобы настроить SIM"
                                                else -> "Нажмите, чтобы выбрать телефон и SIM"
                                            },
                                            color = if (!userState.activePhoneNumber.isNullOrBlank()) CrystalTeal else Text60,
                                            fontSize = 12.sp,
                                            fontWeight = if (!userState.activePhoneNumber.isNullOrBlank()) FontWeight.Medium else FontWeight.Normal,
                                            fontFamily = if (!userState.activePhoneNumber.isNullOrBlank()) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AnimatedVisibility(
                                        visible = incomeBonus > 0.0,
                                        enter = fadeIn(Motion.smoothSpec()) + scaleIn(initialScale = 0.85f),
                                        exit = fadeOut(Motion.snappySpec()) + scaleOut(targetScale = 0.85f)
                                    ) {
                                        Surface(
                                            color = MoneyGreen.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(0.5.dp, MoneyGreen.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = "+${(incomeBonus * 100).toInt()}% доход",
                                                color = MoneyGreen,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                        contentDescription = "Настройки SIM",
                                        tint = Text60,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- 1.5 Business Passive Income Block (iOS Cell Style, Blue Tint Tile) ---
        item {
            AnimatedContent(
                targetState = ownedBusinesses.isNotEmpty(),
                transitionSpec = {
                    (fadeIn(Motion.smoothSpec()) + expandVertically(Motion.smoothSpec()))
                        .togetherWith(fadeOut(Motion.snappySpec()) + shrinkVertically(Motion.smoothSpec()))
                },
                label = "profile_business_collect_state"
            ) { hasBiz ->
                if (hasBiz) {
                    BusinessProfitCollectCard(
                        viewModel = viewModel,
                        ownedBusinesses = ownedBusinesses
                    )
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = ObsidianCard.copy(alpha = 0.85f)),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, AppleLiquidGlassBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(AppleAccentBlue.copy(alpha = 0.16f))
                                        .border(0.5.dp, AppleAccentBlue.copy(alpha = 0.35f), RoundedCornerShape(13.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Work,
                                        contentDescription = "Бизнес",
                                        tint = AppleAccentBlueLight,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Пассивный доход от бизнесов",
                                        color = Text100,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp
                                    )
                                    Text(
                                        text = "У вас нет бизнесов. Приобретайте в Магазине!",
                                        color = Text60,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- 2. Licenses Block (iOS Cell Style, Blue Tint Tile) ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = ObsidianCard.copy(alpha = 0.85f)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, AppleLiquidGlassBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(AppleAccentBlue.copy(alpha = 0.16f))
                                .border(0.5.dp, AppleAccentBlue.copy(alpha = 0.35f), RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Badge,
                                contentDescription = "Лицензии",
                                tint = AppleAccentBlueLight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Документы и Лицензии",
                            color = Text100,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.Top
                    ) {
                        LicenseItem(name = "Права вождения", active = userState.hasDriverLicense)
                        LicenseItem(name = "Элитная лиц.", active = userState.hasLuxuryLicense)
                        LicenseItem(name = "Клуб Казино", active = userState.hasCasinoLicense)
                    }
                }
            }
        }

        // --- Properties (Real Estate & Yacht) Block (iOS Cell Style, Blue Tint Tile) ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = ObsidianCard.copy(alpha = 0.85f)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, AppleLiquidGlassBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(AppleAccentBlue.copy(alpha = 0.16f))
                                .border(0.5.dp, AppleAccentBlue.copy(alpha = 0.35f), RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Apartment,
                                contentDescription = "Недвижимость",
                                tint = AppleAccentBlueLight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Личное Имущество",
                            color = Text100,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }

                    val ownedPropKeys = remember(userState.ownedHouseKey, userState.ownedYachtKey, userState.ownedLuxuryProperties) {
                        viewModel.getOwnedPropertyKeys(userState)
                    }
                    val allOwnedProps = remember(ownedPropKeys) {
                        com.example.utils.GameData.properties.filter { ownedPropKeys.contains(it.key) }
                    }
                    val ownedHouses = allOwnedProps.filter { it.type == com.example.utils.PropertyType.HOUSE }
                    val ownedYachts = allOwnedProps.filter { it.type == com.example.utils.PropertyType.YACHT }
                    val ownedEstates = allOwnedProps.filter { it.type == com.example.utils.PropertyType.BUSINESS }

                    // Houses Display (all owned houses)
                    if (ownedHouses.isEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Home,
                                    contentDescription = "Дом",
                                    tint = AlertRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Место проживания", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Отсутствует", color = AlertRed, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Text(
                                text = "Нет жилья",
                                color = AlertRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .background(AlertRed.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        ownedHouses.forEachIndexed { idx, house ->
                            if (idx > 0) HorizontalDivider(color = SteelGray.copy(alpha = 0.5f), thickness = 0.5.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Home,
                                        contentDescription = "Дом",
                                        tint = NeonGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (ownedHouses.size > 1) "Жильё #${idx + 1}" else "Место проживания",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = house.name,
                                            color = GoldAccent,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AlertRed.copy(alpha = 0.18f))
                                        .border(0.8.dp, AlertRed.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                        .clickable { propertyToSell = house }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Продать", color = AlertRed, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = SteelGray.copy(alpha = 0.5f), thickness = 0.5.dp)

                    // Yachts Display (all owned yachts)
                    if (ownedYachts.isEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DirectionsBoat,
                                    contentDescription = "Яхта",
                                    tint = SkyBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Личная яхта", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Отсутствует", color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Text(
                                text = "Нет яхты",
                                color = TextMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .infoHint(
                                        title = "Личная яхта",
                                        category = "Статус и активы",
                                        description = "Престижный актив для миллионеров. Повышает общую стоимость имущества и выделяет вас среди других игроков. Купить яхту можно в разделе «Магазин».",
                                        icon = Icons.Default.DirectionsBoat,
                                        accentColor = SkyBlue,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .background(SteelGray, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        ownedYachts.forEachIndexed { idx, yacht ->
                            if (idx > 0) HorizontalDivider(color = SteelGray.copy(alpha = 0.5f), thickness = 0.5.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DirectionsBoat,
                                        contentDescription = "Яхта",
                                        tint = SkyBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (ownedYachts.size > 1) "Яхта #${idx + 1}" else "Личная яхта",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = yacht.name,
                                            color = GoldAccent,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AlertRed.copy(alpha = 0.18f))
                                        .border(0.8.dp, AlertRed.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                        .clickable { propertyToSell = yacht }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Продать", color = AlertRed, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }

                    // Luxury Assets / Estates Display
                    if (ownedEstates.isNotEmpty()) {
                        ownedEstates.forEach { luxury ->
                            HorizontalDivider(color = SteelGray.copy(alpha = 0.5f), thickness = 0.5.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Business,
                                        contentDescription = "Элитное имущество",
                                        tint = GoldAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(luxury.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = luxury.description,
                                            color = TextMuted,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AlertRed.copy(alpha = 0.18f))
                                        .border(0.8.dp, AlertRed.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                        .clickable { propertyToSell = luxury }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Продать", color = AlertRed, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    } else {
                        HorizontalDivider(color = SteelGray.copy(alpha = 0.5f), thickness = 0.5.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Business,
                                    contentDescription = "Элитное имущество",
                                    tint = TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Элитные активы", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "Личный Модуль МКС, Острова и др.",
                                        color = TextMuted,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = "Отсутствуют",
                                color = TextMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .infoHint(
                                        title = "Элитные активы",
                                        category = "Роскошь",
                                        description = "Редчайшие покупки эндгейма — частные острова, орбитальный модуль МКС и другие символы богатства. Резко увеличивают ваше состояние и рейтинг.",
                                        icon = Icons.Default.Business,
                                        accentColor = GoldAccent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .background(SteelGray, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // --- 3. Profile Tab Bar (Auto-Centering Liquid Glass Rail with Sliding Lens) ---
        item {
            val profileSubtabs = remember {
                listOf(
                    "DAILY" to "Квесты & Ачивки",
                    "EVENT" to "Сезонный Ивент",
                    "HALL_OF_FAME" to "Зал Славы & Рекорды",
                    "SYNDICATE" to "Синдикат",
                    "GARAGE" to "Гараж",
                    "BUSINESSES" to "Бизнесы",
                    "WATCHES" to "Коллекция Часов",
                    "CUSTOM" to "Оформление"
                )
            }
            AppleSubtabRail(
                items = profileSubtabs,
                selectedItem = activeProfileTab,
                onItemSelected = { activeProfileTab = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_subtab_rail")
            )
        }

        // --- 4. Animated Tab Content Panels ---
        item(key = "profile_tab_body") {
            val profileTabOrder = remember {
                listOf("DAILY", "EVENT", "HALL_OF_FAME", "SYNDICATE", "GARAGE", "BUSINESSES", "WATCHES", "CUSTOM")
            }
            AnimatedContent(
                targetState = activeProfileTab,
                transitionSpec = {
                    val fromIdx = profileTabOrder.indexOf(initialState)
                    val toIdx = profileTabOrder.indexOf(targetState)
                    iosTabContentTransition(if (toIdx >= fromIdx) 1 else -1)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .subtabSwipeNavigation(
                        tabs = profileTabOrder,
                        selectedTab = activeProfileTab,
                        onSelectTab = { activeProfileTab = it }
                    ),
                label = "profile_tab_content"
            ) { targetTab ->
                when (targetTab) {
                    "DAILY" -> DailyRewardsAndQuestsPanel(
                        viewModel = viewModel,
                        userState = userState,
                        ownedCars = ownedCars,
                        ownedBusinesses = ownedBusinesses,
                        ownedNfts = ownedNfts,
                        ownedPhoneNumbers = ownedPhoneNumbers,
                        context = context
                    )

                    "EVENT" -> SeasonalEventCalendarPanel(
                        viewModel = viewModel,
                        userState = userState,
                        context = context
                    )

                    "HALL_OF_FAME" -> HallOfFamePanel(
                        viewModel = viewModel,
                        userState = userState,
                        ownedCars = ownedCars,
                        ownedBusinesses = ownedBusinesses
                    )

                    "SYNDICATE" -> SyndicatePanel(
                        viewModel = viewModel,
                        userState = userState,
                        context = context,
                        onRequestConfirm = { title, desc, action ->
                            pendingProfilePurchase = Triple(title, desc, action)
                        }
                    )

                    "GARAGE" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val maxGarageSlots = 3 + userState.garagesCount
                        val nextGarageCost = 150_000L * (userState.garagesCount + 1)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ваш гараж (${ownedCars.size}/$maxGarageSlots мест)",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (ownedCars.isEmpty()) {
                                Text(
                                    text = "Пусто",
                                    color = TextMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }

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
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp)
                                        .infoHint(
                                            title = "Вместимость гаража",
                                            category = "Гараж",
                                            description = "Показывает, сколько автомобилей сейчас стоит в вашем гараже и сколько мест доступно. Расширить гараж можно кнопкой «+1 место» (максимум 7 расширений).",
                                            icon = Icons.Default.Garage,
                                            accentColor = AppleAccentBlueLight,
                                            metrics = listOf(
                                                InfoHintMetric("Занято", "${ownedCars.size} / $maxGarageSlots", MoneyGreen)
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            enforceMinTouchTarget = false
                                        ),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Вместимость: ${ownedCars.size} / $maxGarageSlots авто",
                                        color = Color.White,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (userState.garagesCount < 7) {
                                            "Следующее место: ${String.format("%,d", nextGarageCost)} $"
                                        } else {
                                            "Максимальный размер гаража"
                                        },
                                        color = if (userState.garagesCount < 7) TextMuted else NeonGreen,
                                        fontSize = 11.sp
                                    )
                                }
                                if (userState.garagesCount < 7) {
                                    ApplePrimaryButton(
                                        text = "+1 место",
                                        onClick = {
                                            pendingProfilePurchase = Triple(
                                                "Расширение гаража",
                                                "Добавить 1 дополнительное парковочное место за ${String.format("%,d", nextGarageCost)} $?",
                                                {
                                                    viewModel.buyGarage { err ->
                                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            )
                                        },
                                        fontSize = 11.5.sp,
                                        minHeight = 36.dp,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("profile_expand_garage_button")
                                    )
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = ownedCars.isEmpty(),
                            transitionSpec = { fadeIn(Motion.smoothSpec()).togetherWith(fadeOut(Motion.snappySpec())) },
                            label = "garage_empty_state"
                        ) { isEmpty ->
                            if (isEmpty) {
                                AppleGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(130.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DirectionsCar,
                                                contentDescription = "Пустой гараж",
                                                tint = TextMuted,
                                                modifier = Modifier.size(36.dp)
                                            )
                                            Text(
                                                text = "У вас пока нет машин.\nКупите в автосалоне!",
                                                color = TextMuted,
                                                fontSize = 13.sp,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            } else {
                                val sortedGarageCars = remember(ownedCars) {
                                    ownedCars.sortedWith(
                                        compareByDescending<InventoryCar> { it.isFavorite }
                                            .thenByDescending { it.acquiredAt }
                                    )
                                }
                                val itemHeights = remember { mutableStateMapOf<Int, Int>() }
                                val gapPx = with(LocalDensity.current) { 12.dp.roundToPx() }
                                val fallbackHeightPx = with(LocalDensity.current) { 224.dp.roundToPx() }

                                // Precompute exact target Y offsets so every car glides smoothly instead of teleporting
                                val targetPositions = remember(sortedGarageCars, itemHeights.toMap(), gapPx, fallbackHeightPx) {
                                    val positions = mutableMapOf<Int, Int>()
                                    var yCursor = 0
                                    sortedGarageCars.forEach { car ->
                                        positions[car.id] = yCursor
                                        val h = itemHeights[car.id] ?: fallbackHeightPx
                                        yCursor += h + gapPx
                                    }
                                    positions to (yCursor - gapPx).coerceAtLeast(0)
                                }
                                val targetYMap = targetPositions.first
                                val totalHeightDp = with(LocalDensity.current) { targetPositions.second.toDp() }
                                val animatedTotalHeight by animateDpAsState(
                                    targetValue = totalHeightDp,
                                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 260f),
                                    label = "garage_total_height"
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(animatedTotalHeight)
                                ) {
                                    sortedGarageCars.forEach { car ->
                                        key(car.id) {
                                            val model = GameData.cars.find { it.key == car.carKey }
                                            if (model != null) {
                                                val targetY = (targetYMap[car.id] ?: 0).toFloat()
                                                val animatedY by animateFloatAsState(
                                                    targetValue = targetY,
                                                    animationSpec = spring(
                                                        dampingRatio = 0.80f,
                                                        stiffness = 220f
                                                    ),
                                                    label = "garage_car_y_${car.id}"
                                                )
                                                val isMoving = kotlin.math.abs(animatedY - targetY) > 6f
                                                val liftScale by animateFloatAsState(
                                                    targetValue = if (isMoving) 1.025f else 1f,
                                                    animationSpec = spring(
                                                        dampingRatio = 0.72f,
                                                        stiffness = 340f
                                                    ),
                                                    label = "garage_car_lift_${car.id}"
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .wrapContentHeight(align = Alignment.Top, unbounded = true)
                                                        .zIndex(if (isMoving) 3f else if (car.isFavorite) 1.5f else 1f)
                                                        .graphicsLayer {
                                                            translationY = animatedY
                                                            scaleX = liftScale
                                                            scaleY = liftScale
                                                        }
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .onSizeChanged { size ->
                                                                if (size.height > 0 && itemHeights[car.id] != size.height) {
                                                                    itemHeights[car.id] = size.height
                                                                }
                                                            }
                                                    ) {
                                                        CarInventoryItem(
                                                            car = car,
                                                            model = model,
                                                            epochKey = activeEpoch.key,
                                                            onInspectClick = { selectedInspectCar = car },
                                                        onToggleFavoriteClick = {
                                                            viewModel.toggleCarFavorite(car) { nowFav ->
                                                                val msg = if (nowFav) {
                                                                    "★ Добавлено в избранное — защита от продажи и казино"
                                                                } else {
                                                                    "Убрано из избранного"
                                                                }
                                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                            }
                                                        },
                                                        onSellClick = {
                                                            if (car.isFavorite) {
                                                                Toast.makeText(
                                                                    context,
                                                                    "Машина в избранном! Нажмите на звезду, чтобы снять защиту.",
                                                                    Toast.LENGTH_SHORT
                                                                ).show()
                                                            } else {
                                                                carToSell = car
                                                            }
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
                    }

                    "WATCHES" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Коллекция роскошных часов",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )

                        val ownedSet = remember(userState.purchasedWatches) {
                            userState.purchasedWatches.split(",").map { it.trim() }.toSet()
                        }
                        val ownedWatchesList = availableWatches.filter { ownedSet.contains(it.key) }

                        AnimatedContent(
                            targetState = ownedWatchesList.isEmpty(),
                            transitionSpec = { fadeIn(Motion.smoothSpec()).togetherWith(fadeOut(Motion.snappySpec())) },
                            label = "watches_empty_state"
                        ) { isEmpty ->
                            if (isEmpty) {
                                AppleGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(text = "⌚", fontSize = 40.sp)
                                        Text(
                                            text = "У вас пока нет роскошных часов",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "Вы можете приобрести эксклюзивные часы во вкладке «Часы» в Магазине, чтобы получать прибавку к вашему пассивному и активному доходу!",
                                            color = TextMuted,
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ownedWatchesList.forEach { watch ->
                                        key(watch.key) {
                                            AppleGlassCard(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(18.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(14.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        modifier = Modifier.weight(1f),
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(44.dp)
                                                                .background(SteelGray.copy(alpha = 0.15f), CircleShape)
                                                                .border(1.dp, GoldAccent, CircleShape),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(watch.emoji, fontSize = 22.sp)
                                                        }
                                                        Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                                                            Text(watch.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                            Text(watch.desc, color = TextMuted, fontSize = 10.sp)
                                                            Text(
                                                                "Бонус: +${(watch.multiplierBonus * 100).toInt()}% к доходам",
                                                                color = NeonGreen,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 11.sp
                                                            )
                                                        }
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .background(GoldAccent.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                                                            .border(1.dp, GoldAccent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                                    ) {
                                                        Text(
                                                            text = "В КОЛЛЕКЦИИ",
                                                            color = GoldAccent,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 9.sp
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

                    "CUSTOM" -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        val hasAnyCosmetic = userState.activeFrame != null ||
                            userState.activeNickEffect != null ||
                            userState.activeBannerTheme != null ||
                            userState.activeStatusBadge != null ||
                            userState.activeAvatarAura != null

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Студия оформления профиля",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            AnimatedVisibility(
                                visible = hasAnyCosmetic,
                                enter = fadeIn(Motion.smoothSpec()) + scaleIn(initialScale = 0.85f),
                                exit = fadeOut(Motion.snappySpec()) + scaleOut(targetScale = 0.85f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .liquidPress(
                                            onClick = {
                                                viewModel.applyProfileCosmeticPreset(null, null, null, null, null)
                                                Toast.makeText(context, "Стиль профиля сброшен на стандартный", Toast.LENGTH_SHORT).show()
                                            },
                                            shape = CircleShape
                                        )
                                        .clip(CircleShape)
                                        .background(Color(0x22FF453A))
                                        .border(0.8.dp, Color(0x66FF453A), CircleShape)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("custom_reset_all_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Сбросить",
                                        color = Color(0xFFFF8A80),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // 1. Live Preview Card with floating collectible bubbles, aura, status badge & admin pill
                        AppleGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                ProfileBannerBackground(
                                    bannerKey = userState.activeBannerTheme,
                                    modifier = Modifier.matchParentSize()
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    val previewStageSize = when {
                                        floatingItems.isNotEmpty() -> 108.dp
                                        userState.activeAvatarAura != null -> 76.dp
                                        else -> 68.dp
                                    }
                                    ProfileFloatingAvatarStage(
                                        avatarPath = userState.avatarUri,
                                        frameKey = userState.activeFrame,
                                        auraKey = userState.activeAvatarAura,
                                        floatingItems = floatingItems.take(4),
                                        onBubbleClick = { inspectedFloatingBubble = it },
                                        stageSize = previewStageSize,
                                        avatarSize = 60.dp
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(
                                            text = "ПРЕДПРОСМОТР ПРОФИЛЯ",
                                            color = AppleAccentBlueLight,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (userState.isAdminUnlocked && userState.showAdminBadge && userState.adminBadgeBeforeNick) {
                                                AdminAdaptiveBadgePill(userState = userState, compact = true)
                                            }
                                            AnimatedNicknameText(
                                                nickname = userState.effectiveNickname,
                                                effectKey = userState.activeNickEffect,
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (userState.isAdminUnlocked && userState.showAdminBadge && !userState.adminBadgeBeforeNick) {
                                                AdminAdaptiveBadgePill(userState = userState, compact = true)
                                            }
                                        }
                                        if (userState.activeStatusBadge != null) {
                                            ProfileStatusBadgePill(badgeKey = userState.activeStatusBadge, compact = true)
                                        }
                                        Text(
                                            text = "Ур. ${userState.level} • Престиж ${userState.prestigeLevel} • Пузырьков: ${floatingItems.size}",
                                            color = Text60,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }

                        // 2. One-Tap Curated Liquid Glass Style Presets Showcase
                        val visiblePresets = remember(userState.isAdminUnlocked) { ProfileCosmeticsCatalog.visiblePresets(userState) }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Готовые стили (1 клик)",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${visiblePresets.size} тем",
                                    color = AppleAccentBlueLight,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            val presetsListState = androidx.compose.foundation.lazy.rememberLazyListState()
                            LazyRow(
                                state = presetsListState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScrollEdgeFade(presetsListState, startFade = 16.dp, endFade = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp)
                            ) {
                                items(visiblePresets, key = { it.key }) { preset ->
                                    val unlocked = ProfileCosmeticsCatalog.isUnlocked(
                                        minLevel = preset.minLevel,
                                        minPrestige = preset.minPrestige,
                                        state = userState,
                                        adminOnly = preset.adminOnly
                                    )
                                    val isApplied = userState.activeFrame == preset.frameKey &&
                                        userState.activeNickEffect == preset.nickEffectKey &&
                                        userState.activeBannerTheme == preset.bannerThemeKey &&
                                        userState.activeStatusBadge == preset.statusBadgeKey &&
                                        userState.activeAvatarAura == preset.avatarAuraKey
                                    val reqLabel = buildCosmeticReqText(preset.minLevel, preset.minPrestige, preset.adminOnly)

                                    val presetBorderColor by animateColorAsState(
                                        targetValue = when {
                                            isApplied -> MoneyGreen.copy(alpha = 0.85f)
                                            unlocked -> preset.accentColor.copy(alpha = 0.55f)
                                            else -> White08
                                        },
                                        animationSpec = Motion.smoothSpec(),
                                        label = "preset_border_${preset.key}"
                                    )
                                    val pillBgColor by animateColorAsState(
                                        targetValue = when {
                                            isApplied -> MoneyGreen.copy(alpha = 0.24f)
                                            unlocked -> preset.accentColor.copy(alpha = 0.22f)
                                            else -> Color(0x33000000)
                                        },
                                        animationSpec = Motion.smoothSpec(),
                                        label = "preset_pill_bg_${preset.key}"
                                    )
                                    val pillBorderColor by animateColorAsState(
                                        targetValue = when {
                                            isApplied -> MoneyGreen.copy(alpha = 0.70f)
                                            unlocked -> preset.accentColor.copy(alpha = 0.55f)
                                            else -> White08
                                        },
                                        animationSpec = Motion.smoothSpec(),
                                        label = "preset_pill_border_${preset.key}"
                                    )

                                    Card(
                                        modifier = Modifier
                                            .width(166.dp)
                                            .liquidPress(
                                                onClick = {
                                                    if (!unlocked) {
                                                        Toast.makeText(context, "Требуется: $reqLabel", Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        viewModel.applyProfileCosmeticPreset(
                                                            frameKey = preset.frameKey,
                                                            nickEffectKey = preset.nickEffectKey,
                                                            bannerThemeKey = preset.bannerThemeKey,
                                                            statusBadgeKey = preset.statusBadgeKey,
                                                            avatarAuraKey = preset.avatarAuraKey
                                                        )
                                                        Toast.makeText(context, "Применён стиль «${preset.title}»!", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                shape = RoundedCornerShape(22.dp)
                                            )
                                            .clip(RoundedCornerShape(22.dp))
                                            .testTag("preset_card_${preset.key}"),
                                        colors = CardDefaults.cardColors(containerColor = ObsidianCard.copy(alpha = 0.88f)),
                                        shape = RoundedCornerShape(22.dp),
                                        border = BorderStroke(
                                            width = if (isApplied) 1.5.dp else 1.dp,
                                            color = presetBorderColor
                                        )
                                    ) {
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            ProfileBannerBackground(
                                                bannerKey = preset.bannerThemeKey,
                                                modifier = Modifier.matchParentSize(),
                                                animate = isApplied
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    ProfileStageAvatar(
                                                        avatarPath = userState.avatarUri,
                                                        frameKey = preset.frameKey,
                                                        auraKey = preset.avatarAuraKey,
                                                        size = 42.dp,
                                                        showBadgeIcon = false,
                                                        animate = isApplied
                                                    )
                                                    ProfileStatusBadgePill(
                                                        badgeKey = preset.statusBadgeKey,
                                                        compact = true,
                                                        animate = isApplied
                                                    )
                                                }
                                                AnimatedNicknameText(
                                                    nickname = preset.title,
                                                    effectKey = preset.nickEffectKey,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    animate = isApplied
                                                )
                                                Text(
                                                    text = preset.subtitle,
                                                    color = TextMuted,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(CircleShape)
                                                        .background(pillBgColor)
                                                        .border(
                                                            0.8.dp,
                                                            pillBorderColor,
                                                            CircleShape
                                                        )
                                                        .padding(vertical = 5.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = when {
                                                            isApplied -> "Активен ✓"
                                                            unlocked -> "Применить"
                                                            else -> "🔒 $reqLabel"
                                                        },
                                                        color = when {
                                                            isApplied -> MoneyGreen
                                                            unlocked -> Color.White
                                                            else -> TextMuted
                                                        },
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Categorized Customization Menu (opens blurred GlassDialogs)
                        val visibleFrames = remember(userState.isAdminUnlocked) { ProfileCosmeticsCatalog.visibleFrames(userState) }
                        val visibleNicks = remember(userState.isAdminUnlocked) { ProfileCosmeticsCatalog.visibleNickEffects(userState) }
                        val visibleBanners = remember(userState.isAdminUnlocked) { ProfileCosmeticsCatalog.visibleBannerThemes(userState) }
                        val visibleBadges = remember(userState.isAdminUnlocked) { ProfileCosmeticsCatalog.visibleStatusBadges(userState) }
                        val visibleAuras = remember(userState.isAdminUnlocked) { ProfileCosmeticsCatalog.visibleAvatarAuras(userState) }

                        val currentAuraTitle = ProfileCosmeticsCatalog.findAvatarAura(userState.activeAvatarAura)?.title ?: "Без ауры"
                        val currentBadgeTitle = ProfileCosmeticsCatalog.findStatusBadge(userState.activeStatusBadge)?.title ?: "Без бейджа"
                        val currentFrameTitle = ProfileCosmeticsCatalog.findFrame(userState.activeFrame)?.title ?: "Стандарт"
                        val currentNickTitle = ProfileCosmeticsCatalog.findNickEffect(userState.activeNickEffect)?.title ?: "Обычный"
                        val currentBannerTitle = ProfileCosmeticsCatalog.findBannerTheme(userState.activeBannerTheme)?.title ?: "Базовое стекло"

                        ProfileCustomCategoryTile(
                            emoji = "🖼️",
                            title = "Фото профиля",
                            subtitle = if (!userState.avatarUri.isNullOrBlank()) "Загружено фото из галереи" else "Выбрать фото без лишних прав",
                            badge = if (!userState.avatarUri.isNullOrBlank()) "Своё фото" else "Стандарт",
                            accent = AppleAccentBlueLight,
                            tag = "custom_cat_avatar",
                            onClick = { activeCustomDialog = "AVATAR" }
                        )

                        ProfileCustomCategoryTile(
                            emoji = "🎨",
                            title = "Готовые образы и темы",
                            subtitle = "Полные комплекты: рамка + аура + ник + фон",
                            badge = "${visiblePresets.size} стилей",
                            accent = Color(0xFF64D2FF),
                            tag = "custom_cat_presets",
                            onClick = { activeCustomDialog = "PRESETS" }
                        )

                        ProfileCustomCategoryTile(
                            emoji = "🫧",
                            title = "Пузырьки NFT и Аура",
                            subtitle = "Орбита вокруг аватара (${floatingItems.size}/6 актив.) • $currentAuraTitle",
                            badge = "${visibleAuras.size} аур",
                            accent = Color(0xFF00F5D4),
                            tag = "custom_cat_aura",
                            onClick = { activeCustomDialog = "AURA" }
                        )

                        ProfileCustomCategoryTile(
                            emoji = "🏷️",
                            title = "Статус-бейдж профиля",
                            subtitle = "Текущий: $currentBadgeTitle",
                            badge = "${visibleBadges.size} стилей",
                            accent = GoldAccent,
                            tag = "custom_cat_status",
                            onClick = { activeCustomDialog = "STATUS" }
                        )

                        ProfileCustomCategoryTile(
                            emoji = "💫",
                            title = "Рамки аватара",
                            subtitle = "Текущая: $currentFrameTitle",
                            badge = "${visibleFrames.size} рамок",
                            accent = Color(0xFF5E5CE6),
                            tag = "custom_cat_frame",
                            onClick = { activeCustomDialog = "FRAME" }
                        )

                        ProfileCustomCategoryTile(
                            emoji = "✨",
                            title = "Стиль никнейма",
                            subtitle = "Текущий: $currentNickTitle",
                            badge = "${visibleNicks.size} эффектов",
                            accent = Color(0xFFFF375F),
                            tag = "custom_cat_nick",
                            onClick = { activeCustomDialog = "NICK" }
                        )

                        ProfileCustomCategoryTile(
                            emoji = "🌌",
                            title = "Фон и сияние профиля",
                            subtitle = "Текущий: $currentBannerTitle",
                            badge = "${visibleBanners.size} тем",
                            accent = Color(0xFF30D158),
                            tag = "custom_cat_banner",
                            onClick = { activeCustomDialog = "BANNER" }
                        )

                        if (userState.isAdminUnlocked) {
                            ProfileCustomCategoryTile(
                                emoji = "🛡️",
                                title = "Админ-панель стиля",
                                subtitle = if (userState.showAdminBadge) {
                                    val pos = if (userState.adminBadgeBeforeNick) "слева от ника" else "справа от ника"
                                    "Бейдж ADMIN включён ($pos)"
                                } else {
                                    "Бейдж ADMIN скрыт • Секретные эффекты открыты"
                                },
                                badge = "ADMIN",
                                accent = Color(0xFF00F5D4),
                                tag = "custom_cat_admin",
                                onClick = { activeCustomDialog = "ADMIN" }
                            )
                        }
                    }

                    "BUSINESSES" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Мои коммерческие предприятия",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )

                        AnimatedContent(
                            targetState = ownedBusinesses.isEmpty(),
                            transitionSpec = { fadeIn(Motion.smoothSpec()).togetherWith(fadeOut(Motion.snappySpec())) },
                            label = "businesses_empty_state"
                        ) { isEmpty ->
                            if (isEmpty) {
                                AppleGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("💼", fontSize = 32.sp)
                                        Text(
                                            "У вас пока нет купленных бизнесов",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            "Вы можете купить предприятия в магазине, чтобы получать стабильный пассивный доход каждую минуту!",
                                            color = TextMuted,
                                            fontSize = 11.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            } else {
                                val nowMs = System.currentTimeMillis()
                                val totalIncome = ownedBusinesses.sumOf { GameViewModel.getEffectiveBusinessIncomePerMinute(it) }
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    AppleGlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(18.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text("Всего предприятий:", color = TextMuted, fontSize = 11.sp)
                                                Text("${ownedBusinesses.size}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text("Общий пассивный доход:", color = TextMuted, fontSize = 11.sp)
                                                Text("+${String.format("%,d", totalIncome)} $ / мин", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                            }
                                        }
                                    }

                                    ownedBusinesses.forEach { b ->
                                        key(b.id) {
                                            val effectiveIncome = GameViewModel.getEffectiveBusinessIncomePerMinute(b)
                                            val rawMinutes = (nowMs - b.lastCollectedAt).coerceAtLeast(0L) / 60000.0
                                            val isCapped = rawMinutes >= GameViewModel.MAX_BUSINESS_ACCUMULATION_MINUTES
                                            val minutesPassed = rawMinutes.coerceAtMost(GameViewModel.MAX_BUSINESS_ACCUMULATION_MINUTES)
                                            val accumulated = (effectiveIncome * minutesPassed).toLong()

                                            AppleGlassCard(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(16.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .padding(end = 8.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        val matchingModel = GameData.businesses.find { it.key == b.businessKey }
                                                        val emoji = matchingModel?.iconEmoji ?: "🏢"
                                                        Box(
                                                            modifier = Modifier
                                                                .size(36.dp)
                                                                .background(SteelGray.copy(alpha = 0.3f), RoundedCornerShape(8.dp)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(emoji, fontSize = 18.sp)
                                                        }
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(b.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            Text("Доход: +${String.format("%,d", effectiveIncome)} $/мин", color = NeonGreen, fontSize = 11.sp, maxLines = 1, softWrap = false)
                                                        }
                                                    }

                                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Text(
                                                            text = if (isCapped) {
                                                                "Накоплено: ${String.format("%,d", accumulated)} $ (4ч)"
                                                            } else {
                                                                "Накоплено: ${String.format("%,d", accumulated)} $"
                                                            },
                                                            color = GoldAccent,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 11.sp,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                        Button(
                                                            onClick = { businessToSell = b },
                                                            colors = ButtonDefaults.buttonColors(containerColor = AlertRed.copy(alpha = 0.2f)),
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                            modifier = Modifier.height(24.dp)
                                                        ) {
                                                            Text("Продать", color = AlertRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
                }
            }
        }

        // --- 5. Settings, Rebirth & Grant Controls ---
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Управление Прогрессом",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )

                    // 3. Energy Recovery Store Shortcut
                    val maxEnergy = 100 + userState.level * 5
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Восстановление энергии (${userState.energy}/$maxEnergy ⚡)",
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                        AppleSecondaryButton(
                            text = "⚡ Магазин энергии и бустеров",
                            onClick = { showEnergyShopDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_energy_shop_button")
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.5.dp)

                    // 4. Prestige/Rebirth Action
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.infoHint(
                                title = "Перерождение (Престиж)",
                                category = "Эндгейм",
                                description = "Сбрасывает уровень и текущий капитал, чтобы выдать +1 уровень Престижа. Это открывает редкие темы оформления, бейджи и усиливает постоянные бонусы навсегда.",
                                icon = Icons.Default.AutoAwesome,
                                accentColor = GoldAccent,
                                metrics = listOf(
                                    InfoHintMetric("Требования", "15 ур. и 5M $", GoldAccent),
                                    InfoHintMetric("Ваш престиж", "x${userState.prestigeLevel}", AppleAccentBlueLight)
                                ),
                                shape = RoundedCornerShape(8.dp)
                            )
                        ) {
                            Text("Перерождение (Престиж)", color = TextMuted, fontSize = 12.sp)
                            Icon(Icons.Default.Info, contentDescription = "Подробнее о престиже", tint = TextMuted, modifier = Modifier.size(13.dp))
                        }
                        ApplePrimaryButton(
                            text = "Сбросить прогресс (Нужен 15 ур. и 5,000,000 $)",
                            onClick = { showPrestigeConfirmDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.5.dp)

                    // 5. Anti-softlock Bankruptcy Grant
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.infoHint(
                                title = "Анти-софтлок (Грант поддержки)",
                                category = "Помощь",
                                description = "Страховка от полного банкротства: если у вас закончились и деньги, и энергия, грант выдаст стартовую сумму 500 $ и 15⚡, чтобы вы всегда могли продолжить игру.",
                                icon = Icons.Default.Support,
                                accentColor = MoneyGreen,
                                metrics = listOf(
                                    InfoHintMetric("Поддержка", "500 $ + 15 ⚡", MoneyGreen)
                                ),
                                shape = RoundedCornerShape(8.dp)
                            )
                        ) {
                            Text("Анти-софтлок (Грант поддержки)", color = TextMuted, fontSize = 12.sp)
                            Icon(Icons.Default.Info, contentDescription = "Подробнее о гранте", tint = TextMuted, modifier = Modifier.size(13.dp))
                        }
                        AppleSecondaryButton(
                            text = "Запросить 500$ + 15⚡ поддержки",
                            onClick = {
                                viewModel.claimStartingGrant(
                                    onSuccess = { amount ->
                                        grantSuccessAmount = amount
                                        showGrantSuccessDialog = true
                                    },
                                    onError = { err ->
                                        showGrantErrorDialog = err
                                    }
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.5.dp)

                    // 6. Google Cloud Save / Guest Mode Card
                    if (viewModel.currentUserId.isNullOrBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "👤 Гостевой режим",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(AttentionOrange.copy(alpha = 0.16f))
                                        .border(0.8.dp, AttentionOrange.copy(alpha = 0.45f), CircleShape)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "Без облака",
                                        color = AttentionOrange,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            AppleGlassNiche(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(
                                        text = "⚠️ Данные не сохраняются в облаке",
                                        color = AttentionOrange,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Прогресс, имущество, оформление и фото профиля хранятся только на этом устройстве и будут потеряны после удаления игры. Войдите через Google, чтобы сохранить всё в облако.",
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                        lineHeight = 14.5.sp
                                    )
                                }
                            }

                            ApplePrimaryButton(
                                text = if (isLinkingGoogleInProfile) "Подключение Google..." else "☁️ Войти через Google и сохранить",
                                enabled = !isLinkingGoogleInProfile,
                                onClick = {
                                    isLinkingGoogleInProfile = true
                                    val cm = CredentialManager.create(context)
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = cm,
                                        onAuthSuccess = {
                                            isLinkingGoogleInProfile = false
                                            Toast.makeText(
                                                context,
                                                "Google подключён! Прогресс сохраняется в облако.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        },
                                        onAuthError = { err ->
                                            isLinkingGoogleInProfile = false
                                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isLinkingGoogleInProfile = false
                                        }
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guest_link_google_button")
                            )

                            AppleSecondaryButton(
                                text = "Выйти на экран входа",
                                enabled = !isLinkingGoogleInProfile,
                                onClick = { showSignOutConfirmDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guest_exit_to_auth_button")
                            )
                        }
                    } else {
                        val formattedSyncTime = remember(lastCloudSyncAt) {
                            lastCloudSyncAt?.let { ts ->
                                SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(ts))
                            }
                        }
                        val syncStatusText = when (val st = cloudSyncState) {
                            is CloudSyncState.Syncing -> "Синхронизация с облаком..."
                            is CloudSyncState.Synced -> if (formattedSyncTime != null) "${st.message} • $formattedSyncTime" else st.message
                            is CloudSyncState.Error -> st.message
                            CloudSyncState.Idle -> if (formattedSyncTime != null) "Последнее сохр.: $formattedSyncTime" else "Автосинхронизация активна"
                        }
                        val syncStatusColor = when (cloudSyncState) {
                            is CloudSyncState.Syncing -> AppleAccentBlueLight
                            is CloudSyncState.Synced -> MoneyGreen
                            is CloudSyncState.Error -> AttentionOrange
                            CloudSyncState.Idle -> TextMuted
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "☁️ Облако Google",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MoneyGreen.copy(alpha = 0.16f))
                                        .border(0.8.dp, MoneyGreen.copy(alpha = 0.45f), CircleShape)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "Активно",
                                        color = MoneyGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = Color(0x1A5AC8FA),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.8.dp, AppleAccentBlueLight.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = "Google аккаунт",
                                        tint = AppleAccentBlueLight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = viewModel.currentUserEmail ?: "Google аккаунт",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            AppleGlassNiche(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = syncStatusText,
                                        color = syncStatusColor,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Прогресс, имущество, оформление и фото профиля автоматически сохраняются в вашем Google-аккаунте и доступны после переустановки.",
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                        lineHeight = 14.5.sp
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppleSecondaryButton(
                                    text = if (isCloudActionBusy || cloudSyncState is CloudSyncState.Syncing) "Сохранение..." else "Сохранить",
                                    enabled = !isCloudActionBusy && cloudSyncState !is CloudSyncState.Syncing,
                                    onClick = {
                                        isCloudActionBusy = true
                                        viewModel.syncNowToCloud(
                                            onSuccess = {
                                                isCloudActionBusy = false
                                                Toast.makeText(context, "Весь прогресс и фото сохранены в облако!", Toast.LENGTH_SHORT).show()
                                            },
                                            onError = { err ->
                                                isCloudActionBusy = false
                                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                            }
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cloud_save_now_button")
                                )
                                AppleSecondaryButton(
                                    text = "Восстановить",
                                    enabled = !isCloudActionBusy && cloudSyncState !is CloudSyncState.Syncing,
                                    onClick = {
                                        isCloudActionBusy = true
                                        viewModel.restoreFromCloud(
                                            onSuccess = { summary ->
                                                isCloudActionBusy = false
                                                cloudRestoreSummary = summary
                                                Toast.makeText(context, "Прогресс восстановлен из Google-аккаунта!", Toast.LENGTH_SHORT).show()
                                            },
                                            onError = { err ->
                                                isCloudActionBusy = false
                                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                            }
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cloud_restore_button")
                                )
                            }

                            AppleSecondaryButton(
                                text = "Выйти из аккаунта Google",
                                enabled = !isCloudActionBusy,
                                onClick = { showSignOutConfirmDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sign_out_google_button")
                            )
                        }
                    }
                }
            }
        }

        // --- Promo Codes Section ---
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(Color.White.copy(alpha = 0.08f), CircleShape)
                                .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VpnKey,
                                contentDescription = "Промокоды",
                                tint = AppleAccentBlueLight,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "Промокоды",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    Text(
                        text = "Вводите секретные промокоды от разработчиков, чтобы получать эксклюзивные награды, валюту или редкие авто!",
                        color = TextMuted,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )

                    OutlinedTextField(
                        value = promoInputText,
                        onValueChange = { promoInputText = it },
                        placeholder = { Text("Введите промокод...", color = TextMuted, fontSize = 13.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = GlassNicheBackground,
                            unfocusedContainerColor = GlassNicheBackground,
                            focusedBorderColor = AppleAccentBlue,
                            unfocusedBorderColor = GlassNicheBorder
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    ApplePrimaryButton(
                        text = "АКТИВИРОВАТЬ",
                        onClick = {
                            viewModel.activatePromoCode(
                                promoInputText,
                                onSuccess = { reward ->
                                    promoInputText = ""
                                    promoSuccessReward = reward
                                    showPromoSuccessDialog = true
                                },
                                onError = { error ->
                                    promoErrorMsg = error
                                    showPromoErrorDialog = true
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // --- PRESTIGE CONFIRM DIALOG ---
    if (showPrestigeConfirmDialog) {
        GlassDialog(
            onDismissRequest = { showPrestigeConfirmDialog = false },
            type = GlassDialogType.CONFIRM,
            title = "Вы действительно хотите переродиться?",
            text = "Вы сбросите текущий баланс, уровень и гараж до начального уровня.\n\nВзамен вы получите:\n⭐ Постоянный множитель к заработку (+50% за каждый уровень престижа)\n🚗 Подарочный автомобиль ВАЗ-2101 для быстрого старта!\n\nЭто действие необратимо!",
            confirmButton = {
                ApplePrimaryButton(
                    text = "Переродиться",
                    destructive = true,
                    onClick = {
                        showPrestigeConfirmDialog = false
                        viewModel.triggerRebirth(
                            onSuccess = {
                                showPrestigeSuccessDialog = true
                            },
                            onError = { err ->
                                showGrantErrorDialog = err
                            }
                        )
                    }
                )
            },
            dismissButton = {
                AppleSecondaryButton(
                    text = "Отмена",
                    onClick = { showPrestigeConfirmDialog = false }
                )
            }
        )
    }

    // --- PRESTIGE SUCCESS DIALOG ---
    if (showPrestigeSuccessDialog) {
        GlassDialog(
            onDismissRequest = { showPrestigeSuccessDialog = false },
            type = GlassDialogType.SUCCESS,
            title = "Перерождение успешно!",
            text = "Ваш прогресс сброшен. Поздравляем с новым уровнем престижа!\nПостоянный множитель увеличен, а стартовый автомобиль уже в вашем гараже!",
            confirmButton = {
                ApplePrimaryButton(
                    text = "В путь!",
                    onClick = { showPrestigeSuccessDialog = false },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    // --- GRANT SUCCESS DIALOG ---
    if (showGrantSuccessDialog) {
        GlassDialog(
            onDismissRequest = { showGrantSuccessDialog = false },
            type = GlassDialogType.SUCCESS,
            title = "Грант одобрен!",
            text = "Государство выделило вам $grantSuccessAmount$ социальной помощи и +15⚡ энергии, чтобы помочь вам подняться со дна!",
            confirmButton = {
                ApplePrimaryButton(
                    text = "Спасибо!",
                    onClick = { showGrantSuccessDialog = false },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    // --- GRANT ERROR DIALOG ---
    if (showGrantErrorDialog != null) {
        GlassDialog(
            onDismissRequest = { showGrantErrorDialog = null },
            type = GlassDialogType.FAILURE,
            title = "Отказ в гранте!",
            text = showGrantErrorDialog!!,
            confirmButton = {
                ApplePrimaryButton(
                    text = "Понятно",
                    onClick = { showGrantErrorDialog = null },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    // --- PROMO CODE DIALOGS ---
    if (showPromoSuccessDialog && promoSuccessReward != null) {
        val reward = promoSuccessReward!!
        GlassDialog(
            onDismissRequest = { showPromoSuccessDialog = false },
            type = GlassDialogType.SUCCESS,
            title = "🎉 УСПЕШНО АКТИВИРОВАНО!",
            confirmButton = {
                ApplePrimaryButton(
                    text = "Забрать награду",
                    onClick = { showPromoSuccessDialog = false },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Поздравляем! Вы получили следующие бонусы:",
                        color = TextLight,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )

                    AppleGlassNiche(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                        if (reward.cash > 0) {
                            val cashStr = "+${String.format(Locale.US, "%,d", reward.cash).replace(',', ' ')} $"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.AttachMoney, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Денежный бонус",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = cashStr,
                                    color = GoldAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (reward.cash >= 100_000_000L) 12.5.sp else 13.5.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (reward.energy > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Bolt, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(18.dp))
                                    Text("Энергия", color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    text = "+${reward.energy} ⚡",
                                    color = SkyBlue,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (reward.xp > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                                    Text("Опыт (XP)", color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    text = "+${reward.xp} XP",
                                    color = GoldAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (reward.cryptoMicro > 0L) {
                            val rpcVal = reward.cryptoMicro / 1_000_000L
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CurrencyBitcoin, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(18.dp))
                                    Text("RPCoin", color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    text = "+${String.format(Locale.US, "%,d", rpcVal).replace(',', ' ')} RPC",
                                    color = Color(0xFF00E5FF),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (reward.carKey != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                                    Text("Новый авто", color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    text = reward.carName ?: "Машина",
                                    color = NeonGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (!reward.customNote.isNullOrBlank()) {
                            Text(
                                text = reward.customNote,
                                color = GoldAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
        }

    if (showPromoErrorDialog) {
        GlassDialog(
            onDismissRequest = { showPromoErrorDialog = false },
            type = GlassDialogType.FAILURE,
            title = "❌ Ошибка активации",
            text = if (promoErrorMsg == "ошибка активации") {
                "Повторите попытку перепроверив промокод"
            } else {
                "$promoErrorMsg\n\nПовторите попытку перепроверив промокод"
            },
            confirmButton = {
                ApplePrimaryButton(
                    text = "Повторить",
                    destructive = true,
                    onClick = { showPromoErrorDialog = false },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    // --- RENAME DIALOG ---
    if (showRenameDialog) {
        val context = LocalContext.current
        GlassDialog(
            onDismissRequest = { showRenameDialog = false },
            title = "Изменить имя",
            confirmButton = {
                ApplePrimaryButton(
                    text = "Сохранить",
                    onClick = {
                        viewModel.updateNickname(renameInputText) { err ->
                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                        }
                        showRenameDialog = false
                    }
                )
            },
            dismissButton = {
                AppleSecondaryButton(
                    text = "Отмена",
                    onClick = { showRenameDialog = false }
                )
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Введите новое имя (макс. 15 символов):", color = TextLight, fontSize = 13.sp)
                OutlinedTextField(
                    value = renameInputText,
                    onValueChange = { renameInputText = it },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = SteelGray
                    ),
                    singleLine = true
                )
            }
        }
    }

    // --- CLOUD RESTORE SUMMARY DIALOG ---
    cloudRestoreSummary?.let { summary ->
        GlassDialog(
            onDismissRequest = { cloudRestoreSummary = null },
            type = GlassDialogType.SUCCESS,
            title = "Прогресс восстановлен",
            confirmButton = {
                ApplePrimaryButton(
                    text = "Отлично",
                    onClick = { cloudRestoreSummary = null },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        ) {
            val cloudRestoreScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScrollEdgeFade(cloudRestoreScroll, topFade = 18.dp, bottomFade = 28.dp)
                    .verticalScroll(cloudRestoreScroll),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Данные и фото профиля синхронизированы из вашего Google-аккаунта.",
                    color = TextLight,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                BackupSummaryCard(summary = summary)
            }
        }
    }

    // --- GOOGLE SIGN-OUT / EXIT GUEST CONFIRM DIALOG ---
    if (showSignOutConfirmDialog) {
        val isGuest = viewModel.currentUserId.isNullOrBlank()
        GlassDialog(
            onDismissRequest = { showSignOutConfirmDialog = false },
            type = GlassDialogType.CONFIRM,
            title = if (isGuest) "Выйти на экран входа?" else "Выйти из аккаунта Google?",
            text = if (isGuest) {
                "Вы вернётесь на экран входа, где можно войти через Google.\n\n⚠️ Напоминаем: в гостевом режиме прогресс хранится только локально и пропадёт при удалении игры."
            } else {
                "Перед выходом игра сохранит ваш текущий прогресс, имущество и фото профиля в облако.\n\nВы сможете в любой момент вернуться в этот аккаунт или выбрать другой."
            },
            confirmButton = {
                ApplePrimaryButton(
                    text = "Выйти",
                    destructive = !isGuest,
                    onClick = {
                        showSignOutConfirmDialog = false
                        if (isGuest) {
                            scope.launch { onBeforeSignOut?.invoke() }
                        } else {
                            val cm = CredentialManager.create(context)
                            signOutGoogleAccount(
                                credentialManager = cm,
                                scope = scope,
                                beforeSignOut = { onBeforeSignOut?.invoke() }
                            )
                        }
                    }
                )
            },
            dismissButton = {
                AppleSecondaryButton(
                    text = "Отмена",
                    onClick = { showSignOutConfirmDialog = false }
                )
            }
        )
    }

    // --- ENERGY RECOVERY SHOP DIALOG ---
    if (showEnergyShopDialog) {
        EnergyShopDialog(
            viewModel = viewModel,
            userState = userState,
            onDismissRequest = { showEnergyShopDialog = false }
        )
    }

    // --- Car Inspect & Tuning Dialog ---
    if (selectedInspectCar != null) {
        val car = selectedInspectCar!!
        val model = GameData.cars.find { it.key == car.carKey }
        
        if (model != null) {
            val (inspectName, inspectEmoji) = com.example.utils.EpochSkinMapper.getItemDisplay(
                epochKey = activeEpoch.key,
                baseItemKey = model.key,
                defaultName = model.name,
                defaultEmoji = model.emoji
            )
            GlassDialog(
                onDismissRequest = { selectedInspectCar = null },
                icon = { CarBrandLogo(carKey = model.key, modifier = Modifier.size(42.dp)) },
                title = inspectName,
                confirmButton = {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        AppleSecondaryButton(
                            text = "Закрыть",
                            onClick = { selectedInspectCar = null },
                            modifier = Modifier.widthIn(min = 140.dp)
                        )
                    }
                }
            ) {
                val inspectScrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScrollEdgeFade(inspectScrollState, topFade = 20.dp, bottomFade = 34.dp)
                        .verticalScroll(inspectScrollState)
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                        Text(
                            text = model.description,
                            color = TextMuted,
                            fontSize = 13.sp
                        )

                        HorizontalDivider(color = SteelGray, thickness = 0.5.dp)

                        // Visual Stats
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Редкость:", color = TextMuted, fontSize = 13.sp)
                            Text(
                                text = model.rarity.displayName,
                                color = Color(android.graphics.Color.parseColor(model.rarity.colorHex)),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Номерной знак:", color = TextMuted, fontSize = 13.sp)
                            if (car.customPlate != null) {
                                LicensePlateView(plate = car.customPlate)
                            } else {
                                Text(
                                    text = "Нет знака",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Тюнинг двигателя:", color = TextMuted, fontSize = 13.sp)
                            Text(
                                text = if (car.engineTuningLevel >= 3) "MAX (Stage 3)" else "Stage ${car.engineTuningLevel}/3",
                                color = if (car.engineTuningLevel > 0) NeonGreen else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Закись азота (Nitro):", color = TextMuted, fontSize = 13.sp)
                            Text(
                                text = if (car.nitroInstalled) "Установлено" else "Отсутствует",
                                color = if (car.nitroInstalled) MaterialTheme.colorScheme.primary else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Защита (Избранное):", color = TextMuted, fontSize = 13.sp)
                            Text(
                                text = if (car.isFavorite) "Включена ★" else "Выключена",
                                color = if (car.isFavorite) GoldAccent else Color.White.copy(alpha = 0.7f),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        HorizontalDivider(color = SteelGray, thickness = 0.5.dp)

                        // Upgrades buying buttons
                        Text(
                            text = "Улучшение автомобиля:",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )

                        // Tuning stage button
                        if (car.engineTuningLevel < 3) {
                            val tuningCost = (model.basePrice * 0.15).toLong()
                            ApplePrimaryButton(
                                text = "Тюнинг Stage ${car.engineTuningLevel + 1} (${String.format("%,d", tuningCost)} $)",
                                onClick = {
                                    val executeTune = {
                                        viewModel.tuneEngine(car, onSuccess = {
                                            scope.launch {
                                                selectedInspectCar = viewModel.inventoryCars.value.find { it.id == car.id }
                                            }
                                        }, onError = { err ->
                                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                        })
                                    }
                                    if (tuningCost >= 25_000L) {
                                        pendingProfilePurchase = Triple(
                                            "Подтверждение тюнинга",
                                            "Установить Тюнинг Stage ${car.engineTuningLevel + 1} на «$inspectName» за ${String.format("%,d", tuningCost)} $?",
                                            executeTune
                                        )
                                    } else {
                                        executeTune()
                                    }
                                },
                                fontSize = 12.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Nitro Button
                        if (!car.nitroInstalled) {
                            ApplePrimaryButton(
                                text = "Купить закись азота (5,000 $)",
                                onClick = {
                                    viewModel.installNitro(car, onSuccess = {
                                        scope.launch {
                                            selectedInspectCar = viewModel.inventoryCars.value.find { it.id == car.id }
                                        }
                                    }, onError = { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    })
                                },
                                fontSize = 12.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Plate Customization Button
                        AppleSecondaryButton(
                            text = "Гос. номера и коллекция",
                            onClick = {
                                customPlateText = car.customPlate ?: ""
                                showPlateDialogForCar = car
                            },
                            fontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Favorite / Protection Toggle Button
                        AppleSecondaryButton(
                            text = if (car.isFavorite) "★ Убрать из избранного" else "☆ В избранное (защита)",
                            onClick = {
                                viewModel.toggleCarFavorite(car) { nowFav ->
                                    selectedInspectCar = viewModel.inventoryCars.value.find { it.id == car.id }
                                        ?: car.copy(isFavorite = nowFav)
                                    Toast.makeText(
                                        context,
                                        if (nowFav) "Защита включена: нельзя продать или закинуть в казино" else "Защита снята",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            fontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (car.customPlate != null) {
                            val plateVal = viewModel.getPlateValue(car.customPlate)
                            ApplePrimaryButton(
                                text = "Продать гос. номер (${String.format("%,d", plateVal)} $)",
                                destructive = true,
                                onClick = {
                                    plateToSellForCar = car
                                    selectedInspectCar = null
                                },
                                fontSize = 12.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

    // --- Custom Plate Input Dialog ---
    if (showPlateDialogForCar != null) {
        val car = showPlateDialogForCar!!
        val availableWonPlates = viewModel.getAvailableWonPlates()

        GlassDialog(
            onDismissRequest = { showPlateDialogForCar = null },
            title = "Управление гос.номером",
            confirmButton = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    AppleSecondaryButton(
                        text = "Закрыть",
                        onClick = { showPlateDialogForCar = null },
                        modifier = Modifier.widthIn(min = 140.dp)
                    )
                }
            }
        ) {
                val plateScrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScrollEdgeFade(plateScrollState, topFade = 20.dp, bottomFade = 32.dp)
                        .verticalScroll(plateScrollState)
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // --- SECTION 1: Buy Custom Plate ---
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "✨ ЗАКАЗ ИНДИВИДУАЛЬНОГО НОМЕРА",
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Введите желаемый текст (макс 10 символов). Стоимость создания: 500,000 $.",
                            color = TextMuted,
                            fontSize = 11.sp
                        )

                        TextField(
                            value = customPlateText,
                            onValueChange = {
                                if (it.length <= 10) {
                                    customPlateText = it
                                    plateErrorText = ""
                                }
                            },
                            placeholder = { Text("Пример: В888ВВ 77") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = SteelGray,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        AnimatedVisibility(
                            visible = plateErrorText.isNotEmpty(),
                            enter = fadeIn(Motion.smoothSpec()) + expandVertically(Motion.smoothSpec()),
                            exit = fadeOut(Motion.snappySpec()) + shrinkVertically(Motion.smoothSpec())
                        ) {
                            Text(
                                text = plateErrorText,
                                color = AlertRed,
                                fontSize = 11.sp
                            )
                        }

                        Button(
                            onClick = {
                                val trimmed = customPlateText.trim()
                                if (trimmed.isBlank()) {
                                    plateErrorText = "Введите желаемый номер!"
                                    return@Button
                                }
                                pendingProfilePurchase = Triple(
                                    "Заказ индивидуального номера",
                                    "Приобрести и установить номер «${trimmed.uppercase()}» за 500,000 $?",
                                    {
                                        viewModel.buyCustomPlate(car, trimmed, onSuccess = {
                                            showPlateDialogForCar = null
                                            selectedInspectCar = null
                                        }, onError = { error ->
                                            plateErrorText = error
                                        })
                                    }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Купить номер (500K $)", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    HorizontalDivider(color = SteelGray.copy(alpha = 0.5f), thickness = 1.dp)

                    // --- SECTION 2: Won Plates ---
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "🔨 ВАШИ ВЫИГРАННЫЕ НОМЕРА С АУКЦИОНА",
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )

                        if (availableWonPlates.isEmpty()) {
                            Text(
                                text = "У вас нет свободных номеров с аукциона. Вы можете выиграть эксклюзивные номера во вкладке «Аукцион»!",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        } else {
                            availableWonPlates.forEach { plate ->
                                AppleGlassNiche(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        LicensePlateView(plate = plate)

                                        ApplePrimaryButton(
                                            text = "Надеть",
                                            onClick = {
                                                viewModel.applyPremiumPlate(car.id, plate, onSuccess = {
                                                    showPlateDialogForCar = null
                                                    selectedInspectCar = null
                                                }, onError = { err ->
                                                    plateErrorText = err
                                                })
                                            },
                                            fontSize = 11.sp,
                                            minHeight = 32.dp,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

    // --- SALE CONFIRMATION DIALOGS ---
    // 1. Car Sale Confirmation
    if (carToSell != null) {
        val car = carToSell!!
        val model = GameData.cars.find { it.key == car.carKey }
        val carName = model?.name ?: car.carKey
        var sellPrice = model?.let { (it.basePrice * 0.70).toLong() } ?: 0L
        sellPrice += (car.engineTuningLevel * 0.10 * (model?.basePrice ?: 0L)).toLong()
        if (car.nitroInstalled) sellPrice += 2000L
        if (userState.factionId == "custom_mechanics") {
            sellPrice = (sellPrice * 1.15).toLong()
        }

        GlassDialog(
            onDismissRequest = { carToSell = null },
            title = "Подтверждение продажи",
            confirmButton = {
                ApplePrimaryButton(
                    text = if (car.isFavorite) "Защищено" else "Продать",
                    destructive = !car.isFavorite,
                    enabled = !car.isFavorite,
                    onClick = {
                        viewModel.sellCar(car) { err ->
                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                        }
                        carToSell = null
                        if (!car.isFavorite) {
                            Toast.makeText(context, "Автомобиль «$carName» успешно продан!", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            dismissButton = {
                AppleSecondaryButton(
                    text = "Отмена",
                    onClick = { carToSell = null }
                )
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Вы действительно хотите продать автомобиль «$carName»?",
                    color = TextLight,
                    fontSize = 14.sp
                )
                Text(
                    text = "Сумма продажи: ${String.format("%,d", sellPrice)} $",
                    color = MoneyGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    text = "Данное действие нельзя будет отменить!",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
        }
    }

    // 2. Property Sale Confirmation (House, Yacht, Luxury)
    if (propertyToSell != null) {
        val prop = propertyToSell!!
        val sellRefund = (prop.basePrice * 0.70).toLong()

        GlassDialog(
            onDismissRequest = { propertyToSell = null },
            title = "Подтверждение продажи",
            confirmButton = {
                ApplePrimaryButton(
                    text = "Продать",
                    destructive = true,
                    onClick = {
                        val propName = prop.name
                        viewModel.sellProperty(prop) {
                            Toast.makeText(context, "«$propName» успешно продано!", Toast.LENGTH_SHORT).show()
                        }
                        propertyToSell = null
                    }
                )
            },
            dismissButton = {
                AppleSecondaryButton(
                    text = "Отмена",
                    onClick = { propertyToSell = null }
                )
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Вы действительно хотите продать «${prop.name}»?",
                    color = TextLight,
                    fontSize = 14.sp
                )
                Text(
                    text = "Вы получите: ${String.format("%,d", sellRefund)} $ (70% стоимости)",
                    color = MoneyGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }

    // 3. Business Sale Confirmation
    if (businessToSell != null) {
        val b = businessToSell!!
        val model = GameData.businesses.find { it.key == b.businessKey }
        val basePrice = model?.basePrice ?: b.purchasePrice
        val sellPrice = (basePrice * 0.70).toLong()

        GlassDialog(
            onDismissRequest = { businessToSell = null },
            title = "Подтверждение продажи",
            confirmButton = {
                ApplePrimaryButton(
                    text = "Продать",
                    destructive = true,
                    onClick = {
                        val bName = b.name
                        viewModel.sellBusiness(b) {
                            Toast.makeText(context, "Бизнес «$bName» успешно продан!", Toast.LENGTH_SHORT).show()
                        }
                        businessToSell = null
                    }
                )
            },
            dismissButton = {
                AppleSecondaryButton(
                    text = "Отмена",
                    onClick = { businessToSell = null }
                )
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Вы действительно хотите продать бизнес «${b.name}»?",
                    color = TextLight,
                    fontSize = 14.sp
                )
                Text(
                    text = "Сумма выручки: ${String.format("%,d", sellPrice)} $",
                    color = MoneyGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }

    // 4. License Plate Sale Confirmation
    if (plateToSellForCar != null) {
        val car = plateToSellForCar!!
        val plate = car.customPlate ?: ""
        val plateVal = viewModel.getPlateValue(plate)

        GlassDialog(
            onDismissRequest = { plateToSellForCar = null },
            title = "Подтверждение продажи номера",
            confirmButton = {
                ApplePrimaryButton(
                    text = "Продать",
                    destructive = true,
                    onClick = {
                        viewModel.sellPlate(car.id) { err ->
                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                        }
                        plateToSellForCar = null
                        Toast.makeText(context, "Гос.номер «$plate» продан!", Toast.LENGTH_SHORT).show()
                    }
                )
            },
            dismissButton = {
                AppleSecondaryButton(
                    text = "Отмена",
                    onClick = { plateToSellForCar = null }
                )
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Вы действительно хотите продать гос.номер «$plate»?",
                    color = TextLight,
                    fontSize = 14.sp
                )
                Text(
                    text = "Вы получите: ${String.format("%,d", plateVal)} $",
                    color = MoneyGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }

    if (showSmartphoneDialog) {
        com.example.ui.components.SmartphoneDialog(
            viewModel = viewModel,
            onDismiss = { showSmartphoneDialog = false }
        )
    }

    pendingProfilePurchase?.let { (title, desc, action) ->
        GlassDialog(
            onDismissRequest = { pendingProfilePurchase = null },
            type = GlassDialogType.CONFIRM,
            title = title,
            text = desc,
            confirmButton = {
                ApplePrimaryButton(
                    text = "Подтвердить",
                    onClick = {
                        pendingProfilePurchase = null
                        action()
                    }
                )
            },
            dismissButton = {
                AppleSecondaryButton(
                    text = "Отмена",
                    onClick = { pendingProfilePurchase = null }
                )
            }
        )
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

    inspectedFloatingBubble?.let { bubble ->
        GlassDialog(
            onDismissRequest = { inspectedFloatingBubble = null },
            type = GlassDialogType.INFO,
            title = "${bubble.icon} ${bubble.label}",
            confirmButton = {
                ApplePrimaryButton(
                    text = "Понятно",
                    onClick = { inspectedFloatingBubble = null },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(bubble.rarityColor.copy(alpha = 0.18f))
                        .border(1.dp, bubble.rarityColor.copy(alpha = 0.55f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = bubble.rarityLabel.ifBlank { if (bubble.isNft) "NFT-коллекция" else "Коллекционный лот" },
                        color = bubble.rarityColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (bubble.detailText.isNotBlank()) {
                    Text(
                        text = bubble.detailText,
                        color = TextLight,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }

    activeCustomDialog?.let { category ->
        ProfileCustomizationModalDialog(
            category = category,
            userState = userState,
            floatingItems = floatingItems,
            isSavingAvatar = isSavingAvatar,
            onPickAvatar = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onResetAvatar = {
                AvatarStorage.clearSavedAvatars(context)
                viewModel.setCustomAvatar(null)
                Toast.makeText(context, "Фото профиля удалено", Toast.LENGTH_SHORT).show()
            },
            onEquipFrame = { viewModel.equipFrame(it) },
            onEquipNickEffect = { viewModel.equipNickEffect(it) },
            onEquipBannerTheme = { viewModel.equipBannerTheme(it) },
            onEquipStatusBadge = { viewModel.equipStatusBadge(it) },
            onEquipAvatarAura = { viewModel.equipAvatarAura(it) },
            onApplyPreset = { preset ->
                if (preset == null) {
                    viewModel.applyProfileCosmeticPreset(null, null, null, null, null)
                    Toast.makeText(context, "Стиль профиля снят", Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.applyProfileCosmeticPreset(
                        frameKey = preset.frameKey,
                        nickEffectKey = preset.nickEffectKey,
                        bannerThemeKey = preset.bannerThemeKey,
                        statusBadgeKey = preset.statusBadgeKey,
                        avatarAuraKey = preset.avatarAuraKey
                    )
                    Toast.makeText(context, "Применён стиль «${preset.title}»!", Toast.LENGTH_SHORT).show()
                }
            },
            onToggleAdminBadge = { viewModel.toggleAdminBadge(it) },
            onToggleAdminBadgePosition = { viewModel.toggleAdminBadgePosition(it) },
            onInspectBubble = { inspectedFloatingBubble = it },
            onLockedAttempt = { req -> Toast.makeText(context, "Требуется: $req", Toast.LENGTH_SHORT).show() },
            onDismiss = { activeCustomDialog = null }
        )
    }
}

@Composable
fun LicenseItem(name: String, active: Boolean) {
    val circleBg by animateColorAsState(
        targetValue = if (active) AppleAccentBlue.copy(alpha = 0.20f) else White08,
        animationSpec = Motion.smoothSpec(),
        label = "license_bg_$name"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (active) 0.35f else 0f,
        animationSpec = Motion.smoothSpec(),
        label = "license_glow_$name"
    )
    val iconTint by animateColorAsState(
        targetValue = if (active) AppleAccentBlueLight else Text35,
        animationSpec = Motion.smoothSpec(),
        label = "license_tint_$name"
    )
    val textColor by animateColorAsState(
        targetValue = if (active) Text100 else Text60,
        animationSpec = Motion.smoothSpec(),
        label = "license_text_$name"
    )
    Column(
        modifier = Modifier.width(96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Замки лицензий — стеклянные круги 56 px; разблокированное состояние — голубое свечение
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(circleBg)
                .border(
                    BorderStroke(
                        1.dp,
                        if (active) AppleLiquidGlassBorder else Brush.linearGradient(listOf(White35, Color(0x1AFFFFFF)))
                    ),
                    CircleShape
                )
                .drawBehind {
                    if (glowAlpha > 0.01f) {
                        val w = this.size.width
                        val c = this.center
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    AppleAccentBlue.copy(alpha = glowAlpha),
                                    Color.Transparent
                                ),
                                center = c,
                                radius = w * 0.70f
                            )
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = active,
                transitionSpec = {
                    (fadeIn(Motion.smoothSpec()) + scaleIn(initialScale = 0.7f))
                        .togetherWith(fadeOut(Motion.snappySpec()) + scaleOut(targetScale = 0.7f))
                },
                label = "license_icon_$name"
            ) { isUnlocked ->
                Icon(
                    imageVector = if (isUnlocked) Icons.Default.CheckCircle else Icons.Default.Lock,
                    contentDescription = name,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        // Подписи не меньше 12 px, ровно две строки для одинаковой высоты
        Text(
            text = name,
            color = textColor,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            maxLines = 2,
            minLines = 2,
            textAlign = TextAlign.Center,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
fun CarInventoryItem(
    car: InventoryCar,
    model: com.example.utils.CarModel,
    epochKey: String,
    onInspectClick: () -> Unit,
    onToggleFavoriteClick: () -> Unit,
    onSellClick: () -> Unit
) {
    val (displayCarName, displayCarEmoji) = com.example.utils.EpochSkinMapper.getItemDisplay(
        epochKey = epochKey,
        baseItemKey = model.key,
        defaultName = model.name,
        defaultEmoji = model.emoji
    )

    val rarityColor = Color(android.graphics.Color.parseColor(model.rarity.colorHex))
    val estimatedValue = model.basePrice +
        (car.engineTuningLevel * 0.20 * model.basePrice).toLong() +
        (if (car.nitroInstalled) 5000L else 0L)
    val valueFontSize = if (estimatedValue >= 100_000_000L) 12.5.sp else 14.sp
    val isTuned = car.engineTuningLevel > 0
    val isMaxStage = car.engineTuningLevel >= 3
    val stageLabel = when {
        isMaxStage -> "Stage ${car.engineTuningLevel} MAX"
        else -> "Stage ${car.engineTuningLevel}/3"
    }

    AppleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        borderColor = if (car.isFavorite) GoldAccent.copy(alpha = 0.62f) else rarityColor.copy(alpha = 0.36f),
        contentPadding = PaddingValues(15.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            // 1. Header: Brand logo + name & rarity/class chips + right-aligned valuation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CarBrandLogo(carKey = model.key, modifier = Modifier.size(40.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = displayCarName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .infoHint(
                                    title = "Редкость: ${model.rarity.displayName}",
                                    category = "Автомобиль",
                                    description = carRarityExplanation(model.rarity),
                                    icon = Icons.Default.AutoAwesome,
                                    accentColor = rarityColor,
                                    metrics = listOf(
                                        InfoHintMetric("Редкость", model.rarity.displayName, rarityColor),
                                        InfoHintMetric("Оценка", "${String.format("%,d", estimatedValue)} $", MoneyGreen)
                                    ),
                                    shape = CircleShape
                                )
                                .clip(CircleShape)
                                .background(rarityColor.copy(alpha = 0.16f))
                                .border(0.8.dp, rarityColor.copy(alpha = 0.42f), CircleShape)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = model.rarity.displayName,
                                color = rarityColor,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        if (model.carClass.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .infoHint(
                                        title = "Класс авто: ${model.carClass}",
                                        category = "Категория",
                                        description = "Класс показывает тип автомобиля — от бюджетного до гиперкара. Влияет на престиж и участие в гонках.",
                                        icon = Icons.Default.DirectionsCar,
                                        accentColor = AppleAccentBlueLight,
                                        shape = CircleShape
                                    )
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = model.carClass,
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                    modifier = Modifier.infoHint(
                        title = "Оценка автомобиля",
                        category = "Стоимость",
                        description = "Текущая рыночная стоимость машины с учётом её базовой цены, установленного тюнинга двигателя (Stage) и закиси азота (Nitro).",
                        icon = Icons.Default.AttachMoney,
                        accentColor = MoneyGreen,
                        metrics = listOf(
                            InfoHintMetric("Оценка", "${String.format("%,d", estimatedValue)} $", MoneyGreen),
                            InfoHintMetric("Тюнинг", stageLabel, if (isTuned) MoneyGreen else Text85)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        enforceMinTouchTarget = false
                    )
                ) {
                    Text(
                        text = "Оценка",
                        color = Color.White.copy(alpha = 0.50f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "${String.format("%,d", estimatedValue)} $",
                        color = MoneyGreen,
                        fontSize = valueFontSize,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // 2. Balanced status strip: plate on the left, tuning & nitro state on the right
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (car.customPlate != null) {
                    LicensePlateView(plate = car.customPlate)
                } else {
                    Box(
                        modifier = Modifier
                            .infoHint(
                                title = "Государственный номер",
                                category = "Коллекция",
                                description = "На эту машину пока не установлен красивый номерной знак. Его можно выбить или купить в разделе «Тюнинг» → «Гос. номера и коллекция», чтобы повысить статус и цену авто.",
                                icon = Icons.Default.ConfirmationNumber,
                                accentColor = AppleAccentBlueLight,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Без номера",
                            color = Color.White.copy(alpha = 0.48f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                val badgesScroll = rememberScrollState()
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .horizontalScrollEdgeFade(badgesScroll, startFade = 14.dp, endFade = 14.dp)
                            .horizontalScroll(badgesScroll)
                    ) {
                        val stageTint = if (isTuned) MoneyGreen else Color.White.copy(alpha = 0.62f)
                        Box(
                            modifier = Modifier
                                .infoHint(
                                    title = "Тюнинг двигателя ($stageLabel)",
                                    category = "Мощность",
                                    description = "Уровень доработки двигателя (от Stage 0 до Stage 3). Каждый этап усиливает динамику машины в драг-рейсе и повышает её рыночную стоимость.",
                                    icon = Icons.Default.Speed,
                                    accentColor = if (isTuned) MoneyGreen else AppleAccentBlueLight,
                                    metrics = listOf(
                                        InfoHintMetric("Уровень", stageLabel, stageTint)
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isTuned) MoneyGreen.copy(alpha = 0.16f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    0.8.dp,
                                    if (isTuned) MoneyGreen.copy(alpha = 0.40f)
                                    else Color.White.copy(alpha = 0.14f),
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stageLabel,
                                color = stageTint,
                                fontSize = 10.sp,
                                fontWeight = if (isTuned) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        val nitroTint = if (car.nitroInstalled) AppleAccentBlueLight else Color.White.copy(alpha = 0.50f)
                        Box(
                            modifier = Modifier
                                .infoHint(
                                    title = if (car.nitroInstalled) "Закись азота (NITRO)" else "NITRO не установлен",
                                    category = "Ускорение",
                                    description = "Система впрыска закиси азота даёт мощное ускорение в драг-рейсе и повышает цену автомобиля при продаже. Устанавливается в меню «Тюнинг».",
                                    icon = Icons.Default.Bolt,
                                    accentColor = AppleAccentBlueLight,
                                    metrics = listOf(
                                        InfoHintMetric("Статус", if (car.nitroInstalled) "Установлен" else "Нет", nitroTint)
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (car.nitroInstalled) AppleAccentBlueLight.copy(alpha = 0.16f)
                                    else Color.White.copy(alpha = 0.05f)
                                )
                                .border(
                                    0.8.dp,
                                    if (car.nitroInstalled) AppleAccentBlueLight.copy(alpha = 0.40f)
                                    else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (car.nitroInstalled) "NITRO" else "Без Nitro",
                                color = nitroTint,
                                fontSize = 10.sp,
                                fontWeight = if (car.nitroInstalled) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.08f),
                thickness = 0.5.dp
            )

            // 3. Balanced full-width action buttons row: Favorite star toggle + Tuning + Sell/Locked
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val actionShape = RoundedCornerShape(14.dp)

                // Favorite / protection toggle (48x48dp touch target)
                val favBgTop by animateColorAsState(
                    targetValue = if (car.isFavorite) GoldAccent.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.10f),
                    animationSpec = tween(240),
                    label = "car_fav_bg_top"
                )
                val favBgBot by animateColorAsState(
                    targetValue = if (car.isFavorite) GoldAccent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f),
                    animationSpec = tween(240),
                    label = "car_fav_bg_bot"
                )
                val favBorder by animateColorAsState(
                    targetValue = if (car.isFavorite) GoldAccent.copy(alpha = 0.68f) else Color.White.copy(alpha = 0.18f),
                    animationSpec = tween(240),
                    label = "car_fav_border"
                )
                val favScale by animateFloatAsState(
                    targetValue = if (car.isFavorite) 1.06f else 1f,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
                    label = "car_fav_scale"
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .graphicsLayer {
                            scaleX = favScale
                            scaleY = favScale
                        }
                        .clip(actionShape)
                        .background(Brush.verticalGradient(listOf(favBgTop, favBgBot)))
                        .border(1.dp, favBorder, actionShape)
                        .liquidPress(onClick = onToggleFavoriteClick, shape = actionShape)
                        .testTag("car_favorite_button"),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = car.isFavorite,
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(
                                initialScale = 0.55f,
                                animationSpec = spring(dampingRatio = 0.55f, stiffness = 440f)
                            )).togetherWith(
                                fadeOut(tween(120)) + scaleOut(targetScale = 0.6f)
                            )
                        },
                        label = "car_fav_icon_anim"
                    ) { isFav ->
                        Icon(
                            imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = if (isFav) "Убрать из избранного" else "Добавить в избранное",
                            tint = if (isFav) GoldAccent else Color.White.copy(alpha = 0.68f),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(actionShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x382F95FF),
                                    Color(0x200A6FE8)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.34f),
                                    AppleAccentBlueLight.copy(alpha = 0.35f)
                                )
                            ),
                            actionShape
                        )
                        .liquidPress(onClick = onInspectClick, shape = actionShape)
                        .testTag("car_tune_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = "Тюнинг",
                            tint = Color(0xFFB5DAFF),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Тюнинг",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(actionShape)
                        .background(
                            if (car.isFavorite) {
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.08f),
                                        Color.White.copy(alpha = 0.03f)
                                    )
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x36FF453A),
                                        Color(0x1FD9382E)
                                    )
                                )
                            }
                        )
                        .border(
                            1.dp,
                            if (car.isFavorite) {
                                Brush.verticalGradient(
                                    listOf(
                                        GoldAccent.copy(alpha = 0.38f),
                                        Color.White.copy(alpha = 0.14f)
                                    )
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x70FF857D),
                                        Color(0x45FF453A)
                                    )
                                )
                            },
                            actionShape
                        )
                        .liquidPress(onClick = onSellClick, shape = actionShape)
                        .testTag("car_sell_button"),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = car.isFavorite,
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(
                                initialScale = 0.85f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 400f)
                            )).togetherWith(
                                fadeOut(tween(120)) + scaleOut(targetScale = 0.88f)
                            )
                        },
                        label = "car_sell_lock_anim"
                    ) { isFav ->
                        if (isFav) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Машина защищена",
                                    tint = GoldAccent.copy(alpha = 0.90f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Защищено",
                                    color = GoldAccent.copy(alpha = 0.92f),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        } else {
                            Text(
                                text = "Продать",
                                color = Color(0xFFFF857D),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LicensePlateView(plate: String, modifier: Modifier = Modifier) {
    val cleanPlate = plate.uppercase().trim()
    val parts = cleanPlate.split(" ")
    val mainText = parts.firstOrNull() ?: ""
    val regionText = if (parts.size > 1) parts[1] else "77"

    Row(
        modifier = modifier
            .background(Color(0xFF1E1E1E), RoundedCornerShape(4.dp))
            .border(BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(Color(0xFFDCDCDC), Color(0xFF7F7F7F), Color(0xFFDCDCDC)))), RoundedCornerShape(4.dp))
            .padding(1.5.dp) // plastic outer frame
            .background(Color.White, RoundedCornerShape(2.5.dp))
            .border(0.8.dp, Color.Black.copy(alpha = 0.8f), RoundedCornerShape(2.5.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Left bolt/rivet
        Box(
            modifier = Modifier
                .size(3.5.dp)
                .background(Color.LightGray, CircleShape)
                .border(0.3.dp, Color.DarkGray, CircleShape)
        )

        Text(
            text = mainText,
            color = Color.Black,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp
        )

        // Vertical split line
        Box(
            modifier = Modifier
                .width(0.8.dp)
                .height(13.dp)
                .background(Color.Black.copy(alpha = 0.5f))
        )

        // Region & Flag Code Column
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = regionText,
                color = Color.Black,
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 8.sp
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.5.dp)
            ) {
                // Russian flag vector
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height(4.dp)
                        .border(0.2.dp, Color.LightGray)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.White))
                        Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFF0039A6)))
                        Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFFD52B1E)))
                    }
                }
                Text(
                    text = "RUS",
                    color = Color.Black,
                    fontSize = 5.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 5.5.sp
                )
            }
        }

        // Right bolt/rivet
        Box(
            modifier = Modifier
                .size(3.5.dp)
                .background(Color.LightGray, CircleShape)
                .border(0.3.dp, Color.DarkGray, CircleShape)
        )
    }
}

fun getPlayerTitle(level: Int): String {
    return when {
        level <= 2 -> "Новичок"
        level <= 5 -> "Начинающий предприниматель"
        level <= 9 -> "Уличный гонщик"
        level <= 14 -> "Перспективный"
        level <= 19 -> "Мелкий бизнесмен"
        level <= 29 -> "Крупный делец"
        level <= 39 -> "Миллионер"
        level <= 49 -> "Мультимиллионер"
        level <= 79 -> "Олигарх"
        level <= 99 -> "Властелин бизнеса"
        else -> "Теневой магнат"
    }
}

// ================== DAILY REWARDS & QUESTS & ACHIEVEMENTS PANEL ==================
@Composable
fun DailyRewardsAndQuestsPanel(
    viewModel: GameViewModel,
    userState: com.example.data.UserState,
    ownedCars: List<InventoryCar>,
    ownedBusinesses: List<OwnedBusiness>,
    ownedNfts: List<com.example.data.OwnedNft>,
    ownedPhoneNumbers: List<com.example.data.OwnedPhoneNumber>,
    context: Context
) {
    val dailyRewards = listOf(
        "День 1" to "500 $ + 5 ⚡",
        "День 2" to "1,200 $ + 10 ⚡",
        "День 3" to "100 RPC + 15 ⚡",
        "День 4" to "2,500 $ + 20 ⚡",
        "День 5" to "350 RPC + 25 ⚡",
        "День 6" to "6k $ + 500 RPC",
        "День 7" to "12k $ + 1k RPC + 50 ⚡"
    )

    val todayKey = remember(userState.lastQuestDateKey) { DailyQuestEngine.currentDateKey() }
    val questsWithProgress = remember(
        userState.dailyEarnedCash,
        userState.dailyUpgraderStreak,
        userState.dragRaceWins,
        userState.dailyCasesOpened,
        userState.totalUpgradesDone,
        userState.cryptoMiningPower,
        userState.bankDeposit,
        userState.seasonPassXp,
        userState.highestWin,
        ownedCars.size,
        ownedBusinesses.size,
        ownedNfts.size,
        ownedPhoneNumbers.size,
        todayKey
    ) {
        DailyQuestEngine.buildActiveStatuses(
            userState = userState,
            cars = ownedCars,
            businesses = ownedBusinesses,
            nfts = ownedNfts,
            phoneNumbers = ownedPhoneNumbers,
            dateKey = todayKey
        )
    }

    val completedQuests = userState.completedDailyQuests.split(",").filter { it.isNotEmpty() }.toSet()
    val claimedAch = userState.claimedAchievements.split(",").filter { it.isNotEmpty() }.toSet()

    // Achievements list
    val achievements = listOf(
        AchItem("ach_millionaire", "💰 Первый Миллионер", "Накопи $1,000,000 на личном балансе", userState.balance, 1000000L, 35000L, "💰 Миллионер"),
        AchItem("ach_upgrader_master", "⚡ Повелитель Апгрейдера", "Выполни 10 успешных апгрейдов авто", userState.totalUpgradesDone.toLong(), 10L, 25000L, "⚡ Мастер Апгрейда"),
        AchItem("ach_cases_hunter", "🧰 Мастер Кейсов", "Открой 10 контейнеров/кейсов", userState.casesOpenedCount.toLong(), 10L, 20000L, "🧰 Властелин Кейсов"),
        AchItem("ach_streak_legend", "🔥 Невероятный Стрик", "Достигни 7 побед подряд в Upgrader", userState.highestUpgraderStreak.toLong(), 7L, 50000L, "🔥 Несокрушимый")
    )

    val themeAccent = LocalThemeAccentColor.current

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Daily Calendar Card
        var calendarNowMs by remember { mutableStateOf(System.currentTimeMillis()) }
        LaunchedEffect(userState.lastDailyRewardTimestamp) {
            calendarNowMs = System.currentTimeMillis()
            while (true) {
                delay(60_000L)
                calendarNowMs = System.currentTimeMillis()
            }
        }
        val cooldownMs = 20L * 3_600_000L
        val resetMs = 48L * 3_600_000L
        val lastRewardTs = userState.lastDailyRewardTimestamp
        val elapsedMs = if (lastRewardTs > 0L) (calendarNowMs - lastRewardTs).coerceAtLeast(0L) else Long.MAX_VALUE
        val isCooldownActive = lastRewardTs > 0L && elapsedMs < cooldownMs
        val remainingMs = if (isCooldownActive) (cooldownMs - elapsedMs).coerceAtLeast(0L) else 0L
        val remHours = remainingMs / 3_600_000L
        val remMins = (remainingMs % 3_600_000L) / 60_000L
        val isStreakBroken = lastRewardTs > 0L && elapsedMs > resetMs
        val effectiveStreak = if (isStreakBroken) 0 else userState.dailyRewardStreak
        val displayStreak = if (effectiveStreak >= 7 && !isCooldownActive) 0 else effectiveStreak

        AppleGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "📅 КАЛЕНДАРЬ НАГРАД (СЕРИЯ $effectiveStreak/7)",
                    color = themeAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                val calendarScroll = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScrollEdgeFade(calendarScroll, startFade = 18.dp, endFade = 18.dp)
                        .horizontalScroll(calendarScroll),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isTabActive = LocalIsTabActive.current
                    val fxTier = LocalFxTier.current
                    dailyRewards.forEachIndexed { idx, (dayName, rewardText) ->
                        val dayNum = idx + 1
                        val isPassed = displayStreak >= dayNum
                        val isNextTarget = !isPassed && dayNum == ((displayStreak % 7) + 1)
                        val isReadyNow = isNextTarget && !isCooldownActive
                        val statusText = when {
                            isPassed -> "✓ Взято"
                            isNextTarget && isCooldownActive -> "Через ${remHours}ч ${remMins}м"
                            isNextTarget -> "Доступно"
                            else -> "Заперто"
                        }
                        val dayBg by animateColorAsState(
                            targetValue = when {
                                isPassed -> Color(0xFF30D158).copy(alpha = 0.16f)
                                isReadyNow -> themeAccent.copy(alpha = 0.22f)
                                isNextTarget -> AttentionOrange.copy(alpha = 0.14f)
                                else -> Color(0x1A141A2E)
                            },
                            animationSpec = Motion.smoothSpec(),
                            label = "daily_day_bg_$dayNum"
                        )
                        val readyPulse = if (isReadyNow && isTabActive && fxTier != FxTier.LITE) {
                            val inf = rememberInfiniteTransition(label = "daily_ready_$dayNum")
                            val s by inf.animateFloat(
                                initialValue = 1f,
                                targetValue = 1.035f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1100, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "daily_ready_scale_$dayNum"
                            )
                            s
                        } else 1f

                        Box(
                            modifier = Modifier
                                .width(108.dp)
                                .graphicsLayer {
                                    scaleX = readyPulse
                                    scaleY = readyPulse
                                }
                                .clip(RoundedCornerShape(16.dp))
                                .background(dayBg)
                                .border(
                                    1.dp,
                                    when {
                                        isPassed -> SolidColor(Color(0xFF30D158).copy(alpha = 0.45f))
                                        isReadyNow -> SolidColor(themeAccent.lighten(0.3f).copy(alpha = 0.65f))
                                        isNextTarget -> SolidColor(AttentionOrange.copy(alpha = 0.45f))
                                        else -> AppleLiquidGlassBorder
                                    },
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(dayName, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    rewardText,
                                    color = if (isPassed) Color(0xFF30D158) else themeAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = statusText,
                                    color = when {
                                        isPassed -> Color(0xFF30D158)
                                        isReadyNow -> Color.White.copy(alpha = 0.90f)
                                        isNextTarget -> AttentionOrange
                                        else -> TextMuted
                                    },
                                    fontSize = 9.sp,
                                    fontWeight = if (isNextTarget || isPassed) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                ApplePrimaryButton(
                    text = if (isCooldownActive) {
                        "СЛЕДУЮЩАЯ ЧЕРЕЗ ${remHours}ч ${remMins}м"
                    } else {
                        "ЗАБРАТЬ ЕЖЕДНЕВНЫЙ БОНУС 🎁"
                    },
                    enabled = !isCooldownActive,
                    onClick = {
                        viewModel.claimDailyLoginBonus(
                            onSuccess = { streak, cash, crypto ->
                                calendarNowMs = System.currentTimeMillis()
                                val cryptoStr = if (crypto > 0) " + ${crypto / 1_000_000L} RPC" else ""
                                Toast.makeText(context, "Награда за $streak день забрана: +$cash $$cryptoStr!", Toast.LENGTH_LONG).show()
                            },
                            onError = { err ->
                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Daily Quests Card with Progress Bars (Daily 5/18 deterministic rotation)
        AppleGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🎯 КВЕСТЫ ДНЯ (${questsWithProgress.size})",
                        color = themeAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Обновление 00:00",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }

                questsWithProgress.forEach { status ->
                    val q = status.def
                    val isDone = completedQuests.contains(q.id)
                    val progressFraction = (status.current.toFloat() / q.target.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                    val isReadyToClaim = status.isReadyToClaim && !isDone

                    AppleGlassNiche(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(q.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(q.desc, color = TextMuted, fontSize = 11.sp)
                                    val rewardLabel = buildString {
                                        append("Награда: +${String.format("%,d", q.rewardCash)} $")
                                        if (q.rewardCryptoMicro > 0L) {
                                            append(" + ${q.rewardCryptoMicro / 1_000_000L} RPC")
                                        }
                                        if (q.rewardXp > 0) {
                                            append(" + ${q.rewardXp} XP")
                                        }
                                    }
                                    Text(rewardLabel, color = themeAccent, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                }
                                val questStatus = when {
                                    isDone -> "DONE"
                                    isReadyToClaim -> "CLAIM"
                                    else -> "PROGRESS"
                                }
                                AnimatedContent(
                                    targetState = questStatus,
                                    transitionSpec = {
                                        (fadeIn(Motion.smoothSpec()) + scaleIn(initialScale = 0.88f))
                                            .togetherWith(fadeOut(Motion.snappySpec()) + scaleOut(targetScale = 0.88f))
                                    },
                                    label = "quest_status_${q.id}"
                                ) { st ->
                                    when (st) {
                                        "DONE" -> Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0xFF30D158).copy(alpha = 0.15f))
                                                .border(1.dp, Color(0xFF30D158).copy(alpha = 0.35f), CircleShape)
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text("✓ Выполнено", color = Color(0xFF30D158), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                                        }
                                        "CLAIM" -> Box(
                                            modifier = Modifier
                                                .height(34.dp)
                                                .clip(CircleShape)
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
                                                    CircleShape
                                                )
                                                .liquidPress(
                                                    onClick = {
                                                        viewModel.claimDailyQuest(
                                                            questId = q.id,
                                                            onSuccess = { cash, crypto, _ ->
                                                                val cryptoNote = if (crypto > 0L) " + ${crypto / 1_000_000L} RPC" else ""
                                                                Toast.makeText(context, "Квест выполнен! +${String.format("%,d", cash)} $$cryptoNote", Toast.LENGTH_SHORT).show()
                                                            },
                                                            onError = { err ->
                                                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                            }
                                                        )
                                                    },
                                                    shape = CircleShape
                                                )
                                                .padding(horizontal = 14.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Забрать",
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        else -> Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0x1F22283C))
                                                .border(1.dp, AppleLiquidGlassBorder, CircleShape)
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text("В процессе", color = Text60, fontSize = 11.sp, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }

                            // Clean Progress Bar
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Прогресс: ${String.format("%,d", status.current)} / ${String.format("%,d", q.target)}",
                                        color = if (isDone) Color(0xFF30D158) else themeAccent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${(progressFraction * 100).toInt()}%",
                                        color = TextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                AppleGlassProgressTrack(
                                    fraction = progressFraction,
                                    fillColor = if (isDone) Color(0xFF30D158) else themeAccent
                                )
                            }
                        }
                    }
                }
            }
        }

        // Achievements Card
        AppleGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "🏆 ДОСТИЖЕНИЯ И ЭКСКЛЮЗИВНЫЕ РАМКИ",
                    color = themeAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                achievements.forEach { ach ->
                    val isDone = claimedAch.contains(ach.id)
                    val progressFraction = (ach.current.toFloat() / ach.target.toFloat()).coerceIn(0f, 1f)
                    val isReadyToClaim = ach.current >= ach.target && !isDone

                    AppleGlassNiche(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ach.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(ach.desc, color = TextMuted, fontSize = 11.sp)
                                    Text("Награда: +${ach.rewardCash} $ | Рамка: '${ach.rewardFrame}'", color = themeAccent, fontSize = 10.sp)
                                }
                                val achStatus = when {
                                    isDone -> "DONE"
                                    isReadyToClaim -> "CLAIM"
                                    else -> "LOCKED"
                                }
                                AnimatedContent(
                                    targetState = achStatus,
                                    transitionSpec = {
                                        (fadeIn(Motion.smoothSpec()) + scaleIn(initialScale = 0.88f))
                                            .togetherWith(fadeOut(Motion.snappySpec()) + scaleOut(targetScale = 0.88f))
                                    },
                                    label = "ach_status_${ach.id}"
                                ) { st ->
                                    when (st) {
                                        "DONE" -> Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0xFF30D158).copy(alpha = 0.15f))
                                                .border(1.dp, Color(0xFF30D158).copy(alpha = 0.35f), CircleShape)
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text("✓ Получено", color = Color(0xFF30D158), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        "CLAIM" -> Box(
                                            modifier = Modifier
                                                .height(34.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color(0xFF34C759), Color(0xFF248A3D))
                                                    )
                                                )
                                                .border(
                                                    1.dp,
                                                    Brush.verticalGradient(
                                                        listOf(Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0.2f))
                                                    ),
                                                    CircleShape
                                                )
                                                .liquidPress(
                                                    onClick = {
                                                        viewModel.claimAchievement(
                                                            achId = ach.id,
                                                            rewardCash = ach.rewardCash,
                                                            rewardFrame = ach.rewardFrame,
                                                            onSuccess = { cash, frame ->
                                                                Toast.makeText(context, "Достижение получено! +$cash $ и Рамка '${frame}'!", Toast.LENGTH_LONG).show()
                                                            },
                                                            onError = { err ->
                                                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                            }
                                                        )
                                                    },
                                                    shape = CircleShape
                                                )
                                                .padding(horizontal = 16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Забрать",
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp
                                            )
                                        }
                                        else -> Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0x1F22283C))
                                                .border(1.dp, AppleLiquidGlassBorder, CircleShape)
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text("Заперто", color = Text60, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }

                            AppleGlassProgressTrack(
                                fraction = progressFraction,
                                fillColor = if (isDone) Color(0xFF30D158) else themeAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

data class QuestsItem(
    val id: String,
    val title: String,
    val desc: String,
    val current: Long,
    val target: Long,
    val rewardCash: Long,
    val rewardCrypto: Long,
    val rewardFrame: String?
)

data class AchItem(
    val id: String,
    val title: String,
    val desc: String,
    val current: Long,
    val target: Long,
    val rewardCash: Long,
    val rewardFrame: String
)

// ================== SEASONAL EVENT CALENDAR PANEL ==================
@Composable
fun SeasonalEventCalendarPanel(
    viewModel: GameViewModel,
    userState: com.example.data.UserState,
    context: Context
) {
    val claimedEvents = userState.claimedEventRewards.split(",").filter { it.isNotEmpty() }.toSet()
    val season = remember { SeasonEngine.getCurrentSeason() }

    AppleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        borderBrush = Brush.horizontalGradient(listOf(season.primaryColor.copy(alpha = 0.65f), season.secondaryColor.copy(alpha = 0.65f)))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = season.eventTitle,
                    color = season.primaryColor,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
                Text(
                    text = "⏳ До смены сезона: ${season.daysRemaining} дн. ${season.hoursRemaining} ч.",
                    color = MoneyGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            Text(
                text = season.subtitle,
                color = TextMuted,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            // Seasonal Showcase Cars
            AppleGlassNiche(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                borderColor = season.primaryColor.copy(alpha = 0.40f)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("🏎️ Эксклюзивные автомобили сезона:", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    season.showcaseCars.forEach { car ->
                        Text("• ${car.icon} ${car.title}", color = car.color, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            Text(
                text = "🎁 ТРЕК СЕЗОННЫХ НАГРАД (Ваш XP: ${userState.seasonPassXp}):",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )

            season.milestones.forEach { m ->
                val isDone = claimedEvents.contains(m.id)
                val isReady = userState.seasonPassXp >= m.reqXp && !isDone

                val milestoneBorder by animateColorAsState(
                    targetValue = when {
                        isDone -> MoneyGreen.copy(alpha = 0.42f)
                        isReady -> season.primaryColor.copy(alpha = 0.55f)
                        else -> GlassNicheBorder
                    },
                    animationSpec = Motion.smoothSpec(),
                    label = "season_milestone_border_${m.id}"
                )

                AppleGlassNiche(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    borderColor = milestoneBorder
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(m.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(m.desc, color = TextMuted, fontSize = 11.sp)
                            val carName = m.carKey?.let { k -> GameData.cars.find { it.key == k }?.name ?: k }
                            val carText = if (carName != null) " + $carName" else ""
                            Text(
                                text = "Награда: +${String.format("%,d", m.cashReward)} $$carText • ${m.titleReward}",
                                color = season.primaryColor,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp
                            )
                        }

                        ApplePrimaryButton(
                            text = if (isDone) "✓ Получено" else if (isReady) "Забрать" else "${userState.seasonPassXp}/${m.reqXp}",
                            enabled = isReady,
                            onClick = {
                                viewModel.claimEventReward(
                                    eventId = m.id,
                                    rewardCash = m.cashReward,
                                    rewardCarKey = m.carKey,
                                    onSuccess = { cash, car ->
                                        val cMsg = if (car != null) " и сезонный автомобиль!" else ""
                                        Toast.makeText(context, "Награда получена: +${String.format("%,d", cash)} $$cMsg", Toast.LENGTH_LONG).show()
                                    },
                                    onError = { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    }
                                )
                            },
                            fontSize = 11.sp,
                            minHeight = 36.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

data class EventMilestone(
    val id: String,
    val title: String,
    val desc: String,
    val reqXp: Int,
    val cashReward: Long,
    val carKey: String?,
    val titleReward: String
)

// ================== HALL OF FAME PANEL ==================
@Composable
fun HallOfFamePanel(
    viewModel: GameViewModel,
    userState: com.example.data.UserState,
    ownedCars: List<com.example.data.InventoryCar>,
    ownedBusinesses: List<com.example.data.OwnedBusiness>
) {
    // Calculate player total net worth
    val carsWorth = ownedCars.sumOf { car ->
        val model = GameData.cars.find { it.key == car.carKey }
        model?.basePrice ?: 0L
    }
    val businessWorth = ownedBusinesses.sumOf { biz ->
        val model = GameData.businesses.find { it.key == biz.businessKey }
        model?.basePrice ?: 0L
    }
    val netWorth = userState.balance + carsWorth + businessWorth

    val leagueTier = when {
        netWorth < 100000L -> "🥉 Бронзовая Лига"
        netWorth < 500000L -> "🥈 Серебряная Лига"
        netWorth < 2000000L -> "🥇 Золотая Лига (+5% Доход)"
        netWorth < 10000000L -> "💎 Платиновая Лига (+10% Доход)"
        netWorth < 50000000L -> "👑 Алмазная Лига (+15% Доход)"
        else -> "👑 ФИНАНСОВЫЙ ТИТАН (+25% Доход)"
    }

    val mostExpensiveCar = ownedCars.maxOfOrNull { car ->
        val model = GameData.cars.find { it.key == car.carKey }
        model?.basePrice ?: 0L
    } ?: 0L

    val mostExpensiveCarName = ownedCars.mapNotNull { car ->
        GameData.cars.find { it.key == car.carKey }
    }.maxByOrNull { it.basePrice }?.name ?: "Отсутствует"

    AppleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        borderColor = GoldAccent.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AppleGlassNiche(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                borderColor = GoldAccent.copy(alpha = 0.65f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "🏆 ИГРОВОЙ РАНГ И ЛИГА",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = leagueTier,
                        color = GoldAccent,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Общее состояние аккаунта: ${String.format("%,d", netWorth)} $",
                        color = Color.White,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Text(
                text = "📊 ИСТОРИЧЕСКИЕ РЕКОРДЫ АККАУНТА",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            val records = listOf(
                Triple("💎 Самый крупный выигрыш:", "${String.format("%,d", userState.highestWin)} $", "Казино & Инвест-режимы"),
                Triple("🏎️ Самая дорогая машина:", mostExpensiveCarName, "Стоимость: ${String.format("%,d", mostExpensiveCar)} $"),
                Triple("🔥 Стрик побед в Upgrader:", "${userState.highestUpgraderStreak} подряд", "Максимальный личный рекорд"),
                Triple("💰 Всего заработано за историю:", "${String.format("%,d", userState.totalEarnedCash)} $", "Все источники доходов"),
                Triple("⚡ Успешных апгрейдов авто:", "${userState.totalUpgradesDone}", "В Кастом Мастерской"),
                Triple("🧰 Всего открыто кейсов:", "${userState.casesOpenedCount}", "Контейнеры & Сезоны"),
                Triple("🏁 Побед в Драг-Рейсинге:", "${userState.dragRaceWins} W / ${userState.dragRaceLosses} L", "Процент побед: ${if (userState.dragRaceWins + userState.dragRaceLosses > 0) (userState.dragRaceWins * 100 / (userState.dragRaceWins + userState.dragRaceLosses)) else 0}%")
            )

            records.forEach { (label, value, sub) ->
                AppleGlassNiche(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, color = TextMuted, fontSize = 11.sp)
                            Text(value, color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(sub, color = TextMuted.copy(alpha = 0.7f), fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

// ================== STREET SYNDICATE PANEL ==================
@Composable
fun SyndicatePanel(
    viewModel: GameViewModel,
    userState: com.example.data.UserState,
    context: Context,
    onRequestConfirm: (title: String, desc: String, onConfirm: () -> Unit) -> Unit = { _, _, a -> a() }
) {
    var syndicateNameInput by remember { mutableStateOf("") }
    val themeAccent = LocalThemeAccentColor.current
    val maxLevel = GameViewModel.MAX_SYNDICATE_LEVEL
    val maxBonusPct = maxLevel * GameViewModel.SYNDICATE_BONUS_PERCENT_PER_LEVEL
    val createCost = GameViewModel.SYNDICATE_CREATE_COST

    AppleGlassCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(themeAccent.copy(alpha = 0.16f))
                        .border(1.dp, themeAccent.copy(alpha = 0.40f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = "Деловой альянс",
                        tint = themeAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "Деловой альянс и штаб",
                    color = Text100,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            }

            AnimatedContent(
                targetState = userState.syndicateName == null,
                transitionSpec = {
                    (fadeIn(Motion.smoothSpec()) + expandVertically(Motion.smoothSpec()))
                        .togetherWith(fadeOut(Motion.snappySpec()) + shrinkVertically(Motion.smoothSpec()))
                },
                label = "syndicate_state"
            ) { hasNoSyndicate ->
                if (hasNoSyndicate) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Создайте личный альянс и развивайте штаб (до $maxLevel уровня), чтобы получать пассивный бонус к прибыли всех бизнесов: +${GameViewModel.SYNDICATE_BONUS_PERCENT_PER_LEVEL}% за уровень (макс. +$maxBonusPct%).",
                            color = TextMuted,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        )

                        OutlinedTextField(
                            value = syndicateNameInput,
                            onValueChange = { syndicateNameInput = it },
                            label = { Text("Название альянса") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = themeAccent,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                            )
                        )

                        ApplePrimaryButton(
                            text = "Создать альянс (${String.format("%,d", createCost)} $)",
                            onClick = {
                                if (syndicateNameInput.isBlank()) {
                                    Toast.makeText(context, "Введите название альянса!", Toast.LENGTH_SHORT).show()
                                    return@ApplePrimaryButton
                                }
                                onRequestConfirm(
                                    "Создание альянса",
                                    "Создать альянс «${syndicateNameInput.trim()}» за ${String.format("%,d", createCost)} $?"
                                ) {
                                    viewModel.createOrUpgradeSyndicate(
                                        nameInput = syndicateNameInput,
                                        onSuccess = { msg ->
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        },
                                        onError = { err ->
                                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    val effectiveLevel = GameViewModel.getEffectiveSyndicateLevel(userState.syndicateLevel)
                    val bonusPct = GameViewModel.getSyndicateBonusPercent(userState.syndicateLevel)
                    val nextUpgradeCost = GameViewModel.getSyndicateUpgradeCost(effectiveLevel)
                    val isMaxLevel = effectiveLevel >= maxLevel || nextUpgradeCost == null
                    val badgeBg by animateColorAsState(
                        targetValue = if (isMaxLevel) MoneyGreen.copy(alpha = 0.20f) else themeAccent.copy(alpha = 0.20f),
                        animationSpec = Motion.smoothSpec(),
                        label = "syndicate_badge_bg"
                    )
                    val badgeBorder by animateColorAsState(
                        targetValue = if (isMaxLevel) MoneyGreen.copy(alpha = 0.50f) else themeAccent.copy(alpha = 0.45f),
                        animationSpec = Motion.smoothSpec(),
                        label = "syndicate_badge_border"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        AppleGlassNiche(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = userState.syndicateName ?: "",
                                        color = GoldAccent,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 17.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(badgeBg)
                                            .border(1.dp, badgeBorder, CircleShape)
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (isMaxLevel) "LVL $effectiveLevel/$maxLevel MAX" else "LVL $effectiveLevel/$maxLevel",
                                            color = if (isMaxLevel) MoneyGreen else Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                AppleGlassProgressTrack(
                                    fraction = (effectiveLevel.toFloat() / maxLevel.toFloat()).coerceIn(0f, 1f),
                                    fillColor = if (isMaxLevel) MoneyGreen else themeAccent
                                )

                                Text(
                                    text = "Бонус к доходу бизнесов: +$bonusPct% (макс. +$maxBonusPct%)",
                                    color = MoneyGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        if (nextUpgradeCost != null && effectiveLevel < maxLevel) {
                            ApplePrimaryButton(
                                text = "Улучшить штаб до Lvl ${effectiveLevel + 1} (${String.format("%,d", nextUpgradeCost)} $)",
                                onClick = {
                                    onRequestConfirm(
                                        "Улучшение штаба",
                                        "Улучшить штаб альянса до уровня ${effectiveLevel + 1}/$maxLevel за ${String.format("%,d", nextUpgradeCost)} $?"
                                    ) {
                                        viewModel.createOrUpgradeSyndicate(
                                            nameInput = null,
                                            onSuccess = { msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            },
                                            onError = { err ->
                                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MoneyGreen.copy(alpha = 0.12f))
                                    .border(1.dp, MoneyGreen.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Штаб альянса улучшен до максимума ($maxLevel/$maxLevel)",
                                    color = MoneyGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "FortuneTycoon v2.2",
                                color = GoldAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Экономический симулятор • Версия 2.2",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupSummaryCard(summary: com.example.utils.BackupSummary) {
    AppleGlassNiche(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = summary.nickname,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Text(
                    text = "Ур. ${summary.level} • v${summary.version}",
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp
                )
            }
            HorizontalDivider(color = White08, thickness = 0.5.dp)
            BackupStatRow("Баланс", "${String.format("%,d", summary.balance)} $")
            BackupStatRow("В банке", "${String.format("%,d", summary.bankDeposit)} $")
            BackupStatRow("RPCoin", "${String.format("%.2f", summary.cryptoBalance / 1_000_000.0)} RPC")
            BackupStatRow("Автомобили", "${summary.carsCount}")
            BackupStatRow("Бизнесы", "${summary.businessesCount}")
            BackupStatRow("Недвижимость", "${summary.propertiesCount}")
            BackupStatRow("Телефоны / SIM", "${summary.phonesCount} / ${summary.phoneNumbersCount}")
            BackupStatRow("Часы / NFT", "${summary.watchesCount} / ${summary.nftsCount}")
        }
    }
}

@Composable
private fun BackupStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = TextMuted, fontSize = 11.5.sp)
        Text(text = value, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    }
}

@Composable
private fun AppleGlassProgressTrack(
    fraction: Float,
    fillColor: Color,
    modifier: Modifier = Modifier
) {
    val clamped = fraction.coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 260f),
        label = "glass_progress_fraction"
    )
    val animatedFillColor by animateColorAsState(
        targetValue = fillColor,
        animationSpec = Motion.smoothSpec(),
        label = "glass_progress_color"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
    ) {
        if (animatedFraction > 0.002f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = animatedFraction
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(animatedFillColor.lighten(0.18f), animatedFillColor)
                        )
                    )
            )
        }
    }
}

@Composable
private fun ProfileCustomCategoryTile(
    emoji: String,
    title: String,
    subtitle: String,
    badge: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    AppleGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        shape = RoundedCornerShape(20.dp),
        borderColor = accent.copy(alpha = 0.30f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 20.sp)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = TextMuted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(0.8.dp, accent.copy(alpha = 0.40f), CircleShape)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badge,
                    color = accent.lighten(0.25f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = title,
                tint = Text60,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun ProfileCustomizationModalDialog(
    category: String,
    userState: com.example.data.UserState,
    floatingItems: List<FloatingCollectibleItem>,
    isSavingAvatar: Boolean,
    onPickAvatar: () -> Unit,
    onResetAvatar: () -> Unit,
    onEquipFrame: (String?) -> Unit,
    onEquipNickEffect: (String?) -> Unit,
    onEquipBannerTheme: (String?) -> Unit,
    onEquipStatusBadge: (String?) -> Unit,
    onEquipAvatarAura: (String?) -> Unit,
    onApplyPreset: (ProfileStylePreset?) -> Unit,
    onToggleAdminBadge: (Boolean) -> Unit,
    onToggleAdminBadgePosition: (Boolean) -> Unit,
    onInspectBubble: (FloatingCollectibleItem) -> Unit,
    onLockedAttempt: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val title = when (category) {
        "AVATAR" -> "🖼️ Фото профиля"
        "PRESETS" -> "🎨 Готовые образы"
        "AURA" -> "🫧 Пузырьки и Аура"
        "STATUS" -> "🏷️ Статус-бейдж"
        "FRAME" -> "💫 Рамки аватара"
        "NICK" -> "✨ Стиль никнейма"
        "BANNER" -> "🌌 Фон профиля"
        "ADMIN" -> "🛡️ Админ-панель стиля"
        else -> "Персонализация"
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        type = GlassDialogType.NEUTRAL,
        title = title,
        confirmButton = {
            ApplePrimaryButton(
                text = "Готово",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        val cosmeticsScroll = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScrollEdgeFade(cosmeticsScroll, topFade = 20.dp, bottomFade = 32.dp)
                .verticalScroll(cosmeticsScroll)
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (category) {
                "AVATAR" -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProfileStageAvatar(
                            avatarPath = userState.avatarUri,
                            frameKey = userState.activeFrame,
                            auraKey = userState.activeAvatarAura,
                            size = 86.dp
                        )
                        Text(
                            text = if (!userState.avatarUri.isNullOrBlank()) {
                                "Установлено собственное фото из галереи."
                            } else {
                                "Выберите любое изображение из галереи без дополнительных разрешений."
                            },
                            color = TextMuted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        ApplePrimaryButton(
                            text = if (isSavingAvatar) "Сохранение..." else "Выбрать фото",
                            enabled = !isSavingAvatar,
                            onClick = onPickAvatar,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_gallery_avatar_btn")
                        )
                        if (!userState.avatarUri.isNullOrBlank()) {
                            AppleSecondaryButton(
                                text = "Сбросить фото",
                                enabled = !isSavingAvatar,
                                onClick = onResetAvatar,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reset_gallery_avatar_btn")
                            )
                        }
                    }
                }

                "PRESETS" -> {
                    ProfileCosmeticsCatalog.visiblePresets(userState).forEach { preset ->
                        val unlocked = ProfileCosmeticsCatalog.isUnlocked(preset.minLevel, preset.minPrestige, userState, preset.adminOnly)
                        val isEquipped = userState.activeFrame == preset.frameKey &&
                            userState.activeNickEffect == preset.nickEffectKey &&
                            userState.activeBannerTheme == preset.bannerThemeKey &&
                            userState.activeStatusBadge == preset.statusBadgeKey &&
                            userState.activeAvatarAura == preset.avatarAuraKey
                        val reqText = buildCosmeticReqText(preset.minLevel, preset.minPrestige, preset.adminOnly)
                        CosmeticOptionRow(
                            title = "${preset.emoji} ${preset.title}",
                            description = preset.subtitle,
                            reqText = reqText,
                            unlocked = unlocked,
                            isEquipped = isEquipped,
                            buttonTag = "preset_modal_btn_${preset.key}",
                            leading = {
                                Box(
                                    modifier = Modifier
                                        .size(width = 50.dp, height = 46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ObsidianCard)
                                        .border(1.dp, preset.accentColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ProfileBannerBackground(bannerKey = preset.bannerThemeKey, modifier = Modifier.fillMaxSize())
                                    ProfileStageAvatar(
                                        avatarPath = userState.avatarUri,
                                        frameKey = preset.frameKey,
                                        auraKey = preset.avatarAuraKey,
                                        size = 36.dp,
                                        showBadgeIcon = false
                                    )
                                }
                            },
                            previewHeader = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AnimatedNicknameText(
                                        nickname = userState.effectiveNickname,
                                        effectKey = preset.nickEffectKey,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    ProfileStatusBadgePill(badgeKey = preset.statusBadgeKey, compact = true)
                                }
                            },
                            onClick = {
                                if (!unlocked && !isEquipped) onLockedAttempt(reqText)
                                else onApplyPreset(if (isEquipped) null else preset)
                            }
                        )
                    }
                }

                "AURA" -> {
                    if (userState.activeAvatarAura != null) {
                        AppleSecondaryButton(
                            text = "Снять текущую ауру",
                            onClick = { onEquipAvatarAura(null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clear_current_aura")
                        )
                    }
                    if (floatingItems.isNotEmpty()) {
                        AppleGlassNiche(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Активные пузырьки на орбите (${floatingItems.size}/6)",
                                    color = Color(0xFF00F5D4),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                                val bubblesStripScroll = rememberScrollState()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScrollEdgeFade(bubblesStripScroll, startFade = 16.dp, endFade = 16.dp)
                                        .horizontalScroll(bubblesStripScroll),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    floatingItems.forEach { item ->
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(item.rarityColor.copy(alpha = 0.16f))
                                                .border(1.dp, item.rarityColor.copy(alpha = 0.45f), CircleShape)
                                                .clickable { onInspectBubble(item) }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "${item.icon} ${item.label}",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Покупайте NFT в разделе «Крипто» или выигрывайте коллекционные лоты на аукционе — они появятся как живые пузырьки вокруг вашей аватарки!",
                            color = TextMuted,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }

                    ProfileCosmeticsCatalog.visibleAvatarAuras(userState).forEach { aura ->
                        val unlocked = ProfileCosmeticsCatalog.isUnlocked(aura.minLevel, aura.minPrestige, userState, aura.adminOnly)
                        val isEquipped = userState.activeAvatarAura == aura.key
                        val reqText = buildCosmeticReqText(aura.minLevel, aura.minPrestige, aura.adminOnly)
                        CosmeticOptionRow(
                            title = aura.title,
                            description = aura.description,
                            reqText = reqText,
                            unlocked = unlocked,
                            isEquipped = isEquipped,
                            buttonTag = "aura_btn_${aura.key}",
                            leading = {
                                ProfileStageAvatar(
                                    avatarPath = userState.avatarUri,
                                    frameKey = userState.activeFrame,
                                    auraKey = aura.key,
                                    size = 44.dp,
                                    showBadgeIcon = false
                                )
                            },
                            onClick = {
                                if (!unlocked) onLockedAttempt(reqText)
                                else onEquipAvatarAura(if (isEquipped) null else aura.key)
                            }
                        )
                    }
                }

                "STATUS" -> {
                    if (userState.activeStatusBadge != null) {
                        AppleSecondaryButton(
                            text = "Снять текущий статус-бейдж",
                            onClick = { onEquipStatusBadge(null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clear_current_status")
                        )
                    }
                    ProfileCosmeticsCatalog.visibleStatusBadges(userState).forEach { badge ->
                        val unlocked = ProfileCosmeticsCatalog.isUnlocked(badge.minLevel, badge.minPrestige, userState, badge.adminOnly)
                        val isEquipped = userState.activeStatusBadge == badge.key
                        val reqText = buildCosmeticReqText(badge.minLevel, badge.minPrestige, badge.adminOnly)
                        CosmeticOptionRow(
                            title = badge.title,
                            description = badge.description,
                            reqText = reqText,
                            unlocked = unlocked,
                            isEquipped = isEquipped,
                            buttonTag = "status_btn_${badge.key}",
                            leading = {
                                ProfileStatusBadgePill(badgeKey = badge.key, compact = true)
                            },
                            onClick = {
                                if (!unlocked) onLockedAttempt(reqText)
                                else onEquipStatusBadge(if (isEquipped) null else badge.key)
                            }
                        )
                    }
                }

                "FRAME" -> {
                    if (userState.activeFrame != null) {
                        AppleSecondaryButton(
                            text = "Снять текущую рамку",
                            onClick = { onEquipFrame(null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clear_current_frame")
                        )
                    }
                    ProfileCosmeticsCatalog.visibleFrames(userState).forEach { frame ->
                        val unlocked = ProfileCosmeticsCatalog.isUnlocked(frame.minLevel, frame.minPrestige, userState, frame.adminOnly)
                        val isEquipped = userState.activeFrame == frame.key
                        val reqText = buildCosmeticReqText(frame.minLevel, frame.minPrestige, frame.adminOnly)
                        CosmeticOptionRow(
                            title = frame.title,
                            description = frame.description,
                            reqText = reqText,
                            unlocked = unlocked,
                            isEquipped = isEquipped,
                            buttonTag = "frame_btn_${frame.key}",
                            leading = {
                                ProfileStageAvatar(
                                    avatarPath = userState.avatarUri,
                                    frameKey = frame.key,
                                    size = 44.dp,
                                    showBadgeIcon = false
                                )
                            },
                            onClick = {
                                if (!unlocked) onLockedAttempt(reqText)
                                else onEquipFrame(if (isEquipped) null else frame.key)
                            }
                        )
                    }
                }

                "NICK" -> {
                    if (userState.activeNickEffect != null) {
                        AppleSecondaryButton(
                            text = "Снять стиль никнейма",
                            onClick = { onEquipNickEffect(null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clear_current_nick")
                        )
                    }
                    ProfileCosmeticsCatalog.visibleNickEffects(userState).forEach { effect ->
                        val unlocked = ProfileCosmeticsCatalog.isUnlocked(effect.minLevel, effect.minPrestige, userState, effect.adminOnly)
                        val isEquipped = userState.activeNickEffect == effect.key
                        val reqText = buildCosmeticReqText(effect.minLevel, effect.minPrestige, effect.adminOnly)
                        CosmeticOptionRow(
                            title = effect.title,
                            description = effect.description,
                            reqText = reqText,
                            unlocked = unlocked,
                            isEquipped = isEquipped,
                            buttonTag = "nick_btn_${effect.key}",
                            previewHeader = {
                                AnimatedNicknameText(
                                    nickname = userState.effectiveNickname,
                                    effectKey = effect.key,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            onClick = {
                                if (!unlocked) onLockedAttempt(reqText)
                                else onEquipNickEffect(if (isEquipped) null else effect.key)
                            }
                        )
                    }
                }

                "BANNER" -> {
                    if (userState.activeBannerTheme != null) {
                        AppleSecondaryButton(
                            text = "Снять фон профиля",
                            onClick = { onEquipBannerTheme(null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clear_current_banner")
                        )
                    }
                    ProfileCosmeticsCatalog.visibleBannerThemes(userState).forEach { banner ->
                        val unlocked = ProfileCosmeticsCatalog.isUnlocked(banner.minLevel, banner.minPrestige, userState, banner.adminOnly)
                        val isEquipped = userState.activeBannerTheme == banner.key
                        val reqText = buildCosmeticReqText(banner.minLevel, banner.minPrestige, banner.adminOnly)
                        CosmeticOptionRow(
                            title = banner.title,
                            description = banner.description,
                            reqText = reqText,
                            unlocked = unlocked,
                            isEquipped = isEquipped,
                            buttonTag = "banner_btn_${banner.key}",
                            leading = {
                                Box(
                                    modifier = Modifier
                                        .size(width = 50.dp, height = 38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ObsidianCard)
                                        .border(1.dp, banner.accentColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                ) {
                                    ProfileBannerBackground(bannerKey = banner.key, modifier = Modifier.fillMaxSize())
                                }
                            },
                            onClick = {
                                if (!unlocked) onLockedAttempt(reqText)
                                else onEquipBannerTheme(if (isEquipped) null else banner.key)
                            }
                        )
                    }
                }

                "ADMIN" -> if (userState.isAdminUnlocked) {
                    AppleGlassNiche(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text("Бейдж ADMIN", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Text("Автоматически подстраивается под стиль вашего профиля", color = TextMuted, fontSize = 11.sp)
                                }
                                AdminAdaptiveBadgePill(userState = userState.copy(showAdminBadge = true), compact = true)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Показывать рядом с ником", color = Color.White, fontSize = 13.sp)
                                Switch(
                                    checked = userState.showAdminBadge,
                                    onCheckedChange = onToggleAdminBadge
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (userState.adminBadgeBeforeNick) "Позиция: Слева от ника" else "Позиция: Справа от ника",
                                    color = Color.White,
                                    fontSize = 13.sp
                                )
                                Switch(
                                    checked = userState.adminBadgeBeforeNick,
                                    onCheckedChange = onToggleAdminBadgePosition,
                                    enabled = userState.showAdminBadge
                                )
                            }
                        }
                    }

                    Text(
                        text = "Секретные эффекты ADMIN также доступны в общих разделах рамок, ников, статусов, аур и фонов.",
                        color = TextMuted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private fun buildCosmeticReqText(minLevel: Int, minPrestige: Int, adminOnly: Boolean): String {
    if (adminOnly) return "Секретный доступ ADMIN"
    return buildString {
        if (minPrestige > 0) append("Престиж $minPrestige")
        if (minLevel > 1) {
            if (isNotEmpty()) append(" • ")
            append("Ур. $minLevel")
        }
        if (isEmpty()) append("Доступно сразу")
    }
}

@Composable
private fun CosmeticOptionRow(
    title: String,
    description: String,
    reqText: String,
    unlocked: Boolean,
    isEquipped: Boolean,
    buttonTag: String,
    leading: (@Composable () -> Unit)? = null,
    previewHeader: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val themeAccent = LocalThemeAccentColor.current
    val borderColor by animateColorAsState(
        targetValue = when {
            isEquipped -> MoneyGreen.copy(alpha = 0.65f)
            unlocked -> themeAccent.copy(alpha = 0.30f)
            else -> GlassNicheBorder
        },
        animationSpec = Motion.smoothSpec(),
        label = "cosmetic_option_border_$buttonTag"
    )
    AppleGlassNiche(
        modifier = Modifier.fillMaxWidth(),
        borderColor = borderColor
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            leading?.invoke()
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                previewHeader?.invoke()
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    color = TextMuted,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
                Text(
                    text = if (unlocked) "Открыто ($reqText)" else "Требуется: $reqText",
                    color = if (unlocked) MoneyGreen else AttentionOrange,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            ApplePrimaryButton(
                text = when {
                    isEquipped -> "Снять"
                    unlocked -> "Надеть"
                    else -> "Закрыто"
                },
                enabled = unlocked || isEquipped,
                onClick = onClick,
                fontSize = 11.sp,
                minHeight = 36.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag(buttonTag)
            )
        }
    }
}




