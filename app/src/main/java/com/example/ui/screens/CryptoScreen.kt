package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserState
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.drawBehind
import com.example.ui.GameViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.CryptoEngine
import com.example.utils.MiningRigCatalog
import com.example.utils.NftTemplate
import com.example.utils.RpcRatePoint
import com.example.utils.SoundEffects
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.zIndex
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

data class CryptoExchangeAnimEvent(
    val id: Long,
    val isBuyCrypto: Boolean,
    val paidText: String,
    val receivedText: String
)

private data class CryptoPurchaseConfirm(
    val title: String,
    val description: String,
    val costText: String,
    val onConfirm: () -> Unit
)

@Composable
fun CryptoScreen(
    viewModel: GameViewModel,
    onCryptoExchange: (isBuyCrypto: Boolean, paidText: String, receivedText: String) -> Unit = { _, _, _ -> }
) {
    val userState by viewModel.userState.collectAsState()
    val isUserStateLoaded by viewModel.isUserStateLoaded.collectAsState()
    val ownedNfts by viewModel.ownedNfts.collectAsState()
    val cryptoRateState by viewModel.cryptoRateState.collectAsState()
    val cryptoProcessing by viewModel.cryptoProcessing.collectAsState()
    val isTabActive = LocalIsTabActive.current

    var activeSubTab by remember { mutableStateOf("EXCHANGE") } // EXCHANGE, SHOWCASE, PORTFOLIO, MINING
    val showWarningDialog = isUserStateLoaded &&
        isTabActive &&
        userState.hasAcceptedTOS &&
        userState.hasCompletedTutorial &&
        !userState.hasSeenCryptoWarning

    var errorPopupMessage by remember { mutableStateOf("") }
    var successPopupMessage by remember { mutableStateOf("") }

    // Hoisted tab states so switching & scrolling inside single LazyColumn stays seamless
    var exchangeAmountString by remember { mutableStateOf("") }
    var sellCryptoAmountString by remember { mutableStateOf("") }
    var showSellRpcConfirm by remember { mutableStateOf(false) }
    var pendingCryptoConfirm by remember { mutableStateOf<CryptoPurchaseConfirm?>(null) }
    var triggerTick by remember { mutableStateOf(0L) }
    var nftToSell by remember { mutableStateOf<Triple<com.example.data.OwnedNft, NftTemplate?, Long>?>(null) }
    var stakeInput by remember { mutableStateOf("1000") }

    val vmRateHistory by viewModel.cryptoRateHistory.collectAsState()
    val fallbackHistory = remember(cryptoRateState) {
        val state = cryptoRateState
        CryptoEngine.buildRateHistoryCatchUp(
            startRate = state?.currentRate ?: 1_000_000L,
            startSeed = state?.rateSeed ?: 42L,
            lastUpdateAtMs = state?.lastRateUpdateAt ?: System.currentTimeMillis(),
            nowMs = System.currentTimeMillis(),
            maxPoints = 24
        )
    }
    val rateHistory = remember(vmRateHistory, fallbackHistory, cryptoRateState) {
        val base = if (vmRateHistory.size >= 2) vmRateHistory else fallbackHistory
        val currentMicroRate = (cryptoRateState?.currentRate ?: 1_000_000L).coerceAtLeast(1L)
        val currentPrice = (1_000_000.0 / currentMicroRate).toFloat()
        val currentTs = cryptoRateState?.lastRateUpdateAt?.takeIf { it > 0L } ?: System.currentTimeMillis()
        if (base.isNotEmpty() && kotlin.math.abs(base.last().priceDollars - currentPrice) > 0.0001f) {
            (base + RpcRatePoint(currentPrice, currentTs)).takeLast(24)
        } else {
            base
        }
    }

    // Live valuation ticker while viewing portfolio
    LaunchedEffect(isTabActive, activeSubTab, ownedNfts.size) {
        if (isTabActive && activeSubTab == "PORTFOLIO" && ownedNfts.isNotEmpty()) {
            while (true) {
                delay(10000)
                triggerTick = System.currentTimeMillis()
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = LocalTopContentInsetDp.current + 2.dp,
                bottom = 150.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact Header Banner
            item(key = "crypto_header") {
                AppleGlassCard(
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = "Крипто-рынок",
                                tint = AppleAccentBlueLight,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "КРИПТО-РЫНОК RPCoin",
                                color = AppleAccentBlueLight,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Децентрализованный обмен RPCoin и торговля NFT",
                            color = TextMuted,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 3.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Balance Display Niches Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppleGlassNiche(
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "БАЛАНС СЧЁТА",
                                        color = Text60,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = formatCryptoCashCompact(userState.balance),
                                        color = MoneyGreen,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            AppleGlassNiche(
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "КОШЕЛЁК RPC",
                                        color = Text60,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    val rpcVal = userState.cryptoBalance / 1_000_000.0
                                    Text(
                                        text = formatRpcCompact(userState.cryptoBalance),
                                        color = AppleAccentTurquoise,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val currentRate = cryptoRateState?.currentRate ?: 1_000_000L
                                    val pricePerRpc = 1_000_000.0 / currentRate
                                    val estDollarVal = (rpcVal * pricePerRpc).toLong()
                                    Text(
                                        text = "≈ ${formatCryptoCashCompact(estDollarVal)}",
                                        color = Text60,
                                        fontSize = 9.5.sp,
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

            // Sub-Navigation Tabs
            item(key = "crypto_subtabs") {
                val subtabItems = listOf(
                    SubtabItem("EXCHANGE", "Обмен", Icons.Filled.SwapHoriz),
                    SubtabItem("SHOWCASE", "NFT", Icons.Filled.Storefront),
                    SubtabItem("PORTFOLIO", "Портфель", Icons.Filled.AccountBalanceWallet),
                    SubtabItem("MINING", "Майнинг", Icons.Filled.ElectricalServices)
                )
                AppleSubtabRail(
                    items = subtabItems,
                    selectedId = activeSubTab,
                    onSelect = { activeSubTab = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item(key = "crypto_subtab_body") {
                val cryptoTabKeys = remember { listOf("EXCHANGE", "SHOWCASE", "PORTFOLIO", "MINING") }
                AnimatedContent(
                    targetState = activeSubTab,
                    transitionSpec = {
                        val fromIdx = cryptoTabKeys.indexOf(initialState)
                        val toIdx = cryptoTabKeys.indexOf(targetState)
                        iosTabContentTransition(if (toIdx >= fromIdx) 1 else -1)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .subtabSwipeNavigation(
                            tabs = cryptoTabKeys,
                            selectedTab = activeSubTab,
                            onSelectTab = { activeSubTab = it }
                        ),
                    label = "crypto_subtab_anim"
                ) { targetSubTab ->
                    when (targetSubTab) {
                        "EXCHANGE" -> ExchangeTabColumn(
                            viewModel = viewModel,
                            userState = userState,
                            rateState = cryptoRateState,
                            rateHistory = rateHistory,
                            processing = cryptoProcessing,
                            exchangeAmountString = exchangeAmountString,
                            onExchangeAmountChange = { exchangeAmountString = it },
                            sellCryptoAmountString = sellCryptoAmountString,
                            onSellCryptoAmountChange = { sellCryptoAmountString = it },
                            onRequestBuyConfirm = { confirm -> pendingCryptoConfirm = confirm },
                            onRequestSellConfirm = { showSellRpcConfirm = true },
                            onError = { errorPopupMessage = it },
                            onSuccess = { successPopupMessage = it },
                            onCryptoExchange = onCryptoExchange
                        )
                        "SHOWCASE" -> ShowcaseTabColumn(
                            processing = cryptoProcessing,
                            onRequestBuyNft = { template ->
                                pendingCryptoConfirm = CryptoPurchaseConfirm(
                                    title = "Подтверждение покупки NFT",
                                    description = "Вы действительно хотите приобрести NFT «${template.name}»?",
                                    costText = formatRpcCompact(template.basePriceCrypto),
                                    onConfirm = {
                                        viewModel.buyNft(
                                            templateKey = template.key,
                                            onSuccess = {
                                                successPopupMessage = "Поздравляем! Вы приобрели NFT: ${template.name}"
                                                SoundEffects.playWin()
                                            },
                                            onError = { errorPopupMessage = it }
                                        )
                                    }
                                )
                            }
                        )
                        "PORTFOLIO" -> PortfolioTabColumn(
                            ownedNfts = ownedNfts,
                            triggerTick = triggerTick,
                            processing = cryptoProcessing,
                            onSellRequest = { triple -> nftToSell = triple }
                        )
                        "MINING" -> MiningTabColumn(
                            viewModel = viewModel,
                            userState = userState,
                            stakeInput = stakeInput,
                            onStakeInputChange = { stakeInput = it },
                            onRequestBuyMiner = { key, name, cost, power ->
                                pendingCryptoConfirm = CryptoPurchaseConfirm(
                                    title = "Покупка майнера",
                                    description = "Купить оборудование «$name» (+${String.format("%,d", power)} RPC/мин)?",
                                    costText = formatRpcCompact(cost),
                                    onConfirm = {
                                        viewModel.buyMiningRig(
                                            tierKey = key,
                                            onSuccess = { successPopupMessage = "Майнер «$name» успешно куплен!" },
                                            onError = { errorPopupMessage = it }
                                        )
                                    }
                                )
                            },
                            onError = { errorPopupMessage = it },
                            onSuccess = { successPopupMessage = it }
                        )
                    }
                }
            }
        }

        // ONE-TIME RISK DISCLAIMER DIALOG (Apple Deep Glass Modal, 32dp)
        if (showWarningDialog) {
            ModalOverlay(onDismissRequest = {}, dismissOnBackPress = false) {
                var warningEntered by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { warningEntered = true }
                val backdropAlpha by animateFloatAsState(
                    targetValue = if (warningEntered) 0.40f else 0f,
                    animationSpec = tween(220),
                    label = "crypto_warn_bg"
                )
                val cardScale by animateFloatAsState(
                    targetValue = if (warningEntered) 1f else 0.90f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
                    label = "crypto_warn_scale"
                )
                val cardAlpha by animateFloatAsState(
                    targetValue = if (warningEntered) 1f else 0f,
                    animationSpec = tween(200),
                    label = "crypto_warn_alpha"
                )
                val cardOffset by animateFloatAsState(
                    targetValue = if (warningEntered) 0f else 28f,
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = 340f),
                    label = "crypto_warn_offset"
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = backdropAlpha))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .systemBarsPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = ObsidianCard.copy(alpha = 0.76f),
                        border = BorderStroke(
                            1.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.45f),
                                    AlertRed.copy(alpha = 0.35f),
                                    Color.White.copy(alpha = 0.15f)
                                )
                            )
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .graphicsLayer {
                                scaleX = cardScale
                                scaleY = cardScale
                                alpha = cardAlpha
                                translationY = cardOffset
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawBehind {
                                    // Top specular sheen
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.14f),
                                                Color.White.copy(alpha = 0.02f),
                                                Color.Transparent
                                            ),
                                            startY = 0f,
                                            endY = size.height * 0.35f
                                        )
                                    )
                                }
                                .padding(24.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(AlertRed.copy(alpha = 0.14f))
                                        .border(1.dp, AlertRed.copy(alpha = 0.35f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Warning,
                                        contentDescription = "Предупреждение",
                                        tint = AlertRed,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }

                                Text(
                                    text = "Предупреждение о рисках",
                                    color = Text100,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    text = "Цифровые активы и криптовалюта RPCoin обладают высокой волатильностью. NFT шаблоны могут как вырасти в цене, так и потерять стоимость. Действуйте взвешенно.",
                                    color = Text85,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    textAlign = TextAlign.Center
                                )

                                // Red-Orange Capsule Button (min 48dp)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFFFF453A), Color(0xFFD70015))
                                            )
                                        )
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                        .liquidPress(
                                            onClick = { viewModel.markCryptoWarningSeen() },
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Ознакомлен и принимаю риски",
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Confirmation Dialog for Expensive Crypto / NFT / Mining Purchases
        pendingCryptoConfirm?.let { confirm ->
            GlassDialog(
                onDismissRequest = { pendingCryptoConfirm = null },
                type = GlassDialogType.CONFIRM,
                title = confirm.title,
                confirmButton = {
                    ApplePrimaryButton(
                        text = "Подтвердить",
                        onClick = {
                            val action = confirm.onConfirm
                            pendingCryptoConfirm = null
                            action()
                        }
                    )
                },
                dismissButton = {
                    AppleSecondaryButton(
                        text = "Отмена",
                        onClick = { pendingCryptoConfirm = null }
                    )
                }
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(confirm.description, color = Text85, fontSize = 13.5.sp, textAlign = TextAlign.Center)
                    Text(
                        text = "Стоимость: ${confirm.costText}",
                        color = AppleAccentTurquoise,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        // Confirmation Dialog for Selling RPC
        if (showSellRpcConfirm) {
            val sanitizedSellString = sellCryptoAmountString.replace(',', '.')
            val inputDouble = sanitizedSellString.toDoubleOrNull() ?: 0.0
            val inputMicro = Math.round(inputDouble * 1_000_000.0).coerceAtMost(userState.cryptoBalance)
            val rateState = cryptoRateState
            val rawGame = if (rateState != null && rateState.currentRate > 0) inputMicro / rateState.currentRate else 0L
            val feeGame = rawGame * 200 / 10000
            val netGame = rawGame - feeGame

            GlassDialog(
                onDismissRequest = { showSellRpcConfirm = false },
                type = GlassDialogType.CONFIRM,
                title = "Подтверждение обмена RPC",
                confirmButton = {
                    ApplePrimaryButton(
                        text = "Обменять",
                        onClick = {
                            showSellRpcConfirm = false
                            viewModel.exchangeToGame(
                                cryptoAmount = inputMicro,
                                onSuccess = {
                                    val paidStr = String.format(Locale.US, "%.4f RPC", inputMicro / 1_000_000.0)
                                    val receivedStr = "${String.format(Locale.US, "%,d", netGame).replace(',', ' ')} $"
                                    sellCryptoAmountString = ""
                                    onCryptoExchange(false, paidStr, receivedStr)
                                    SoundEffects.playWin()
                                },
                                onError = { errorPopupMessage = it }
                            )
                        }
                    )
                },
                dismissButton = {
                    AppleSecondaryButton(
                        text = "Отмена",
                        onClick = { showSellRpcConfirm = false }
                    )
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Вы действительно хотите обменять $inputDouble RPC?", color = Text85, fontSize = 13.5.sp)
                    Text("Итого к получению: ${String.format("%,d", netGame)} $", color = MoneyGreen, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Комиссия сервиса: ${String.format("%,d", feeGame)} $", color = Text60, fontSize = 12.sp)
                }
            }
        }

        // Confirmation Dialog for Selling NFT
        nftToSell?.let { (nft, template, currentValue) ->
            val nftName = template?.name ?: nft.nftTemplateKey
            val rpcReward = currentValue / 1_000_000.0

            GlassDialog(
                onDismissRequest = { nftToSell = null },
                type = GlassDialogType.CONFIRM,
                title = "Подтверждение продажи NFT",
                confirmButton = {
                    ApplePrimaryButton(
                        text = "Продать",
                        destructive = true,
                        onClick = {
                            val targetId = nft.id
                            nftToSell = null
                            viewModel.sellNft(
                                nftId = targetId,
                                onSuccess = {
                                    successPopupMessage = "Успешно продано! Вы получили " + String.format("%.4f", rpcReward) + " RPC"
                                    SoundEffects.playWin()
                                },
                                onError = { errorPopupMessage = it }
                            )
                        }
                    )
                },
                dismissButton = {
                    AppleSecondaryButton(
                        text = "Отмена",
                        onClick = { nftToSell = null }
                    )
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Вы действительно хотите продать NFT «$nftName»?", color = Text85, fontSize = 13.5.sp)
                    Text(
                        "Вы получите: " + String.format("%.4f", rpcReward) + " RPC",
                        color = MoneyGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        // Floating Liquid Glass success/error popups positioned cleanly below top HUD
        AnimatedVisibility(
            visible = errorPopupMessage.isNotEmpty() || successPopupMessage.isNotEmpty(),
            enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { -it / 2 }),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp, start = 14.dp, end = 14.dp)
        ) {
            val isErr = errorPopupMessage.isNotEmpty()
            val msg = if (isErr) errorPopupMessage else successPopupMessage
            PopupMessage(
                message = msg,
                isError = isErr,
                onDismiss = {
                    if (isErr) errorPopupMessage = "" else successPopupMessage = ""
                }
            )
        }
    }
}

@Composable
fun TabButton(
    title: String,
    active: Boolean,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val containerColor = if (active) MaterialTheme.colorScheme.primary else GlassNicheBackground
    val textColor = if (active) getDynamicOnButtonTextColor(MaterialTheme.colorScheme.primary) else TextMuted
    val iconColor = if (active) getDynamicOnButtonTextColor(MaterialTheme.colorScheme.primary) else TextMuted
    val borderBrush = if (active) Brush.linearGradient(listOf(Color.White.copy(alpha = 0.45f), MaterialTheme.colorScheme.primary)) else AppleLiquidGlassBorder

    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderBrush),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                color = textColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                lineHeight = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun formatRpcDollarPrice(priceDollars: Double): String {
    return when {
        priceDollars >= 10.0 -> String.format(Locale.US, "%.2f $", priceDollars)
        priceDollars >= 1.0 -> String.format(Locale.US, "%.3f $", priceDollars)
        else -> String.format(Locale.US, "%.4f $", priceDollars)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExchangeTabColumn(
    viewModel: GameViewModel,
    userState: UserState,
    rateState: com.example.data.CryptoRateState?,
    rateHistory: List<RpcRatePoint>,
    processing: Boolean,
    exchangeAmountString: String,
    onExchangeAmountChange: (String) -> Unit,
    sellCryptoAmountString: String,
    onSellCryptoAmountChange: (String) -> Unit,
    onRequestBuyConfirm: (CryptoPurchaseConfirm) -> Unit,
    onRequestSellConfirm: () -> Unit,
    onError: (String) -> Unit,
    onSuccess: (String) -> Unit,
    onCryptoExchange: (isBuyCrypto: Boolean, paidText: String, receivedText: String) -> Unit
) {
    val currentRate = rateState?.currentRate ?: 1_000_000L
    val pricePerRpcInDollars = 1_000_000.0 / currentRate
    val isTabActive = LocalIsTabActive.current
    val fxTier = LocalFxTier.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var inspectedIndex by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(rateHistory.size) {
        val current = inspectedIndex
        if (current != null && rateHistory.isNotEmpty() && current > rateHistory.lastIndex) {
            inspectedIndex = rateHistory.lastIndex
        }
    }

    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateTimeFmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale("ru")) }

    val inspectedPoint = inspectedIndex?.let { rateHistory.getOrNull(it) }
    val displayedPriceDollars = inspectedPoint?.priceDollars?.toDouble() ?: pricePerRpcInDollars
    val anchorStartPrice = rateHistory.firstOrNull()?.priceDollars?.toDouble() ?: pricePerRpcInDollars
    val pctDelta = if (anchorStartPrice > 0.0001) {
        ((displayedPriceDollars - anchorStartPrice) / anchorStartPrice) * 100.0
    } else 0.0
    val isPositiveDelta = pctDelta >= 0.0

    val minHistoryPrice = remember(rateHistory) { rateHistory.minOfOrNull { it.priceDollars } ?: 0f }
    val maxHistoryPrice = remember(rateHistory) { rateHistory.maxOfOrNull { it.priceDollars } ?: 0f }

    val livePulseScale: Float
    val livePulseAlpha: Float
    if (isTabActive && fxTier != FxTier.LITE) {
        val liveInf = rememberInfiniteTransition(label = "crypto_live_pulse")
        livePulseScale = liveInf.animateFloat(
            initialValue = 1f,
            targetValue = 1.85f,
            animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Restart),
            label = "crypto_live_scale"
        ).value
        livePulseAlpha = liveInf.animateFloat(
            initialValue = 0.55f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
            label = "crypto_live_alpha"
        ).value
    } else {
        livePulseScale = 1f
        livePulseAlpha = 0f
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Exchange Rate Ticker Card
        AppleGlassCard(
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = if (inspectedPoint != null) "ИСТОРИЯ КУРСА RPCoin" else "ТЕКУЩИЙ КУРС RPCoin",
                            color = Text85,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = (if (isPositiveDelta) MoneyGreen else AlertRed).copy(alpha = 0.16f),
                            shape = CircleShape,
                            border = BorderStroke(
                                0.6.dp,
                                (if (isPositiveDelta) MoneyGreen else AlertRed).copy(alpha = 0.42f)
                            )
                        ) {
                            Text(
                                text = String.format(Locale.US, "%+.2f%%", pctDelta),
                                color = if (isPositiveDelta) MoneyGreen else AlertRed,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (inspectedPoint != null) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable {
                                    inspectedIndex = null
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                .testTag("crypto_chart_live_reset"),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Surface(
                                color = AppleAccentTurquoise.copy(alpha = 0.18f),
                                shape = CircleShape,
                                border = BorderStroke(0.8.dp, AppleAccentTurquoise.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(MoneyGreen, CircleShape)
                                    )
                                    Text(
                                        text = "К LIVE",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (livePulseAlpha > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .graphicsLayer {
                                                scaleX = livePulseScale
                                                scaleY = livePulseScale
                                                alpha = livePulseAlpha
                                            }
                                            .background(MoneyGreen, CircleShape)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(MoneyGreen, CircleShape)
                                )
                            }
                            Text(
                                text = "LIVE",
                                color = MoneyGreen,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "1 RPCoin = ",
                        color = Text60,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = formatRpcDollarPrice(displayedPriceDollars),
                        color = if (inspectedPoint != null) Color.White else AppleAccentTurquoise,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Spacer(modifier = Modifier.height(5.dp))

                if (inspectedPoint != null) {
                    val minsAgo = ((System.currentTimeMillis() - inspectedPoint.timestampMs).coerceAtLeast(0L) / 60_000L)
                    val agoLabel = when {
                        inspectedIndex == rateHistory.lastIndex -> "актуальный курс"
                        minsAgo <= 0L -> "менее 1 мин назад"
                        else -> "$minsAgo мин назад"
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.08f),
                        shape = CircleShape,
                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f))
                    ) {
                        Text(
                            text = "${dateTimeFmt.format(Date(inspectedPoint.timestampMs))}  •  $agoLabel",
                            color = Text85,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Мин: ${formatRpcDollarPrice(minHistoryPrice.toDouble())}  •  Макс: ${formatRpcDollarPrice(maxHistoryPrice.toDouble())}  •  Нажмите на график",
                        color = Text60,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Interactive Exchange Chart in AppleGlassNiche
                AppleGlassNiche(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .testTag("rpcoin_interactive_chart")
                ) {
                    var plotWidthPx by remember { mutableFloatStateOf(1f) }
                    val padHorizDp = 12.dp
                    val padTopDp = 30.dp
                    val padBottomDp = 24.dp

                    val targetIdxFloat = (inspectedIndex ?: rateHistory.lastIndex.coerceAtLeast(0)).toFloat()
                    val animatedCursorIdx by animateFloatAsState(
                        targetValue = targetIdxFloat,
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 750f),
                        label = "rpcoin_chart_cursor"
                    )

                    fun updateInspectedFromX(localX: Float) {
                        if (rateHistory.size <= 1) return
                        val padPx = with(density) { padHorizDp.toPx() }
                        val usableW = (plotWidthPx - padPx * 2f).coerceAtLeast(1f)
                        val rel = ((localX - padPx) / usableW).coerceIn(0f, 1f)
                        val newIdx = (rel * (rateHistory.size - 1)).roundToInt().coerceIn(0, rateHistory.lastIndex)
                        if (inspectedIndex != newIdx) {
                            inspectedIndex = newIdx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }

                    val chartMinMax = remember(rateHistory) {
                        if (rateHistory.size > 1) {
                            val minR = rateHistory.minOf { it.priceDollars }
                            val maxR = rateHistory.maxOf { it.priceDollars }
                            minR to (maxR - minR).coerceAtLeast(0.01f)
                        } else {
                            0f to 1f
                        }
                    }
                    val gridDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f) }
                    val crosshairDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onSizeChanged { plotWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                            .pointerInput(rateHistory.size) {
                                detectTapGestures(
                                    onTap = { offset ->
                                        if (rateHistory.size <= 1) return@detectTapGestures
                                        val padPx = with(density) { padHorizDp.toPx() }
                                        val usableW = (plotWidthPx - padPx * 2f).coerceAtLeast(1f)
                                        val rel = ((offset.x - padPx) / usableW).coerceIn(0f, 1f)
                                        val tappedIdx = (rel * (rateHistory.size - 1)).roundToInt().coerceIn(0, rateHistory.lastIndex)
                                        inspectedIndex = if (inspectedIndex == tappedIdx) null else tappedIdx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                )
                            }
                            .pointerInput(rateHistory.size) {
                                detectHorizontalDragGestures(
                                    onDragStart = { startOffset ->
                                        updateInspectedFromX(startOffset.x)
                                    },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        updateInspectedFromX(change.position.x)
                                    }
                                )
                            }
                    ) {
                        Spacer(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawWithCache {
                                    val padH = padHorizDp.toPx()
                                    val padTop = padTopDp.toPx()
                                    val padBottom = padBottomDp.toPx()
                                    val chartW = (size.width - padH * 2f).coerceAtLeast(1f)
                                    val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                                    val (minRate, range) = chartMinMax
                                    val stepX = if (rateHistory.size > 1) chartW / (rateHistory.size - 1) else chartW

                                    fun yForPrice(price: Float): Float {
                                        val pct = ((price - minRate) / range).coerceIn(0f, 1f)
                                        return padTop + chartH - (pct * chartH)
                                    }

                                    val linePath = Path()
                                    val fillPath = Path()
                                    if (rateHistory.size > 1) {
                                        rateHistory.forEachIndexed { idx, point ->
                                            val x = padH + idx * stepX
                                            val y = yForPrice(point.priceDollars)
                                            if (idx == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
                                        }
                                        fillPath.addPath(linePath)
                                        fillPath.lineTo(padH + chartW, padTop + chartH)
                                        fillPath.lineTo(padH, padTop + chartH)
                                        fillPath.close()
                                    }
                                    val lastDotCenter = if (rateHistory.isNotEmpty()) {
                                        Offset(padH + chartW, yForPrice(rateHistory.last().priceDollars))
                                    } else Offset.Zero
                                    val fillBrush = Brush.verticalGradient(
                                        colors = listOf(AppleAccentTurquoise.copy(alpha = 0.28f), Color.Transparent),
                                        startY = padTop,
                                        endY = padTop + chartH
                                    )
                                    val lineStroke = Stroke(
                                        width = 2.5.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                    val gridStrokePx = 1.dp.toPx()
                                    val vLineStrokePx = 1.2.dp.toPx()
                                    val hLineStrokePx = 1.dp.toPx()
                                    val topOvershootPx = 4.dp.toPx()

                                    onDrawBehind {
                                        listOf(0f, 0.5f, 1f).forEach { fraction ->
                                            val gridY = padTop + chartH * fraction
                                            drawLine(
                                                color = Color.White.copy(alpha = 0.08f),
                                                start = Offset(padH, gridY),
                                                end = Offset(padH + chartW, gridY),
                                                strokeWidth = gridStrokePx,
                                                pathEffect = gridDashEffect
                                            )
                                        }

                                        if (rateHistory.size > 1) {
                                            drawPath(path = fillPath, brush = fillBrush)
                                            drawPath(path = linePath, color = AppleAccentTurquoise, style = lineStroke)

                                            val activeIdx = inspectedIndex
                                            if (activeIdx != null) {
                                                val safeFloatIdx = animatedCursorIdx.coerceIn(0f, (rateHistory.size - 1).toFloat())
                                                val loIdx = kotlin.math.floor(safeFloatIdx.toDouble()).toInt().coerceIn(0, rateHistory.lastIndex)
                                                val hiIdx = kotlin.math.ceil(safeFloatIdx.toDouble()).toInt().coerceIn(0, rateHistory.lastIndex)
                                                val t = safeFloatIdx - loIdx
                                                val interpPrice = rateHistory[loIdx].priceDollars +
                                                    (rateHistory[hiIdx].priceDollars - rateHistory[loIdx].priceDollars) * t
                                                val cursorX = padH + safeFloatIdx * stepX
                                                val cursorY = yForPrice(interpPrice)

                                                if (cursorX < padH + chartW) {
                                                    clipRect(
                                                        left = cursorX,
                                                        top = padTop,
                                                        right = padH + chartW,
                                                        bottom = padTop + chartH
                                                    ) {
                                                        drawRect(
                                                            color = Color(0x44070B16),
                                                            topLeft = Offset(cursorX, padTop),
                                                            size = androidx.compose.ui.geometry.Size(
                                                                (padH + chartW - cursorX).coerceAtLeast(0f),
                                                                chartH
                                                            )
                                                        )
                                                    }
                                                }

                                                drawLine(
                                                    color = Color.White.copy(alpha = 0.58f),
                                                    start = Offset(cursorX, padTop - topOvershootPx),
                                                    end = Offset(cursorX, padTop + chartH),
                                                    strokeWidth = vLineStrokePx,
                                                    pathEffect = crosshairDashEffect
                                                )
                                                drawLine(
                                                    color = AppleAccentTurquoise.copy(alpha = 0.48f),
                                                    start = Offset(padH, cursorY),
                                                    end = Offset(padH + chartW, cursorY),
                                                    strokeWidth = hLineStrokePx,
                                                    pathEffect = crosshairDashEffect
                                                )

                                                drawCircle(
                                                    color = AppleAccentTurquoise.copy(alpha = 0.28f),
                                                    radius = 11.dp.toPx(),
                                                    center = Offset(cursorX, cursorY)
                                                )
                                                drawCircle(
                                                    color = AppleAccentTurquoise,
                                                    radius = 5.5.dp.toPx(),
                                                    center = Offset(cursorX, cursorY)
                                                )
                                                drawCircle(
                                                    color = Color.White,
                                                    radius = 2.6.dp.toPx(),
                                                    center = Offset(cursorX, cursorY)
                                                )
                                            } else {
                                                if (livePulseAlpha > 0.01f) {
                                                    drawCircle(
                                                        color = AppleAccentTurquoise.copy(alpha = livePulseAlpha * 0.85f),
                                                        radius = (5.dp.toPx() * livePulseScale),
                                                        center = lastDotCenter
                                                    )
                                                }
                                                drawCircle(
                                                    color = AppleAccentTurquoise,
                                                    radius = 5.dp.toPx(),
                                                    center = lastDotCenter
                                                )
                                                drawCircle(
                                                    color = Color.White,
                                                    radius = 2.5.dp.toPx(),
                                                    center = lastDotCenter
                                                )
                                            }
                                        }
                                    }
                                }
                        )

                        // Subtle Max price axis overlay when in live mode
                        if (inspectedPoint == null) {
                            Text(
                                text = formatRpcDollarPrice(maxHistoryPrice.toDouble()),
                                color = Text60.copy(alpha = 0.72f),
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 12.dp)
                            )
                        }

                        // Floating exchange callout pill over the inspected point
                        if (inspectedPoint != null && rateHistory.size > 1) {
                            var pillWidthPx by remember { mutableIntStateOf(0) }
                            val padPx = with(density) { padHorizDp.toPx() }
                            val usableW = (plotWidthPx - padPx * 2f).coerceAtLeast(1f)
                            val frac = (animatedCursorIdx.coerceIn(0f, (rateHistory.size - 1).toFloat())) / (rateHistory.size - 1).toFloat()
                            val rawCenterX = padPx + usableW * frac
                            val minX = with(density) { 8.dp.roundToPx() }
                            val maxX = (plotWidthPx.roundToInt() - pillWidthPx - minX).coerceAtLeast(minX)
                            val clampedX = (rawCenterX.roundToInt() - pillWidthPx / 2).coerceIn(minX, maxX)

                            Surface(
                                color = Color(0xE810182C),
                                shape = CircleShape,
                                border = BorderStroke(0.9.dp, AppleAccentTurquoise.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .onSizeChanged { pillWidthPx = it.width }
                                    .offset { IntOffset(clampedX, with(density) { 5.dp.roundToPx() }) }
                            ) {
                                Text(
                                    text = "${formatRpcDollarPrice(inspectedPoint.priceDollars.toDouble())} · ${timeFmt.format(Date(inspectedPoint.timestampMs))}",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // Bottom time axis labels
                        if (rateHistory.size >= 2) {
                            val startTs = rateHistory.first().timestampMs
                            val midTs = rateHistory[rateHistory.size / 2].timestampMs
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = timeFmt.format(Date(startTs)),
                                    color = Text60.copy(alpha = 0.72f),
                                    fontSize = 9.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = timeFmt.format(Date(midTs)),
                                    color = Text60.copy(alpha = 0.72f),
                                    fontSize = 9.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Сейчас",
                                    color = AppleAccentTurquoise.copy(alpha = 0.85f),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Swap Panels - Buy
        AppleGlassCard(
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "ПОКУПКА RPC (ЗА ИГРОВЫЕ ДОЛЛАРЫ)",
                        color = MoneyGreen,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    TextField(
                        value = exchangeAmountString,
                        onValueChange = { onExchangeAmountChange(it.filter { char -> char.isDigit() }) },
                        placeholder = { Text("Сумма в игровых $", color = Text60) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = GlassNicheBackground,
                            unfocusedContainerColor = GlassNicheBackground,
                            focusedTextColor = Text100,
                            unfocusedTextColor = Text100,
                            focusedIndicatorColor = AppleAccentBlue,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    // Quick percentage buttons as liquid glass capsules
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(0.25f, 0.50f, 1.0f).forEach { pct ->
                            val label = when (pct) {
                                0.25f -> "25%"
                                0.50f -> "50%"
                                else -> "ВСЁ"
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(CircleShape)
                                    .background(White08)
                                    .border(1.dp, AppleLiquidGlassBorder, CircleShape)
                                    .liquidPress(
                                        onClick = {
                                            val calculated = (userState.balance * pct).toLong()
                                            onExchangeAmountChange(calculated.toString())
                                        },
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, color = Text85, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    // Calculation preview
                    val inputVal = exchangeAmountString.toLongOrNull() ?: 0L
                    val grossReceived = inputVal * (rateState?.currentRate ?: 1_000_000L)
                    val calculatedFee = grossReceived * 200 / 10000 // 2% spread
                    val netReceived = (grossReceived - calculatedFee) / 1_000_000.0
                    val feeInRpc = calculatedFee / 1_000_000.0

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .infoHint(
                                title = "Комиссия обмена (2%)",
                                category = "Биржа",
                                description = "Небольшой спред биржи при конвертации долларов в RPCoin. Удерживается автоматически от суммы покупки — вы всегда видите итоговую сумму к получению до подтверждения.",
                                icon = Icons.Default.Percent,
                                accentColor = AlertRed,
                                metrics = listOf(
                                    InfoHintMetric("Ставка", "2%", AlertRed),
                                    InfoHintMetric("Сейчас", String.format("%.4f RPC", feeInRpc), AlertRed)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                enforceMinTouchTarget = false
                            )
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Комиссия обмена (2%):", color = Text60, fontSize = 11.sp)
                            Icon(Icons.Default.Info, contentDescription = "Подробнее о комиссии", tint = Text35, modifier = Modifier.size(12.dp))
                        }
                        Text(String.format("%.4f RPC", feeInRpc), color = AlertRed, fontSize = 11.sp, maxLines = 1, softWrap = false)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Итого получите:", color = Text85, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(String.format("%.4f RPC", netReceived), color = AppleAccentTurquoise, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }

                    ApplePrimaryButton(
                        text = "КУПИТЬ RPC",
                        enabled = !processing,
                        onClick = {
                            if (inputVal <= 0L) {
                                onError("Введите корректную сумму для обмена!")
                                return@ApplePrimaryButton
                            }
                            val executeBuy = {
                                viewModel.exchangeToCrypto(
                                    amount = inputVal,
                                    onSuccess = {
                                        val paidStr = "${String.format(Locale.US, "%,d", inputVal).replace(',', ' ')} $"
                                        val receivedStr = String.format(Locale.US, "%.4f RPC", netReceived)
                                        onExchangeAmountChange("")
                                        onCryptoExchange(true, paidStr, receivedStr)
                                        SoundEffects.playWin()
                                    },
                                    onError = { onError(it) }
                                )
                            }
                            if (inputVal >= 25_000L) {
                                onRequestBuyConfirm(
                                    CryptoPurchaseConfirm(
                                        title = "Подтверждение покупки RPC",
                                        description = "Обменять ${String.format("%,d", inputVal)} $ на ≈ ${String.format("%.4f RPC", netReceived)}?",
                                        costText = "${String.format("%,d", inputVal)} $",
                                        onConfirm = executeBuy
                                    )
                                )
                            } else {
                                executeBuy()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
        }

        // Swap Panels - Sell
        AppleGlassCard(
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "ПРОДАЖА RPC (ОБМЕН НА ДОЛЛАРЫ)",
                        color = AppleAccentTurquoise,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    TextField(
                        value = sellCryptoAmountString,
                        onValueChange = onSellCryptoAmountChange,
                        placeholder = { Text("Количество RPC (например 1.5)", color = Text60) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = GlassNicheBackground,
                            unfocusedContainerColor = GlassNicheBackground,
                            focusedTextColor = Text100,
                            unfocusedTextColor = Text100,
                            focusedIndicatorColor = AppleAccentBlue,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    // Quick percentage buttons
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(0.25f, 0.50f, 1.0f).forEach { pct ->
                            val label = when (pct) {
                                0.25f -> "25%"
                                0.50f -> "50%"
                                else -> "ВСЁ"
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(CircleShape)
                                    .background(White08)
                                    .border(1.dp, AppleLiquidGlassBorder, CircleShape)
                                    .liquidPress(
                                        onClick = {
                                            val calculated = (userState.cryptoBalance * pct).toLong()
                                            onSellCryptoAmountChange((calculated / 1_000_000.0).toString())
                                        },
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, color = Text85, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    // Calculations
                    val sanitizedSellString = sellCryptoAmountString.replace(',', '.')
                    val inputDouble = sanitizedSellString.toDoubleOrNull() ?: 0.0
                    var inputMicro = Math.round(inputDouble * 1_000_000.0)
                    if (inputMicro > userState.cryptoBalance) {
                        inputMicro = userState.cryptoBalance
                    }

                    val rawGame = if (rateState != null && rateState.currentRate > 0) {
                        inputMicro / rateState.currentRate
                    } else 0L
                    val feeGame = rawGame * 200 / 10000 // 2% spread
                    val netGame = rawGame - feeGame

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .infoHint(
                                title = "Комиссия обмена (2%)",
                                category = "Биржа",
                                description = "Фиксированная комиссия биржи при продаже RPCoin за игровые доллары. Сразу вычитается из расчёта, чтобы показать чистую сумму на руки.",
                                icon = Icons.Default.Percent,
                                accentColor = AlertRed,
                                metrics = listOf(
                                    InfoHintMetric("Ставка", "2%", AlertRed),
                                    InfoHintMetric("Удержится", "${String.format("%,d", feeGame)} $", AlertRed)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                enforceMinTouchTarget = false
                            )
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Комиссия обмена (2%):", color = Text60, fontSize = 11.sp)
                            Icon(Icons.Default.Info, contentDescription = "Подробнее о комиссии", tint = Text35, modifier = Modifier.size(12.dp))
                        }
                        Text("${String.format("%,d", feeGame)} $", color = AlertRed, fontSize = 11.sp, maxLines = 1, softWrap = false)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Итого получите:", color = Text85, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("${String.format("%,d", netGame)} $", color = MoneyGreen, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }

                    ApplePrimaryButton(
                        text = "ПРОДАТЬ RPC",
                        enabled = !processing,
                        onClick = {
                            if (inputMicro <= 0L) {
                                onError("Введите корректную сумму RPC!")
                                return@ApplePrimaryButton
                            }
                            onRequestSellConfirm()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
            }
        }
    }
}

@Composable
private fun ShowcaseTabColumn(
    processing: Boolean,
    onRequestBuyNft: (NftTemplate) -> Unit
) {
    val rarities = remember { listOf("Все", "Обычный", "Редкий", "Эпический", "Легендарный", "Мифический") }
    var selectedRarity by remember { mutableStateOf("Все") }
    var visibleCount by remember(selectedRarity) { mutableIntStateOf(16) }

    val filteredTemplates = remember(selectedRarity) {
        if (selectedRarity == "Все") CryptoEngine.NFT_TEMPLATES
        else CryptoEngine.NFT_TEMPLATES.filter { it.rarityName == selectedRarity }
    }
    val displayedTemplates = remember(filteredTemplates, visibleCount) {
        filteredTemplates.take(visibleCount)
    }

    val filterScroll = rememberScrollState()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Compact scrollable rarity filter pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScrollEdgeFade(filterScroll, startFade = 14.dp, endFade = 14.dp)
                .horizontalScroll(filterScroll),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rarities.forEach { rarity ->
                val isSelected = selectedRarity == rarity
                val count = remember(rarity) {
                    if (rarity == "Все") CryptoEngine.NFT_TEMPLATES.size
                    else CryptoEngine.NFT_TEMPLATES.count { it.rarityName == rarity }
                }
                val accent = when (rarity) {
                    "Обычный" -> Color(0xFFB0B8C5)
                    "Редкий" -> Color(0xFF42A5F5)
                    "Эпический" -> Color(0xFFBA68C8)
                    "Легендарный" -> Color(0xFFFFA726)
                    "Мифический" -> Color(0xFFF06292)
                    else -> LocalThemeAccentColor.current
                }
                val animatedBg by animateColorAsState(
                    targetValue = if (isSelected) accent.copy(alpha = 0.28f) else Color(0x14FFFFFF),
                    animationSpec = tween(220),
                    label = "nft_filter_bg_$rarity"
                )
                val animatedBorderColor by animateColorAsState(
                    targetValue = if (isSelected) accent.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.16f),
                    animationSpec = tween(220),
                    label = "nft_filter_border_$rarity"
                )
                val chipScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.04f else 1f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                    label = "nft_filter_scale_$rarity"
                )
                AppleGlassPill(
                    onClick = { selectedRarity = rarity },
                    backgroundColor = animatedBg,
                    borderStroke = BorderStroke(
                        width = if (isSelected) 1.dp else 0.7.dp,
                        color = animatedBorderColor
                    ),
                    modifier = Modifier.graphicsLayer {
                        scaleX = chipScale
                        scaleY = chipScale
                    }
                ) {
                    Text(
                        text = "$rarity ($count)",
                        color = if (isSelected) Color.White else Text85,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        AnimatedContent(
            targetState = selectedRarity,
            transitionSpec = {
                val fromIdx = rarities.indexOf(initialState)
                val toIdx = rarities.indexOf(targetState)
                val dir = if (toIdx >= fromIdx) 1 else -1
                (fadeIn(tween(220)) +
                    slideInHorizontally(spring(dampingRatio = 0.86f, stiffness = 340f)) { it / 6 * dir } +
                    scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.86f, stiffness = 340f)))
                    .togetherWith(
                        fadeOut(tween(140)) +
                            slideOutHorizontally(tween(160)) { -it / 8 * dir }
                    )
            },
            label = "nft_rarity_switch"
        ) { targetRarity ->
            val targetFiltered = remember(targetRarity) {
                if (targetRarity == "Все") CryptoEngine.NFT_TEMPLATES
                else CryptoEngine.NFT_TEMPLATES.filter { it.rarityName == targetRarity }
            }
            val targetDisplayed = if (targetRarity == selectedRarity) {
                targetFiltered.take(visibleCount)
            } else {
                targetFiltered.take(16)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(spring(dampingRatio = 0.84f, stiffness = 320f)),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                targetDisplayed.forEach { template ->
                    key(template.key) {
                        NftShowcaseCard(
                            template = template,
                            processing = processing,
                            onBuy = { onRequestBuyNft(template) }
                        )
                    }
                }

                if (targetFiltered.size > targetDisplayed.size) {
                    val remaining = targetFiltered.size - targetDisplayed.size
                    AppleSecondaryButton(
                        text = "Показать ещё ($remaining)",
                        onClick = { visibleCount += 16 },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun NftShowcaseCard(
    template: NftTemplate,
    processing: Boolean,
    onBuy: () -> Unit
) {
    val rarityColor = remember(template.rarityColorHex) {
        Color(android.graphics.Color.parseColor(template.rarityColorHex))
    }

    AppleGlassCard(
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(16.dp),
        border = BorderStroke(1.dp, rarityColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Left text / info
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = rarityColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = template.rarityName.uppercase(),
                            color = rarityColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Text(
                        text = template.name,
                        color = Text100,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Decorative Hologram/Icon
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(rarityColor.copy(alpha = 0.14f))
                        .border(1.dp, rarityColor.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = template.iconEmoji, fontSize = 26.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = template.description,
                color = Text60,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("СТОИМОСТЬ ШАБЛОНА", color = Text60, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = formatRpcCompact(template.basePriceCrypto),
                        color = AppleAccentTurquoise,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                ApplePrimaryButton(
                    text = "КУПИТЬ",
                    enabled = !processing,
                    onClick = onBuy,
                    modifier = Modifier.widthIn(min = 112.dp)
                )
            }
        }
    }
}

@Composable
private fun PortfolioTabColumn(
    ownedNfts: List<com.example.data.OwnedNft>,
    triggerTick: Long,
    processing: Boolean,
    onSellRequest: (Triple<com.example.data.OwnedNft, NftTemplate?, Long>) -> Unit
) {
    AnimatedContent(
        targetState = ownedNfts.isEmpty(),
        transitionSpec = {
            (fadeIn(tween(220)) + expandVertically(spring(0.84f, 320f)))
                .togetherWith(fadeOut(tween(150)))
        },
        label = "portfolio_empty_anim"
    ) { isEmpty ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isEmpty) {
                AppleGlassCard(
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("🖼️", fontSize = 48.sp)
                        Text(
                            text = "ВАШ ПОРТФЕЛЬ NFT ПУСТ",
                            color = Text100,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Купите свои первые NFT в разделе Витрины!",
                            color = Text60,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                ownedNfts.forEach { nft ->
                    key(nft.id) {
                        val template = CryptoEngine.getTemplateByKey(nft.nftTemplateKey)
                        val now = if (triggerTick > 0L) triggerTick else System.currentTimeMillis()

                        val currentValue = CryptoEngine.calculateCurrentNftValue(
                            nft.purchasePriceCrypto,
                            nft.priceSeed,
                            nft.purchasedAt,
                            now
                        )

                        NftPortfolioCard(
                            nft = nft,
                            template = template,
                            currentValue = currentValue,
                            processing = processing,
                            onSell = {
                                onSellRequest(Triple(nft, template, currentValue))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NftPortfolioCard(
    nft: com.example.data.OwnedNft,
    template: NftTemplate,
    currentValue: Long,
    processing: Boolean,
    onSell: () -> Unit
) {
    val rarityColor = Color(android.graphics.Color.parseColor(template.rarityColorHex))

    val profitMicro = currentValue - nft.purchasePriceCrypto
    val profitPct = if (nft.purchasePriceCrypto > 0) {
        (profitMicro.toFloat() / nft.purchasePriceCrypto.toFloat()) * 100f
    } else 0f

    val isProfit = profitMicro >= 0
    val profitColor by animateColorAsState(
        targetValue = if (isProfit) MoneyGreen else AlertRed,
        animationSpec = tween(250),
        label = "nft_profit_color"
    )
    val profitSign = if (isProfit) "+" else ""
    val formattedPnlRpc = if (profitMicro > 0L) "+${formatRpcCompact(profitMicro)}" else formatRpcCompact(profitMicro)
    val formattedPnlPct = String.format(java.util.Locale.US, "$profitSign%.1f%%", profitPct)

    AppleGlassCard(
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(16.dp),
        border = BorderStroke(1.dp, rarityColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = rarityColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(0.6.dp, rarityColor.copy(alpha = 0.40f))
                    ) {
                        Text(
                            text = template.rarityName.uppercase(),
                            color = rarityColor,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = template.name,
                        color = Text100,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Rarity glass orb matching Showcase card (prevents clipped/bare emoji on edge)
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    rarityColor.copy(alpha = 0.24f),
                                    rarityColor.copy(alpha = 0.08f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.45f), rarityColor.copy(alpha = 0.50f))
                            ),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = template.iconEmoji, fontSize = 26.sp)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Pricing Area inside AppleGlassNiche
            AppleGlassNiche(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Цена покупки:", color = Text60, fontSize = 12.sp)
                        Text(
                            text = formatRpcCompact(nft.purchasePriceCrypto),
                            color = Text85,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Текущая цена:", color = Text60, fontSize = 12.sp)
                        Text(
                            text = formatRpcCompact(currentValue),
                            color = AppleAccentTurquoise,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    HorizontalDivider(
                        color = White08,
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .infoHint(
                                title = "Доходность (P&L)",
                                category = "Портфель NFT",
                                description = "Profit & Loss — разница между текущей рыночной ценой вашего NFT и суммой, за которую вы его купили. Зелёный означает прибыль, красный — временное падение цены.",
                                icon = Icons.AutoMirrored.Filled.TrendingUp,
                                accentColor = profitColor,
                                metrics = listOf(
                                    InfoHintMetric("Прибыль / убыток", formattedPnlRpc, profitColor),
                                    InfoHintMetric("В процентах", formattedPnlPct, profitColor)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                enforceMinTouchTarget = false
                            )
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Доходность (P&L):", color = Text60, fontSize = 12.sp)
                            Icon(Icons.Default.Info, contentDescription = "Что такое P&L", tint = Text35, modifier = Modifier.size(13.dp))
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formattedPnlRpc,
                                color = profitColor,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(profitColor.copy(alpha = 0.16f))
                                    .border(0.8.dp, profitColor.copy(alpha = 0.45f), CircleShape)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = formattedPnlPct,
                                    color = profitColor,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Sell Button - Sleek Liquid Glass capsule with 48dp touch target
            val sellShape = CircleShape
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(sellShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0x36FF453A),
                                Color(0x1CFF453A)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.28f), Color(0x66FF453A))
                        ),
                        sellShape
                    )
                    .drawBehind {
                        drawLine(
                            color = Color.White.copy(alpha = 0.24f),
                            start = Offset(14f, 1f),
                            end = Offset(size.width - 14f, 1f),
                            strokeWidth = 1f
                        )
                    }
                    .liquidPress(
                        onClick = onSell,
                        enabled = !processing,
                        shape = sellShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (processing) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp))
                } else {
                    Text(
                        text = "ПРОДАТЬ ЗА RPC (БЕЗ КОМИССИИ)",
                        color = Color(0xFFFF6961),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        letterSpacing = 0.3.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
fun PopupMessage(
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = if (isError) AlertRed else MoneyGreen

    LaunchedEffect(message) {
        delay(3500)
        onDismiss()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accentColor.copy(alpha = 0.28f),
                        Color(0xE00C1324)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(accentColor.copy(alpha = 0.72f), Color.White.copy(alpha = 0.25f))
                ),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onDismiss)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isError) Icons.Filled.Error else Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Закрыть",
                tint = Text60,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

// ================== MINING & STAKING TAB ==================
@Composable
private fun MiningTabColumn(
    viewModel: GameViewModel,
    userState: UserState,
    stakeInput: String,
    onStakeInputChange: (String) -> Unit,
    onRequestBuyMiner: (key: String, name: String, cost: Long, power: Long) -> Unit,
    onError: (String) -> Unit,
    onSuccess: (String) -> Unit
) {
    val miners = MiningRigCatalog.rigs

    val rawElapsedMinutes = ((System.currentTimeMillis() - userState.lastCryptoMiningCollect) / 60000L).coerceAtLeast(0L)
    val isMiningCapped = rawElapsedMinutes >= GameViewModel.MAX_CRYPTO_MINING_MINUTES && userState.cryptoMiningPower > 0L
    val elapsedMinutes = rawElapsedMinutes.coerceAtMost(GameViewModel.MAX_CRYPTO_MINING_MINUTES)
    val pendingMined = if (userState.cryptoMiningPower > 0L) {
        elapsedMinutes * userState.cryptoMiningPower * GameViewModel.MICRO_UNITS_PER_RPC
    } else 0L
    val miningProgressTarget = if (userState.cryptoMiningPower > 0L) {
        (elapsedMinutes.toFloat() / GameViewModel.MAX_CRYPTO_MINING_MINUTES.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedMiningProgress by animateFloatAsState(
        targetValue = miningProgressTarget,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 240f),
        label = "crypto_mining_progress"
    )
    val miningBorderColor by animateColorAsState(
        targetValue = if (isMiningCapped) AppleAccentTurquoise.copy(alpha = 0.72f) else AppleAccentBlue.copy(alpha = 0.35f),
        animationSpec = tween(280),
        label = "mining_border_color"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AppleGlassCard(
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(16.dp),
            border = BorderStroke(1.dp, miningBorderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "МАЙНИНГ ФЕРМЫ И ХЕШРЕЙТ",
                    color = AppleAccentBlueLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                )
                Text(
                    text = if (isMiningCapped) "Накопление достигло лимита (8 ч) — заберите монеты" else "Лимит автономного накопления: 8 ч",
                    color = if (isMiningCapped) AppleAccentTurquoise else Text60,
                    fontSize = 11.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Текущая мощность:", color = Text60, fontSize = 11.sp)
                        Text(
                            text = "+${String.format("%,d", userState.cryptoMiningPower)} RPC/мин",
                            color = Text100,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Накоплено монет:", color = Text60, fontSize = 11.sp)
                        Text(
                            text = formatRpcCompact(pendingMined),
                            color = AppleAccentTurquoise,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Liquid Glass autonomous cycle fill bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(GlassNicheBackground)
                        .border(0.6.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                ) {
                    if (animatedMiningProgress > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = animatedMiningProgress.coerceAtLeast(0.03f)
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                }
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(AppleAccentBlueLight, AppleAccentTurquoise)
                                    )
                                )
                        )
                    }
                }

                ApplePrimaryButton(
                    text = "ЗАБРАТЬ НАМАЙНЕННОЕ",
                    enabled = pendingMined > 0,
                    onClick = {
                        viewModel.collectMinedCrypto(
                            onSuccess = { mined ->
                                onSuccess("Собрано +${formatRpcCompact(mined)}!")
                            },
                            onError = onError
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Text("Оборудование для майнинга (${miners.size} моделей):", color = Text100, fontWeight = FontWeight.Bold, fontSize = 14.sp)

        miners.forEach { rig ->
            key(rig.key) {
                AppleGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GlassNicheBackground)
                                    .border(1.dp, AppleLiquidGlassBorder, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(rig.iconEmoji, fontSize = 20.sp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rig.name, color = Text100, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(rig.description, color = Text60, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("+${String.format("%,d", rig.powerPerMin)}/мин", color = AppleAccentBlueLight, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                                    Text("•", color = Text35, fontSize = 11.sp)
                                    Text(formatRpcCompact(rig.costCrypto), color = AppleAccentTurquoise, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                        ApplePrimaryButton(
                            text = "Купить",
                            onClick = { onRequestBuyMiner(rig.key, rig.name, rig.costCrypto, rig.powerPerMin) },
                            modifier = Modifier.widthIn(min = 86.dp)
                        )
                    }
                }
            }
        }

        AppleGlassCard(
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(16.dp),
            border = BorderStroke(1.dp, AppleAccentBlue.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "СТЕКИНГ ПУЛ (+20% БОНУС)",
                    color = AppleAccentBlueLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                )
                Text(
                    text = "Депонируйте RPCoin в пул доходности. Получайте +2% за каждый полный час в пуле (макс. +20% за 10 часов)!",
                    color = Text60,
                    fontSize = 11.5.sp
                )

                AnimatedContent(
                    targetState = userState.stakedCryptoAmount > 0,
                    transitionSpec = {
                        (fadeIn(tween(220)) + expandVertically(spring(0.84f, 340f)))
                            .togetherWith(fadeOut(tween(150)) + shrinkVertically(tween(180)))
                    },
                    label = "staking_state_anim"
                ) { isStaked ->
                    if (isStaked) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text("В стекинге:", color = Text60, fontSize = 11.sp)
                                Text(
                                    text = "${String.format("%.2f", userState.stakedCryptoAmount / 1_000_000.0)} RPC",
                                    color = AppleAccentTurquoise,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            ApplePrimaryButton(
                                text = "ЗАБРАТЬ",
                                onClick = {
                                    viewModel.unstakeCrypto(
                                        onSuccess = { payout ->
                                            onSuccess("Забрано из стекинга: +${String.format("%.2f", payout / 1_000_000.0)} RPC!")
                                        },
                                        onError = onError
                                    )
                                },
                                modifier = Modifier.widthIn(min = 100.dp)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = stakeInput,
                                onValueChange = { onStakeInputChange(it.filter { char -> char.isDigit() }) },
                                label = { Text("Сумма RPCoin в стекинг", color = Text60) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Text100,
                                    unfocusedTextColor = Text100,
                                    focusedBorderColor = AppleAccentBlue,
                                    unfocusedBorderColor = White08
                                )
                            )

                            ApplePrimaryButton(
                                text = "ОТПРАВИТЬ В СТЕКИНГ",
                                onClick = {
                                    val amt = stakeInput.toLongOrNull() ?: 0L
                                    viewModel.stakeCrypto(
                                        amount = amt * 1_000_000L,
                                        onSuccess = { onSuccess("Монеты успешно отправлены в стекинг!") },
                                        onError = onError
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatRpcCompact(micro: Long): String {
    val absMicro = kotlin.math.abs(micro)
    val rpc = absMicro / 1_000_000.0
    val sign = if (micro < 0L) "-" else ""
    return when {
        rpc >= 1_000_000_000.0 -> "${sign}${String.format(java.util.Locale.US, "%.2fB RPC", rpc / 1_000_000_000.0)}"
        rpc >= 1_000_000.0 -> "${sign}${String.format(java.util.Locale.US, "%.2fM RPC", rpc / 1_000_000.0)}"
        rpc >= 10_000.0 -> "${sign}${String.format(java.util.Locale.US, "%.1fK RPC", rpc / 1_000.0)}"
        rpc >= 100.0 -> "${sign}${String.format(java.util.Locale.US, "%.1f RPC", rpc)}"
        else -> "${sign}${String.format(java.util.Locale.US, "%.2f RPC", rpc)}"
    }
}

private fun formatCryptoCashCompact(amount: Long): String {
    val absVal = kotlin.math.abs(amount)
    val sign = if (amount < 0L) "-" else ""
    return when {
        absVal >= 1_000_000_000L -> "${sign}${String.format(java.util.Locale.US, "%.2fB $", absVal / 1_000_000_000.0)}"
        absVal >= 10_000_000L -> "${sign}${String.format(java.util.Locale.US, "%.1fM $", absVal / 1_000_000.0)}"
        else -> "${sign}${String.format(java.util.Locale.US, "%,d $", absVal).replace(',', ' ')}"
    }
}

private data class ExchangeParticle(
    val angleRad: Float,
    val speedFactor: Float,
    val radiusDp: Float,
    val swirlRad: Float,
    val delayFrac: Float,
    val isSecondary: Boolean
)

@Composable
fun CryptoExchangeFullscreenOverlay(
    event: CryptoExchangeAnimEvent,
    onDismiss: () -> Unit
) {
    val progress = remember(event.id) { Animatable(0f) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(event.id) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1650, easing = LinearEasing)
        )
        onDismiss()
    }

    val particles = remember(event.id) {
        val rng = java.util.Random(event.id * 31L + 7L)
        List(30) { idx ->
            val baseAngle = (idx / 30f) * (2f * PI.toFloat())
            ExchangeParticle(
                angleRad = baseAngle + (rng.nextFloat() - 0.5f) * 0.28f,
                speedFactor = 0.52f + rng.nextFloat() * 0.58f,
                radiusDp = 2.6f + rng.nextFloat() * 4.4f,
                swirlRad = (rng.nextFloat() - 0.5f) * 0.55f,
                delayFrac = rng.nextFloat() * 0.14f,
                isSecondary = idx % 3 == 0
            )
        }
    }

    val primaryColor = if (event.isBuyCrypto) AppleAccentTurquoise else MoneyGreen
    val secondaryColor = if (event.isBuyCrypto) AppleAccentBlue else AppleAccentTurquoise
    val badgeTitle = if (event.isBuyCrypto) "Покупка RPCoin" else "Обмен в доллары"
    val emblemIcon = if (event.isBuyCrypto) Icons.Filled.Diamond else Icons.Filled.MonetizationOn

    val t = progress.value
    val fadeIn = (t / 0.14f).coerceIn(0f, 1f).let { FastOutSlowInEasing.transform(it) }
    val fadeOut = ((1f - t) / 0.26f).coerceIn(0f, 1f).let { FastOutSlowInEasing.transform(it) }
    val envelope = minOf(fadeIn, fadeOut)

    val cardEnter = (t / 0.22f).coerceIn(0f, 1f)
    val cardPop = if (cardEnter < 1f) {
        val overshoot = 1.0f + sin(cardEnter * PI.toFloat()) * 0.09f
        (0.76f + 0.24f * FastOutSlowInEasing.transform(cardEnter)) * overshoot
    } else {
        1f - (1f - fadeOut) * 0.06f
    }

    val ringSpinDeg = t * 240f
    val arrowShiftPx = (t * 2.2f).let { (it - it.toInt()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(90f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w * 0.5f, h * 0.48f)
            val maxRadius = hypot(w, h) * 0.62f

            // Translucent deep scrim so glow and card read cleanly across HUD & bottom dock
            drawRect(color = ObsidianBackground.copy(alpha = 0.60f * envelope))

            // Primary expanding radial aura
            val bloomRadius = maxRadius * (0.28f + 0.78f * FastOutSlowInEasing.transform(t))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.42f * envelope),
                        secondaryColor.copy(alpha = 0.20f * envelope),
                        Color.Transparent
                    ),
                    center = center,
                    radius = bloomRadius.coerceAtLeast(1f)
                ),
                radius = bloomRadius,
                center = center
            )

            // Secondary subtle corner wave
            val altCenter = Offset(
                x = if (event.isBuyCrypto) w * 0.85f else w * 0.15f,
                y = h * (0.20f + 0.55f * t)
            )
            val altRadius = (w * 0.85f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondaryColor.copy(alpha = 0.22f * envelope),
                        Color.Transparent
                    ),
                    center = altCenter,
                    radius = altRadius
                ),
                radius = altRadius,
                center = altCenter
            )

            // Diagonal Liquid Glass light sweep
            val sweepProgress = ((t - 0.04f) / 0.62f).coerceIn(0f, 1f)
            if (sweepProgress > 0f && sweepProgress < 1f) {
                val bandWidth = w * 0.42f
                val startX = -bandWidth + (w + h * 0.65f + bandWidth * 2f) * FastOutSlowInEasing.transform(sweepProgress)
                val sweepAlpha = sin(sweepProgress * PI.toFloat()) * 0.24f
                val path = Path().apply {
                    moveTo(startX, 0f)
                    lineTo(startX + bandWidth, 0f)
                    lineTo(startX + bandWidth - h * 0.42f, h)
                    lineTo(startX - h * 0.42f, h)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            primaryColor.copy(alpha = sweepAlpha),
                            Color.White.copy(alpha = sweepAlpha * 0.9f),
                            Color.Transparent
                        ),
                        start = Offset(startX, 0f),
                        end = Offset(startX + bandWidth, h * 0.28f)
                    )
                )
            }

            // Three concentric expanding shockwave rings
            val ringDelays = floatArrayOf(0f, 0.09f, 0.19f)
            for (i in ringDelays.indices) {
                val rt = ((t - ringDelays[i]) / 0.72f).coerceIn(0f, 1f)
                if (rt > 0f && rt < 1f) {
                    val eased = FastOutSlowInEasing.transform(rt)
                    val ringRadius = (48.dp.toPx()) + maxRadius * 0.88f * eased
                    val ringAlpha = (1f - eased) * envelope * (if (i == 0) 0.72f else 0.42f)
                    val strokeW = (5.5f - 3.8f * eased).dp.toPx()
                    drawCircle(
                        color = (if (i == 1) secondaryColor else primaryColor).copy(alpha = ringAlpha),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = strokeW)
                    )
                }
            }

            // Radiating glowing energy particles
            for (p in particles) {
                val pt = ((t - p.delayFrac) / 0.82f).coerceIn(0f, 1f)
                if (pt > 0f && pt < 1f) {
                    val eased = FastOutSlowInEasing.transform(pt)
                    val dist = 54.dp.toPx() + maxRadius * 0.78f * p.speedFactor * eased
                    val angle = p.angleRad + p.swirlRad * eased
                    val px = center.x + cos(angle) * dist
                    val py = center.y + sin(angle) * dist
                    val pAlpha = sin(pt * PI.toFloat()).coerceIn(0f, 1f) * envelope
                    val pColor = if (p.isSecondary) secondaryColor else primaryColor
                    val r = p.radiusDp.dp.toPx() * (1f - 0.35f * pt)

                    drawCircle(
                        color = pColor.copy(alpha = pAlpha * 0.35f),
                        radius = r * 2.6f,
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = pAlpha * 0.92f),
                        radius = r * 0.85f,
                        center = Offset(px, py)
                    )
                }
            }
        }

        // Center frosted glass confirmation emblem card
        Box(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = envelope
                    scaleX = cardPop
                    scaleY = cardPop
                }
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.16f),
                            ObsidianBackground.copy(alpha = 0.82f)
                        )
                    )
                )
                .border(
                    width = 1.25.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            primaryColor.copy(alpha = 0.85f),
                            Color.White.copy(alpha = 0.45f),
                            secondaryColor.copy(alpha = 0.65f)
                        )
                    ),
                    shape = RoundedCornerShape(30.dp)
                )
                .padding(horizontal = 22.dp, vertical = 26.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Animated glowing emblem orb with spinning arc halo
                Box(
                    modifier = Modifier.size(84.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationZ = ringSpinDeg }
                    ) {
                        val arcStroke = 3.2.dp.toPx()
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color.Transparent,
                                    primaryColor,
                                    Color.White,
                                    secondaryColor,
                                    Color.Transparent
                                )
                            ),
                            startAngle = 0f,
                            sweepAngle = 290f,
                            useCenter = false,
                            style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        primaryColor.copy(alpha = 0.36f),
                                        secondaryColor.copy(alpha = 0.18f)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.45f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = emblemIcon,
                            contentDescription = badgeTitle,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Direction pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .background(primaryColor.copy(alpha = 0.18f))
                        .border(
                            width = 0.8.dp,
                            color = primaryColor.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(50.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeTitle.uppercase(),
                        color = primaryColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                }

                Text(
                    text = "Обмен выполнен!",
                    color = Text100,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                // Paid -> Received liquid pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(
                            width = 0.8.dp,
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = event.paidText,
                        color = Text85,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "в",
                        tint = primaryColor,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer {
                                translationX = (arrowShiftPx - 0.5f) * 6.dp.toPx()
                            }
                    )
                    Text(
                        text = event.receivedText,
                        color = primaryColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                Text(
                    text = "Нажмите, чтобы продолжить",
                    color = Text60,
                    fontSize = 11.sp,
                    modifier = Modifier.graphicsLayer {
                        alpha = ((t - 0.20f) / 0.20f).coerceIn(0f, 1f) * 0.85f
                    }
                )
            }
        }
    }
}


