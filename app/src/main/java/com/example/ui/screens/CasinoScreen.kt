package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.InventoryCar
import com.example.ui.GameViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.CarModel
import com.example.utils.GameData
import com.example.utils.Rarity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun CasinoScreen(
    viewModel: GameViewModel
) {
    var activeSubTab by remember { mutableStateOf("UPGRADER") } // UPGRADER, CRASH, WHEEL, CASES
    val activeEpoch by viewModel.activeEpochTheme.collectAsState()
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = LocalTopContentInsetDp.current + 4.dp,
                bottom = 16.dp
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- 1. Casino Mini Tab bar (Apple Glass Subtab Rail) ---
        val casinoTabs = remember {
            listOf(
                "UPGRADER" to "Upgrader",
                "CRASH" to "Crash",
                "BLACKJACK" to "Blackjack",
                "ROULETTE" to "Roulette",
                "HILO" to "Hi-Lo",
                "WHEEL" to "Wheel",
                "CASES" to "Cases",
                "SLOTS" to "Slots",
                "DRAG" to "Drag",
                "MINES" to "Mines",
                "TOWER" to "Tower",
                "DICE" to "Dice",
                "PLINKO" to "Plinko"
            )
        }
        AppleSubtabRail(
            items = casinoTabs,
            selectedItem = activeSubTab,
            onItemSelected = { activeSubTab = it },
            modifier = Modifier.fillMaxWidth()
        )

        // --- 2. Sub Tabs Body with AnimatedContent ---
        val casinoTabKeys = remember(casinoTabs) { casinoTabs.map { it.first } }
        Box(
            modifier = Modifier
                .weight(1f)
                .subtabSwipeNavigation(
                    tabs = casinoTabKeys,
                    selectedTab = activeSubTab,
                    onSelectTab = { activeSubTab = it }
                )
        ) {
            AnimatedContent(
                targetState = activeSubTab,
                transitionSpec = {
                    val fromIdx = casinoTabKeys.indexOf(initialState)
                    val toIdx = casinoTabKeys.indexOf(targetState)
                    iosTabContentTransition(if (toIdx >= fromIdx) 1 else -1)
                },
                label = "casino_tab_content_anim"
            ) { targetTab ->
                when (targetTab) {
                    "UPGRADER" -> UpgraderTab(viewModel = viewModel)
                    "CRASH" -> CrashTab(viewModel = viewModel)
                    "BLACKJACK" -> BlackjackTab(viewModel = viewModel)
                    "ROULETTE" -> RouletteTab(viewModel = viewModel)
                    "HILO" -> HiLoTab(viewModel = viewModel)
                    "WHEEL" -> WheelTab(viewModel = viewModel)
                    "CASES" -> CasesTab(viewModel = viewModel)
                    "SLOTS" -> SlotsTab(viewModel = viewModel)
                    "DRAG" -> DragRaceTab(viewModel = viewModel)
                    "MINES" -> MinesTab(viewModel = viewModel)
                    "TOWER" -> TowerTab(viewModel = viewModel)
                    "DICE" -> DiceTab(viewModel = viewModel)
                    "PLINKO" -> PlinkoTab(viewModel = viewModel)
                }
            }
        }
    }
}

/**
 * Единый стеклянный блок ввода ставки в стиле Apple Liquid Glass:
 * полноразмерное поле ввода (не сжимается кнопками) + аккуратный ряд быстрых чипов снизу.
 */
@Composable
internal fun CasinoBetInputSection(
    label: String = "Сумма ставки ($):",
    valueText: String,
    onValueChange: (String) -> Unit,
    presets: List<Pair<String, Long>>,
    onPresetSelect: (Long) -> Unit,
    enabled: Boolean,
    balance: Long
) {
    val themeAccent = LocalThemeAccentColor.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = label,
            color = TextLight,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold
        )
        OutlinedTextField(
            value = valueText,
            onValueChange = { raw -> onValueChange(raw.filter { it.isDigit() }) },
            enabled = enabled,
            placeholder = { Text("Введите ставку...", color = Text35, fontSize = 14.sp) },
            suffix = { Text("$", color = MoneyGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                disabledTextColor = Text60,
                focusedBorderColor = themeAccent.copy(alpha = 0.85f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                disabledBorderColor = Color.White.copy(alpha = 0.08f),
                focusedContainerColor = GlassNicheBackground,
                unfocusedContainerColor = GlassNicheBackground,
                disabledContainerColor = Color(0x28030814)
            ),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { (title, amount) ->
                val canAfford = amount <= 0L || balance >= amount
                val isChipEnabled = enabled && canAfford
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isChipEnabled) {
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.06f))
                                )
                            } else {
                                SolidColor(Color.White.copy(alpha = 0.04f))
                            }
                        )
                        .border(
                            1.dp,
                            if (isChipEnabled) AppleLiquidGlassBorderSubtle else SolidColor(Color.White.copy(alpha = 0.05f)),
                            RoundedCornerShape(12.dp)
                        )
                        .liquidPress(
                            onClick = { onPresetSelect(amount) },
                            enabled = isChipEnabled,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isChipEnabled) Color.White else Text35,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Стеклянный сегмент-чип для выбора параметров в играх казино.
 */
@Composable
internal fun CasinoGlassOptionChip(
    title: String,
    subtitle: String? = null,
    isSelected: Boolean,
    enabled: Boolean = true,
    accentColor: Color = LocalThemeAccentColor.current,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(shape)
            .background(
                when {
                    isSelected -> Brush.verticalGradient(
                        listOf(
                            accentColor.lighten(0.18f).copy(alpha = 0.42f),
                            accentColor.copy(alpha = 0.24f)
                        )
                    )
                    else -> Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.11f), Color.White.copy(alpha = 0.04f))
                    )
                }
            )
            .border(
                width = if (isSelected) 1.3.dp else 1.dp,
                brush = if (isSelected) {
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.75f), accentColor.copy(alpha = 0.45f))
                    )
                } else {
                    AppleLiquidGlassBorderSubtle
                },
                shape = shape
            )
            .drawBehind {
                if (isSelected) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.40f),
                        start = Offset(0f, 1f),
                        end = Offset(size.width, 1f),
                        strokeWidth = 1.5f
                    )
                }
            }
            .liquidPress(
                onClick = onClick,
                enabled = enabled,
                shape = shape
            )
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                color = if (!enabled) Text35 else Color.White,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = if (!enabled) Text35 else if (isSelected) Color.White.copy(alpha = 0.85f) else Text60,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ================== 1. UPGRADER SUB-TAB ==================
@Composable
fun UpgraderTab(viewModel: GameViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val activeEpoch by viewModel.activeEpochTheme.collectAsState()
    val userState by viewModel.userState.collectAsState()
    val ownedCars by viewModel.inventoryCars.collectAsState()
    val logs by viewModel.upgradeLogs.collectAsState()

    val upgraderMode by viewModel.upgraderMode.collectAsState()
    val isWatchMode = upgraderMode == "WATCHES"

    val sourceSelected by viewModel.selectedSourceCar.collectAsState()
    val targetSelected by viewModel.selectedTargetCar.collectAsState()
    val sourceWatchSelected by viewModel.selectedSourceWatch.collectAsState()
    val targetWatchSelected by viewModel.selectedTargetWatch.collectAsState()

    val sortedOwnedCars = remember(ownedCars) {
        ownedCars.sortedWith(
            compareBy<InventoryCar> { it.isFavorite }
                .thenBy { car -> GameData.cars.find { it.key == car.carKey }?.basePrice ?: 0L }
        )
    }

    val ownedWatchKeys = remember(userState.purchasedWatches) {
        userState.purchasedWatches.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }
    val sortedOwnedWatches = remember(ownedWatchKeys) {
        com.example.ui.availableWatches
            .filter { ownedWatchKeys.contains(it.key) }
            .sortedBy { it.price }
    }

    val isSpinning by viewModel.upgraderIsSpinning.collectAsState()
    val spinAngleTarget by viewModel.upgraderResultAngle.collectAsState()
    var spinSessionId by remember { mutableIntStateOf(0) }
    var activeSpinIsWatch by remember { mutableStateOf(false) }
    val wheelRotation = remember { Animatable(0f) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var showResultDialog by remember { mutableStateOf<Pair<Boolean, CarModel>?>(null) }
    var showWatchResultDialog by remember { mutableStateOf<Pair<Boolean, com.example.ui.WatchModel>?>(null) }
    var showSourceDialog by remember { mutableStateOf(false) }
    var showTargetDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (isSpinning && spinSessionId == 0) {
            spinSessionId = 1
        }
    }

    LaunchedEffect(spinSessionId) {
        if (spinSessionId > 0) {
            wheelRotation.snapTo(0f)
            wheelRotation.animateTo(
                targetValue = spinAngleTarget,
                animationSpec = tween(
                    durationMillis = 3500,
                    easing = CubicBezierEasing(0.1f, 0.8f, 0.15f, 1.0f)
                )
            )
            if (activeSpinIsWatch) {
                viewModel.finalizeWatchUpgraderDeterministic { won, watch ->
                    showWatchResultDialog = Pair(won, watch)
                    viewModel.recordActivityProgress(
                        earnedAmount = if (won) watch.price else 0L,
                        casinoWin = if (won) watch.price else 0L,
                        isUpgraderWin = won,
                        isUpgradeDone = won
                    )
                }
            } else {
                viewModel.finalizeUpgraderDeterministic { won, car ->
                    showResultDialog = Pair(won, car)
                    viewModel.recordActivityProgress(
                        earnedAmount = if (won) car.basePrice else 0L,
                        casinoWin = if (won) car.basePrice else 0L,
                        isUpgraderWin = won,
                        isUpgradeDone = won
                    )
                }
            }
            scope.launch { listState.animateScrollToItem(0) }
            val normalized = ((wheelRotation.value % 360f) + 360f) % 360f
            val shortestTarget = if (normalized > 180f) 360f else 0f
            wheelRotation.snapTo(normalized)
            wheelRotation.animateTo(
                targetValue = shortestTarget,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
            wheelRotation.snapTo(0f)
        }
    }

    var wasResultDialogOpen by remember { mutableStateOf(false) }
    LaunchedEffect(showResultDialog, showWatchResultDialog) {
        val openNow = showResultDialog != null || showWatchResultDialog != null
        if (wasResultDialogOpen && !openNow) {
            listState.animateScrollToItem(0)
        }
        wasResultDialogOpen = openNow
    }

    val currentChance = if (isWatchMode) {
        viewModel.calculateWatchUpgraderChance(sourceWatchSelected, targetWatchSelected)
    } else {
        viewModel.calculateUpgraderChance(sourceSelected, targetSelected)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollEdgeFade(listState, topFade = 18.dp, bottomFade = 0.dp),
        contentPadding = PaddingValues(bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Mode switcher: Cars vs Watches
        item {
            AppleGlassNiche(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CasinoGlassOptionChip(
                        title = "🚗 Авто",
                        isSelected = !isWatchMode,
                        enabled = !isSpinning,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("upgrader_mode_cars"),
                        onClick = { viewModel.upgraderMode.value = "CARS" }
                    )
                    CasinoGlassOptionChip(
                        title = "⌚ Часы (${com.example.ui.availableWatches.size})",
                        isSelected = isWatchMode,
                        enabled = !isSpinning,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("upgrader_mode_watches"),
                        onClick = { viewModel.upgraderMode.value = "WATCHES" }
                    )
                }
            }
        }

        // Core interactive widget area (Apple Glass Card, 28dp, thin blue rim)
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, AppleAccentBlue.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Wheel area
                    CircularUpgraderWheel(
                        chancePercent = currentChance,
                        isSpinning = isSpinning,
                        spinTargetAngle = spinAngleTarget,
                        rotationOverride = wheelRotation.value,
                        onSpinFinished = {}
                    )

                    // Upgrade Button
                    val canUpgrade = if (isWatchMode) {
                        sourceWatchSelected != null && targetWatchSelected != null && !isSpinning
                    } else {
                        sourceSelected != null && targetSelected != null && !isSpinning
                    }
                    if (canUpgrade) {
                        ApplePrimaryButton(
                            text = if (isSpinning) "ЗАГРУЗКА..." else "УЛУЧШИТЬ",
                            enabled = !isSpinning,
                            onClick = {
                                scope.launch { listState.animateScrollToItem(0) }
                                if (isWatchMode) {
                                    activeSpinIsWatch = true
                                    viewModel.prepareWatchUpgraderDeterministic(
                                        onResultReady = { _, _ -> spinSessionId++ },
                                        onError = { error ->
                                            activeSpinIsWatch = false
                                            Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                } else {
                                    activeSpinIsWatch = false
                                    viewModel.prepareUpgraderDeterministic(
                                        onResultReady = { _, _ -> spinSessionId++ },
                                        onError = { error ->
                                            Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upgrader_spin_button")
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, AppleLiquidGlassBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "ВЫБЕРИТЕ ПРЕДМЕТЫ",
                                color = Color.White.copy(alpha = 0.40f),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                }
            }
        }

        // Target / Source Chooser Side-By-Side Cards
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Source Card (Inventory selector)
                AppleGlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 104.dp),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(12.dp),
                    onClick = { if (!isSpinning) showSourceDialog = true }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ваша Ставка",
                                color = Text60,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Выбрать",
                                tint = Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        if (isWatchMode) {
                            val srcW = sourceWatchSelected
                            if (srcW != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(text = srcW.emoji, fontSize = 24.sp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = srcW.name,
                                            color = Text100,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = String.format("%,d $", srcW.price).replace(',', ' '),
                                            color = MoneyGreen,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "Выбрать часы из коллекции",
                                    color = Text85,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        } else {
                            val srcC = sourceSelected
                            if (srcC != null) {
                                val model = GameData.cars.find { it.key == srcC.carKey }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CarBrandLogo(
                                        carKey = model?.key ?: "",
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = model?.name ?: "Авто",
                                            color = Text100,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = String.format("%,d $", model?.basePrice ?: 0L).replace(',', ' '),
                                            color = MoneyGreen,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "Выбрать из гаража",
                                    color = Text85,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }

                // Target Card (Shop catalog selector)
                AppleGlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 104.dp),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(12.dp),
                    onClick = { if (!isSpinning) showTargetDialog = true }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Цель Апгрейда",
                                color = Text60,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Выбрать",
                                tint = Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        if (isWatchMode) {
                            val tgtW = targetWatchSelected
                            if (tgtW != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(text = tgtW.emoji, fontSize = 24.sp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tgtW.name,
                                            color = Text100,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = String.format("%,d $", tgtW.price).replace(',', ' '),
                                            color = MoneyGreen,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "Выбрать часы-цель",
                                    color = Text85,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        } else {
                            val tgtC = targetSelected
                            if (tgtC != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CarBrandLogo(
                                        carKey = tgtC.key,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tgtC.name,
                                            color = Text100,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = String.format("%,d $", tgtC.basePrice).replace(',', ' '),
                                            color = MoneyGreen,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "Выбрать цель",
                                    color = Text85,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Listing Source Choices
        item {
            Text(
                text = if (isWatchMode) "Шаг 1: Выберите часы для ставки:" else "Шаг 1: Выберите предмет для ставки:",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (isWatchMode) {
            if (sortedOwnedWatches.isEmpty()) {
                item {
                    Text(
                        text = "У вас пока нет часов для улучшения. Купите любые часы во вкладке «Роскошь» в Магазине!",
                        color = TextMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                items(sortedOwnedWatches, key = { "watch_src_${it.key}" }) { watch ->
                    val isSel = sourceWatchSelected?.key == watch.key
                    AppleGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (isSel) GoldAccent else Color.White.copy(alpha = 0.10f)),
                        contentPadding = PaddingValues(12.dp),
                        onClick = {
                            if (!isSpinning) {
                                viewModel.selectedSourceWatch.value = watch
                                if ((targetWatchSelected?.price ?: 0L) <= watch.price) {
                                    viewModel.selectedTargetWatch.value = null
                                }
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(text = watch.emoji, fontSize = 22.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = watch.name,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "+${(watch.multiplierBonus * 100).toInt()}% к доходу",
                                        color = NeonGreen,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Text(
                                text = String.format("%,d $", watch.price).replace(',', ' '),
                                color = GoldAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Listing Target Watch Choices
            val srcWatch = sourceWatchSelected
            if (srcWatch != null) {
                val validWatchTargets = com.example.ui.availableWatches
                    .filter { it.price > srcWatch.price && !ownedWatchKeys.contains(it.key) }
                    .sortedBy { it.price }

                item {
                    Text(
                        text = "Шаг 2: Выберите часы-цель (дороже ${srcWatch.name}):",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (validWatchTargets.isEmpty()) {
                    item {
                        Text(
                            text = "Все более дорогие часы уже в вашей коллекции!",
                            color = TextMuted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    items(validWatchTargets, key = { "watch_tgt_${it.key}" }) { target ->
                        val isSel = targetWatchSelected?.key == target.key
                        AppleGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (isSel) NeonGreen else Color.White.copy(alpha = 0.10f)),
                            contentPadding = PaddingValues(12.dp),
                            onClick = { if (!isSpinning) viewModel.selectedTargetWatch.value = target }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(text = target.emoji, fontSize = 22.sp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = target.name,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "+${(target.multiplierBonus * 100).toInt()}% к доходу",
                                            color = SkyBlue,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(
                                    text = String.format("%,d $", target.price).replace(',', ' '),
                                    color = NeonGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (ownedCars.isEmpty()) {
                item {
                    Text(
                        text = "У вас нет доступных машин для улучшения.",
                        color = TextMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                items(sortedOwnedCars, key = { it.id }) { car ->
                    val model = GameData.cars.find { it.key == car.carKey }
                    if (model != null) {
                        val isSel = sourceSelected?.id == car.id && !car.isFavorite
                        val isFav = car.isFavorite
                        val (displayCarName, _) = com.example.utils.EpochSkinMapper.getItemDisplay(
                            epochKey = activeEpoch.key,
                            baseItemKey = model.key,
                            defaultName = model.name,
                            defaultEmoji = model.emoji
                        )
                        AppleGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { alpha = if (isFav) 0.68f else 1f },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isFav -> GoldAccent.copy(alpha = 0.42f)
                                    isSel -> GoldAccent
                                    else -> Color.White.copy(alpha = 0.10f)
                                }
                            ),
                            contentPadding = PaddingValues(12.dp),
                            onClick = {
                                if (isFav) {
                                    Toast.makeText(
                                        context,
                                        "Машина в избранном! Снимите защиту в гараже.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    viewModel.selectedSourceCar.value = car
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CarBrandLogo(carKey = model.key, modifier = Modifier.size(26.dp))
                                    Text(
                                        text = displayCarName,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isFav) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(GoldAccent.copy(alpha = 0.16f))
                                            .border(0.8.dp, GoldAccent.copy(alpha = 0.45f), CircleShape)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Защищено в избранном",
                                            tint = GoldAccent,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "Избранное",
                                            color = GoldAccent,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                } else {
                                    Text(
                                        text = String.format("%,d $", model.basePrice).replace(',', ' '),
                                        color = GoldAccent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Listing Target Choices (Only show cars that are MORE expensive than source selected!)
            val srcCar = sourceSelected
            if (srcCar != null) {
                val srcModel = GameData.cars.find { it.key == srcCar.carKey }
                val sourcePrice = srcModel?.basePrice ?: 0L

                item {
                    Text(
                        text = "Шаг 2: Выберите цель (дороже ${srcModel?.name}):",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val validTargets = GameData.cars.filter { it.basePrice > sourcePrice }.sortedBy { it.basePrice }
                items(validTargets, key = { it.key }) { target ->
                    val isSel = targetSelected?.key == target.key
                    AppleGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSel) NeonGreen else Color.White.copy(alpha = 0.10f)
                        ),
                        contentPadding = PaddingValues(12.dp),
                        onClick = { viewModel.selectedTargetCar.value = target }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CarBrandLogo(carKey = target.key, modifier = Modifier.size(26.dp))
                                Text(
                                    text = target.name,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = String.format("%,d $", target.basePrice).replace(',', ' '),
                                color = NeonGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }

    // --- Upgrader Car Win/Lose popup ---
    val resultEntry = showResultDialog
    if (resultEntry != null) {
        val (won, car) = resultEntry
        GlassDialog(
            onDismissRequest = { showResultDialog = null },
            type = if (won) GlassDialogType.SUCCESS else GlassDialogType.FAILURE,
            title = if (won) "АПГРЕЙД УСПЕШЕН!" else "К СОЖАЛЕНИЮ, ПРОВАЛ",
            text = if (won) {
                "Поздравляем! Ваше имущество было успешно прокачано до:\n${car.name} (${car.rarity.displayName})"
            } else {
                "Ваша ставка сгорела. Ваше транспортное средство безвозвратно удалено из инвентаря."
            },
            confirmButton = {
                ApplePrimaryButton(
                    text = "Продолжить",
                    onClick = { showResultDialog = null },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    // --- Upgrader Watch Win/Lose popup ---
    val watchResultEntry = showWatchResultDialog
    if (watchResultEntry != null) {
        val (won, watch) = watchResultEntry
        GlassDialog(
            onDismissRequest = { showWatchResultDialog = null },
            type = if (won) GlassDialogType.SUCCESS else GlassDialogType.FAILURE,
            title = if (won) "ЧАСЫ УЛУЧШЕНЫ!" else "К СОЖАЛЕНИЮ, ПРОВАЛ",
            text = if (won) {
                "Поздравляем! Вы получили:\n${watch.emoji} ${watch.name}\nБонус: +${(watch.multiplierBonus * 100).toInt()}% к доходам!"
            } else {
                "Ставка сгорела. Исходные часы безвозвратно удалены из вашей коллекции."
            },
            confirmButton = {
                ApplePrimaryButton(
                    text = "Продолжить",
                    onClick = { showWatchResultDialog = null },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    if (showSourceDialog) {
        GlassDialog(
            onDismissRequest = { showSourceDialog = false },
            title = if (isWatchMode) "Выберите часы для ставки" else "Выберите машину для ставки",
            confirmButton = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    AppleSecondaryButton(
                        text = "Закрыть",
                        onClick = { showSourceDialog = false },
                        modifier = Modifier.widthIn(min = 140.dp)
                    )
                }
            }
        ) {
            if (isWatchMode) {
                if (sortedOwnedWatches.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "У вас пока нет часов. Купите их во вкладке «Роскошь» в Магазине!",
                            color = TextMuted,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val srcWatchListState = rememberLazyListState()
                    LazyColumn(
                        state = srcWatchListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                            .verticalScrollEdgeFade(srcWatchListState, topFade = 18.dp, bottomFade = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(sortedOwnedWatches, key = { it.key }) { watch ->
                            val isSel = sourceWatchSelected?.key == watch.key
                            GlassListRow(
                                isSelected = isSel,
                                onClick = {
                                    viewModel.selectedSourceWatch.value = watch
                                    if ((targetWatchSelected?.price ?: 0L) <= watch.price) {
                                        viewModel.selectedTargetWatch.value = null
                                    }
                                    showSourceDialog = false
                                },
                                icon = { Text(text = watch.emoji, fontSize = 24.sp) },
                                title = watch.name,
                                subtitle = String.format("Цена: %,d $ • +%d%%", watch.price, (watch.multiplierBonus * 100).toInt()).replace(',', ' ')
                            )
                        }
                    }
                }
            } else {
                if (ownedCars.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "У вас нет доступных машин для улучшения. Купите машину в магазине!",
                            color = TextMuted,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val srcListState = rememberLazyListState()
                    LazyColumn(
                        state = srcListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                            .verticalScrollEdgeFade(srcListState, topFade = 18.dp, bottomFade = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(sortedOwnedCars, key = { it.id }) { car ->
                            val model = GameData.cars.find { it.key == car.carKey }
                            if (model != null) {
                                val isSel = sourceSelected?.id == car.id && !car.isFavorite
                                val isFav = car.isFavorite
                                val (displayCarName, _) = com.example.utils.EpochSkinMapper.getItemDisplay(
                                    epochKey = activeEpoch.key,
                                    baseItemKey = model.key,
                                    defaultName = model.name,
                                    defaultEmoji = model.emoji
                                )
                                GlassListRow(
                                    modifier = Modifier.graphicsLayer { alpha = if (isFav) 0.68f else 1f },
                                    isSelected = isSel,
                                    onClick = {
                                        if (isFav) {
                                            Toast.makeText(
                                                context,
                                                "Машина в избранном! Снимите защиту в гараже.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            viewModel.selectedSourceCar.value = car
                                            showSourceDialog = false
                                        }
                                    },
                                    icon = {
                                        CarBrandLogo(
                                            carKey = model.key,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    },
                                    title = displayCarName,
                                    subtitle = if (isFav) {
                                        String.format("Защищена • Цена: %,d $", model.basePrice).replace(',', ' ')
                                    } else {
                                        String.format("Цена: %,d $", model.basePrice).replace(',', ' ')
                                    },
                                    trailing = if (isFav) {
                                        {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(GoldAccent.copy(alpha = 0.16f))
                                                    .border(0.8.dp, GoldAccent.copy(alpha = 0.45f), CircleShape)
                                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Lock,
                                                    contentDescription = "В избранном",
                                                    tint = GoldAccent,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text(
                                                    text = "Защита",
                                                    color = GoldAccent,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTargetDialog) {
        GlassDialog(
            onDismissRequest = { showTargetDialog = false },
            title = if (isWatchMode) "Выберите часы-цель" else "Выберите цель улучшения",
            confirmButton = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    AppleSecondaryButton(
                        text = "Закрыть",
                        onClick = { showTargetDialog = false },
                        modifier = Modifier.widthIn(min = 140.dp)
                    )
                }
            }
        ) {
            if (isWatchMode) {
                val srcWatch = sourceWatchSelected
                if (srcWatch == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Сначала выберите ваши часы (Ваша Ставка).",
                            color = TextMuted,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val validWatchTargets = com.example.ui.availableWatches
                        .filter { it.price > srcWatch.price && !ownedWatchKeys.contains(it.key) }
                        .sortedBy { it.price }
                    if (validWatchTargets.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Все более дорогие часы уже есть в вашей коллекции!",
                                color = TextMuted,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        val tgtWatchListState = rememberLazyListState()
                        LazyColumn(
                            state = tgtWatchListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp)
                                .verticalScrollEdgeFade(tgtWatchListState, topFade = 18.dp, bottomFade = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(validWatchTargets, key = { it.key }) { target ->
                                val isSel = targetWatchSelected?.key == target.key
                                GlassListRow(
                                    isSelected = isSel,
                                    onClick = {
                                        viewModel.selectedTargetWatch.value = target
                                        showTargetDialog = false
                                    },
                                    icon = { Text(text = target.emoji, fontSize = 24.sp) },
                                    title = target.name,
                                    subtitle = String.format("Цена: %,d $ • +%d%%", target.price, (target.multiplierBonus * 100).toInt()).replace(',', ' ')
                                )
                            }
                        }
                    }
                }
            } else {
                val srcCar = sourceSelected
                if (srcCar == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Пожалуйста, сначала выберите вашу машину (Ваша Ставка).",
                            color = TextMuted,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val srcModel = GameData.cars.find { it.key == srcCar.carKey }
                    val sourcePrice = srcModel?.basePrice ?: 0L
                    val validTargets = GameData.cars.filter { it.basePrice > sourcePrice }.sortedBy { it.basePrice }

                    if (validTargets.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Вы выбрали самую дорогую машину! Нет доступных целей для улучшения.",
                                color = TextMuted,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        val tgtListState = rememberLazyListState()
                        LazyColumn(
                            state = tgtListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp)
                                .verticalScrollEdgeFade(tgtListState, topFade = 18.dp, bottomFade = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(validTargets, key = { it.key }) { target ->
                                val isSel = targetSelected?.key == target.key
                                val (displayCarName, _) = com.example.utils.EpochSkinMapper.getItemDisplay(
                                    epochKey = activeEpoch.key,
                                    baseItemKey = target.key,
                                    defaultName = target.name,
                                    defaultEmoji = target.emoji
                                )
                                GlassListRow(
                                    isSelected = isSel,
                                    onClick = {
                                        viewModel.selectedTargetCar.value = target
                                        showTargetDialog = false
                                    },
                                    icon = {
                                        CarBrandLogo(
                                            carKey = target.key,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    },
                                    title = displayCarName,
                                    subtitle = String.format("Цена: %,d $", target.basePrice).replace(',', ' ')
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ================== 2. CRASH SUB-TAB ==================
@Composable
fun CrashTab(viewModel: GameViewModel) {
    val status by viewModel.crashStatus.collectAsState()
    val multiplier by viewModel.crashMultiplier.collectAsState()
    val betAmount by viewModel.crashBetAmount.collectAsState()
    val winAmount by viewModel.crashWinAmount.collectAsState()
    val themeAccent = LocalThemeAccentColor.current

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var customBetInput by remember(betAmount) { mutableStateOf(betAmount.toString()) }

    var prevCrashStatus by remember { mutableStateOf(status) }
    LaunchedEffect(status) {
        if (prevCrashStatus == "RUNNING" && (status == "CRASHED" || status == "SUCCESS")) {
            delay(380L)
            listState.animateScrollToItem(0)
        }
        prevCrashStatus = status
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollEdgeFade(listState, topFade = 18.dp, bottomFade = 0.dp),
        contentPadding = PaddingValues(bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Multiplier Chart Board (Apple Liquid Glass card)
        item {
            AppleGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                shape = RoundedCornerShape(26.dp),
                borderBrush = AppleLiquidGlassBorder
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val multColor by animateColorAsState(
                        targetValue = if (status == "CRASHED") AlertRed else if (status == "RUNNING") NeonGreen else Color.White,
                        animationSpec = tween(220),
                        label = "crash_mult_color"
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = String.format("%.2f x", multiplier),
                            color = multColor,
                            fontSize = 46.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (status == "CRASHED") "ВЗРЫВ!" else if (status == "RUNNING") "ГРАФИК РАСТЕТ..." else "ОЖИДАНИЕ СТАВКИ",
                            color = Text60,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Bet Panel (Apple Liquid Glass card)
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                borderBrush = AppleLiquidGlassBorder
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Размер вашей ставки:",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    OutlinedTextField(
                        value = customBetInput,
                        enabled = status != "RUNNING",
                        onValueChange = {
                            val filtered = it.filter { c -> c.isDigit() }
                            customBetInput = filtered
                            viewModel.setCrashBet(filtered.toLongOrNull() ?: 0L)
                        },
                        placeholder = { Text("Введите ставку...", color = Text35, fontSize = 14.sp) },
                        suffix = { Text("$", color = MoneyGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = themeAccent.copy(alpha = 0.85f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            disabledBorderColor = Color.White.copy(alpha = 0.08f),
                            disabledTextColor = Text60,
                            focusedContainerColor = GlassNicheBackground,
                            unfocusedContainerColor = GlassNicheBackground,
                            disabledContainerColor = Color(0x28030814)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x2AFFFFFF))
                                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                                .liquidPress(
                                    onClick = {
                                        if (status != "RUNNING") {
                                            val curr = customBetInput.toLongOrNull() ?: 0L
                                            customBetInput = (curr * 2).toString()
                                            viewModel.setCrashBet(curr * 2)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("x2", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x2AFFFFFF))
                                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                                .liquidPress(
                                    onClick = {
                                        if (status != "RUNNING") {
                                            val curr = customBetInput.toLongOrNull() ?: 0L
                                            customBetInput = (curr / 2).coerceAtLeast(10L).toString()
                                            viewModel.setCrashBet((curr / 2).coerceAtLeast(10L))
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("1/2", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        // Play Controls (Apple Liquid Glass elevated action buttons)
        item {
            AnimatedContent(
                targetState = status == "RUNNING",
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.85f, stiffness = 320f)))
                        .togetherWith(fadeOut(tween(160)) + scaleOut(targetScale = 0.96f))
                },
                label = "crash_action_anim"
            ) { isRunning ->
                if (!isRunning) {
                    ApplePrimaryButton(
                        text = "ПОСТАВИТЬ СТАВКУ",
                        onClick = {
                            scope.launch { listState.animateScrollToItem(0) }
                            viewModel.startCrashGame(onError = { error ->
                                Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                            })
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    )
                } else {
                    val winEst = (betAmount * multiplier).toLong()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF34C759), Color(0xFF28A745))))
                            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .liquidPress(
                                onClick = { viewModel.cashoutCrash() },
                                shape = RoundedCornerShape(16.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ЗАБРАТЬ: $winEst $",
                            color = Color.Black,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
    }
}

// ================== 3. WHEEL OF FORTUNE SUB-TAB ==================
@Composable
fun WheelTab(viewModel: GameViewModel) {
    val status by viewModel.wheelStatus.collectAsState()
    val targetAngle by viewModel.wheelTargetAngle.collectAsState()
    val betColor by viewModel.wheelBetColor.collectAsState()
    val betAmount by viewModel.wheelBetAmount.collectAsState()
    val resultMsg by viewModel.wheelResultMessage.collectAsState()
    val themeAccent = LocalThemeAccentColor.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var prevWheelStatus by remember { mutableStateOf(status) }
    LaunchedEffect(status) {
        if (prevWheelStatus == "SPINNING" && (status == "WIN" || status == "LOSE")) {
            delay(420L)
            listState.animateScrollToItem(0)
        }
        prevWheelStatus = status
    }

    var localBetVal by remember(betAmount) { mutableStateOf(if (betAmount == 0L) "" else betAmount.toString()) }

    val spinningAngle by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = tween(durationMillis = 3000, easing = CubicBezierEasing(0.1f, 0.8f, 0.15f, 1.0f)),
        label = "spinAngle"
    )

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollEdgeFade(listState, topFade = 18.dp, bottomFade = 0.dp),
        contentPadding = PaddingValues(bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Visual wheel display card (Apple Liquid Glass)
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                borderBrush = AppleLiquidGlassBorder
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier.size(190.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .rotate(spinningAngle)
                        ) {
                            val center = Offset(size.width / 2, size.height / 2)
                            val radius = size.width / 2

                            // Red (47%)
                            drawArc(
                                color = AlertRed,
                                startAngle = 0f,
                                sweepAngle = 170f,
                                useCenter = true
                            )

                            // Black (47%)
                            drawArc(
                                color = Color(0xFF141824),
                                startAngle = 170f,
                                sweepAngle = 170f,
                                useCenter = true
                            )

                            // Gold (6%)
                            drawArc(
                                color = GoldAccent,
                                startAngle = 340f,
                                sweepAngle = 20f,
                                useCenter = true
                            )

                            // Outer liquid border line
                            drawCircle(
                                color = Color.White.copy(alpha = 0.6f),
                                radius = radius,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }

                        // Central pointer arrow at top pointing down
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = "Pointer",
                            tint = Color.White,
                            modifier = Modifier
                                .size(28.dp)
                                .align(Alignment.TopCenter)
                        )
                    }

                    AnimatedVisibility(
                        visible = resultMsg.isNotEmpty(),
                        enter = fadeIn(tween(260)) +
                            expandVertically(spring(dampingRatio = 0.84f, stiffness = 300f)) +
                            scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.84f, stiffness = 300f)),
                        exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
                    ) {
                        val msgColor by animateColorAsState(
                            targetValue = if (status == "WIN") NeonGreen else if (status == "LOSE") AlertRed else Color.White,
                            animationSpec = tween(220),
                            label = "wheel_msg_color"
                        )
                        Text(
                            text = resultMsg,
                            color = msgColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Color Betting choices (Liquid Glass selector pills)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    Triple("RED", "Красный (x2)", AlertRed),
                    Triple("BLACK", "Черный (x2)", Color(0xFF1E2234)),
                    Triple("GOLD", "Золото (x15)", GoldAccent)
                ).forEach { (col, title, colorBase) ->
                    val isSel = betColor == col
                    val pillShape = RoundedCornerShape(16.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(pillShape)
                            .background(
                                if (isSel) {
                                    Brush.verticalGradient(
                                        listOf(colorBase.copy(alpha = 0.85f), colorBase.copy(alpha = 0.60f))
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        listOf(colorBase.copy(alpha = 0.28f), colorBase.copy(alpha = 0.16f))
                                    )
                                }
                            )
                            .border(
                                width = if (isSel) 2.dp else 1.dp,
                                brush = if (isSel) Brush.verticalGradient(listOf(Color.White, colorBase)) else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.2f), Color.Transparent)),
                                shape = pillShape
                            )
                            .liquidPress(
                                onClick = {
                                    if (status != "SPINNING") {
                                        viewModel.setWheelColor(col)
                                    }
                                },
                                shape = pillShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            color = if (col == "GOLD" && isSel) Color.Black else Color.White,
                            fontSize = 11.sp,
                            fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Bet amount field (Apple frosted glass input card)
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                borderBrush = AppleLiquidGlassBorder
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Сумма ставки на сектор:",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    OutlinedTextField(
                        value = localBetVal,
                        enabled = status != "SPINNING",
                        onValueChange = {
                            val filtered = it.filter { c -> c.isDigit() }
                            localBetVal = filtered
                            viewModel.setWheelBet(filtered.toLongOrNull() ?: 0L)
                        },
                        placeholder = { Text("Введите ставку...", color = Text35, fontSize = 14.sp) },
                        suffix = { Text("$", color = MoneyGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldAccent.copy(alpha = 0.85f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            disabledBorderColor = Color.White.copy(alpha = 0.08f),
                            disabledTextColor = Text60,
                            focusedContainerColor = GlassNicheBackground,
                            unfocusedContainerColor = GlassNicheBackground,
                            disabledContainerColor = Color(0x28030814)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Spin Button: elevated comfortably above dock with contentPadding
        item {
            ApplePrimaryButton(
                text = if (status == "SPINNING") "ВРАЩЕНИЕ..." else "ВРАЩАТЬ КОЛЕСО",
                enabled = status != "SPINNING",
                onClick = {
                    scope.launch { listState.animateScrollToItem(0) }
                    viewModel.spinWheel(onError = { errorMsg ->
                        android.widget.Toast.makeText(context, errorMsg, android.widget.Toast.LENGTH_SHORT).show()
                    })
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            )
        }
    }
}

// ================== 4. CASES SUB-TAB ==================
@Composable
fun CasesTab(viewModel: GameViewModel) {
    val status by viewModel.caseStatus.collectAsState()
    val prize by viewModel.casePrizeCar.collectAsState()
    val itemsLine by viewModel.caseItems.collectAsState()
    val multiPrizes by viewModel.multiOpenPrizes.collectAsState()
    val lastCaseCost by viewModel.lastCaseTotalCost.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val selectedCounts = remember {
        mutableStateMapOf(
            "Бюджетный" to 1,
            "Дрифт & JDM" to 1,
            "Золотой" to 1,
            "Уличные Легенды" to 1,
            "Бизнес-Люкс" to 1,
            "Трек-Дэй & GT" to 1,
            "Гиперкары" to 1,
            "VIP Коллекция" to 1,
            "Миллиардер" to 1,
            "Олимп Империи" to 1
        )
    }
    var lastPrize by remember { mutableStateOf(prize) }
    var lastMultiPrizes by remember { mutableStateOf(multiPrizes) }
    var savedCaseCost by remember { mutableLongStateOf(0L) }
    LaunchedEffect(prize) {
        if (prize != null) lastPrize = prize
    }
    LaunchedEffect(multiPrizes) {
        if (multiPrizes.isNotEmpty()) lastMultiPrizes = multiPrizes
    }
    LaunchedEffect(lastCaseCost) {
        if (lastCaseCost > 0L) savedCaseCost = lastCaseCost
    }
    val isTabActive = LocalIsTabActive.current
    val casesScrollState = rememberScrollState()

    // Auto-scroll disabled for Cases tab per user preference (kept on all other casino modes)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollEdgeFade(casesScrollState, topFade = 18.dp, bottomFade = 0.dp)
            .verticalScroll(casesScrollState)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val themeAccent = LocalThemeAccentColor.current
        AnimatedContent(
            targetState = status,
            transitionSpec = {
                (fadeIn(tween(340, easing = FastOutSlowInEasing)) +
                    scaleIn(
                        initialScale = 0.94f,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 290f)
                    ))
                    .togetherWith(
                        fadeOut(tween(240, easing = FastOutSlowInEasing)) +
                            scaleOut(
                                targetScale = 0.96f,
                                animationSpec = tween(240, easing = FastOutSlowInEasing)
                            )
                    )
                    .using(SizeTransform(clip = false, sizeAnimationSpec = { _, _ ->
                        spring(dampingRatio = 0.88f, stiffness = 260f)
                    }))
            },
            label = "cases_status_transition"
        ) { targetStatus ->
            when {
                targetStatus == "IDLE" -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AppleGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            borderBrush = AppleLiquidGlassBorder
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "💎 МАГАЗИН КЕЙСОВ",
                                    color = AppleAccentBlueLight,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp
                                )
                                Text(
                                    text = "Открывайте кейсы с автомобилями! Поддерживается мульти-открытие до 10 штук за раз. Редкие машины увеличивают ценность вашего автопарка.",
                                    color = Text85,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        listOf(
                            Triple("Бюджетный", "Обычные, редкие и дрифт-кары для старта.", 15000L),
                            Triple("Дрифт & JDM", "Легенды уличных заездов, японские купе и трековые авто.", 55000L),
                            Triple("Золотой", "Премиум кроссоверы и спорткары высокой категории.", 120000L),
                            Triple("Уличные Легенды", "Заряженные седаны и редкие спорткары до 2 млн $.", 250000L),
                            Triple("Бизнес-Люкс", "Представительские седаны и суперкары топ-класса.", 500000L),
                            Triple("Трек-Дэй & GT", "Гоночные купе, трековые суперкары и болиды GT.", 1200000L),
                            Triple("Гиперкары", "Ультра-редкие болиды, концепт-кары и мегакары.", 2500000L),
                            Triple("VIP Коллекция", "Только элитные гиперкары и коллекционные жемчужины.", 8000000L),
                            Triple("Миллиардер", "Элитные гиперкары и люкс для магнатов до 220 млн $.", 35000000L),
                            Triple("Олимп Империи", "Вершина мирового автопрома и редкости до 850 млн $.", 120000000L)
                        ).forEach { (name, desc, price) ->
                            val currentCount = selectedCounts[name] ?: 1
                            val totalCasePrice = price * currentCount

                            AppleGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                borderBrush = AppleLiquidGlassBorder
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(text = name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                            Text(text = desc, color = Text60, fontSize = 12.sp, lineHeight = 16.sp)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(AppleAccentBlue.copy(alpha = 0.16f))
                                                .border(1.dp, AppleAccentBlue.copy(alpha = 0.40f), CircleShape)
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = String.format("%,d $/шт", price),
                                                color = AppleAccentBlueLight,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    // Full-width Liquid Glass segmented selector for 1x, 2x, 5x, 10x
                                    AppleGlassNiche(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        contentPadding = PaddingValues(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(1, 2, 5, 10).forEach { num ->
                                                val isSelected = currentCount == num
                                                CasinoGlassOptionChip(
                                                    title = "${num}x",
                                                    isSelected = isSelected,
                                                    accentColor = themeAccent,
                                                    modifier = Modifier.weight(1f),
                                                    onClick = { selectedCounts[name] = num }
                                                )
                                            }
                                        }
                                    }

                                    // Full-width crisp action button (never squished!)
                                    ApplePrimaryButton(
                                        text = if (currentCount == 1) {
                                            "Открыть кейс (${String.format("%,d", totalCasePrice)} $)"
                                        } else {
                                            "Открыть ${currentCount}x (${String.format("%,d", totalCasePrice)} $)"
                                        },
                                        onClick = {
                                            val count = selectedCounts[name] ?: 1
                                            if (count == 1) {
                                                viewModel.openCase(name, price) { err ->
                                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                }
                                            } else {
                                                viewModel.openMultipleCases(name, count, price) { err ->
                                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateContentSize(spring(dampingRatio = 0.80f, stiffness = 360f))
                                    )
                                }
                            }
                        }
                    }
                }

                targetStatus == "SPINNING" -> {
                    val sweepY = if (isTabActive) {
                        val infiniteTransition = rememberInfiniteTransition(label = "case_scan_single")
                        infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 180f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1200, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "case_sweep_single"
                        ).value
                    } else 90f

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp)
                    ) {
                        Text(
                            text = "⚡ СКАНИРОВАНИЕ КЕЙСА...",
                            color = AppleAccentBlueLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            textAlign = TextAlign.Center
                        )

                        AppleGlassCard(
                            modifier = Modifier.size(240.dp),
                            shape = RoundedCornerShape(28.dp),
                            borderBrush = Brush.verticalGradient(listOf(AppleAccentBlueLight, AppleAccentBlue.copy(alpha = 0.4f))),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Casino,
                                        contentDescription = null,
                                        tint = AppleAccentBlueLight,
                                        modifier = Modifier.size(74.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Импорт 1 кейса",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Дешифровка протокола...",
                                        color = Text60,
                                        fontSize = 11.sp
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .offset(y = (sweepY - 90).dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color.Transparent, MoneyGreen, Color.Transparent)
                                            )
                                        )
                                )
                            }
                        }

                        AppleSecondaryButton(
                            text = "⏩ Пропустить анимацию",
                            onClick = { viewModel.skipCaseAnimation() },
                            modifier = Modifier.fillMaxWidth(0.75f)
                        )
                    }
                }

                targetStatus == "REVEALED" && (prize ?: lastPrize) != null -> {
                    val revealedCar = prize ?: lastPrize ?: return@AnimatedContent
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "🎉 ПОЗДРАВЛЯЕМ!",
                            color = NeonGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Вы выиграли автомобиль из кейса!",
                            color = Text60,
                            fontSize = 14.sp
                        )

                        val rarityCol = Color(android.graphics.Color.parseColor(revealedCar.rarity.colorHex))
                        AppleGlassCard(
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .padding(vertical = 8.dp),
                            shape = RoundedCornerShape(26.dp),
                            borderBrush = Brush.linearGradient(
                                listOf(rarityCol, Color.White.copy(alpha = 0.5f))
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x28FFFFFF))
                                        .border(1.5.dp, rarityCol, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DirectionsCar,
                                        contentDescription = "Car",
                                        tint = rarityCol,
                                        modifier = Modifier.size(46.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = revealedCar.name,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = "Редкость: ${revealedCar.rarity.displayName}",
                                    color = rarityCol,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "Стоимость авто: ${String.format("%,d", revealedCar.basePrice)} $",
                                    color = MoneyGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )

                                val spent = if (lastCaseCost > 0L) lastCaseCost else savedCaseCost
                                if (spent > 0L) {
                                    val profit = revealedCar.basePrice - spent
                                    val isProfit = profit >= 0L
                                    val ratio = revealedCar.basePrice.toDouble() / spent.toDouble()
                                    val accentCol = if (isProfit) MoneyGreen else AlertRed
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .infoHint(
                                                title = if (isProfit) "Окуп с кейса" else "Результат открытия",
                                                category = "Аналитика кейса",
                                                description = "Показывает разницу между ценой выпавшего автомобиля и стоимостью кейса. Множитель (x) показывает, во сколько раз дроп окупил траты.",
                                                icon = Icons.Filled.Assessment,
                                                accentColor = accentCol,
                                                metrics = listOf(
                                                    InfoHintMetric("Потрачено", "${String.format("%,d", spent)} $", Text85),
                                                    InfoHintMetric("Множитель", "x${String.format("%.2f", ratio)}", accentCol)
                                                ),
                                                shape = RoundedCornerShape(14.dp),
                                                enforceMinTouchTarget = false
                                            )
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(accentCol.copy(alpha = 0.12f))
                                            .border(0.8.dp, accentCol.copy(alpha = 0.38f), RoundedCornerShape(14.dp))
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "Потрачено: ${String.format("%,d", spent)} $",
                                            color = Text60,
                                            fontSize = 11.5.sp
                                        )
                                        Text(
                                            text = if (isProfit) {
                                                "Окуп: +${String.format("%,d", profit)} $ (x${String.format("%.2f", ratio)})"
                                            } else {
                                                "Убыток: ${String.format("%,d", profit)} $ (x${String.format("%.2f", ratio)})"
                                            },
                                            color = accentCol,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        ApplePrimaryButton(
                            text = "Забрать авто в гараж",
                            onClick = { viewModel.resetCaseState() },
                            modifier = Modifier.fillMaxWidth(0.88f)
                        )
                    }
                }

                targetStatus == "MULTI_OPEN_SPINNING" -> {
                    val displayedMultiCount = if (multiPrizes.isNotEmpty()) multiPrizes.size else lastMultiPrizes.size
                    val sweepY = if (isTabActive) {
                        val infiniteTransition = rememberInfiniteTransition(label = "case_scan_multi")
                        infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 180f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1200, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "case_sweep_multi"
                        ).value
                    } else 90f

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp)
                    ) {
                        Text(
                            text = "⚡ МУЛЬТИ-СКАНИРОВАНИЕ КЕЙСОВ...",
                            color = AppleAccentBlueLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            textAlign = TextAlign.Center
                        )

                        AppleGlassCard(
                            modifier = Modifier.size(240.dp),
                            shape = RoundedCornerShape(28.dp),
                            borderBrush = Brush.verticalGradient(listOf(AppleAccentBlueLight, AppleAccentBlue.copy(alpha = 0.4f))),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Casino,
                                        contentDescription = null,
                                        tint = AppleAccentBlueLight,
                                        modifier = Modifier.size(74.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Импорт $displayedMultiCount кейсов",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Дешифровка протокола...",
                                        color = Text60,
                                        fontSize = 11.sp
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .offset(y = (sweepY - 90).dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color.Transparent, MoneyGreen, Color.Transparent)
                                            )
                                        )
                                )
                            }
                        }

                        AppleSecondaryButton(
                            text = "⏩ Пропустить анимацию",
                            onClick = { viewModel.skipCaseAnimation() },
                            modifier = Modifier.fillMaxWidth(0.75f)
                        )
                    }
                }

                targetStatus == "MULTI_OPEN_REVEALED" -> {
                    val displayedPrizes = if (multiPrizes.isNotEmpty()) multiPrizes else lastMultiPrizes
                    val totalValue = displayedPrizes.sumOf { it.basePrice }
                    val spent = if (lastCaseCost > 0L) lastCaseCost else savedCaseCost
                    val profit = totalValue - spent
                    val isProfit = profit >= 0L
                    val summaryAccent = if (isProfit) MoneyGreen else AlertRed

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "🎉 КЕЙСЫ ОТКРЫТЫ!",
                            color = NeonGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Вы выиграли ${displayedPrizes.size} автомобилей!",
                            color = Text60,
                            fontSize = 14.sp
                        )

                        // Total value & Profit ("Окуп") summary card
                        AppleGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .infoHint(
                                    title = "Итоговый окуп серии",
                                    category = "Аналитика кейсов",
                                    description = "Сравнивает общую стоимость всех выпавших автомобилей с суммой, потраченной на открытие серии кейсов. Если множитель выше x1.00 — вы в плюсе!",
                                    icon = Icons.Filled.Assessment,
                                    accentColor = summaryAccent,
                                    metrics = buildList {
                                        add(InfoHintMetric("Стоимость авто", "${String.format("%,d", totalValue)} $", MoneyGreen))
                                        if (spent > 0L) {
                                            add(InfoHintMetric("Потрачено", "${String.format("%,d", spent)} $", Text85))
                                            add(InfoHintMetric("Окуп", "x${String.format("%.2f", totalValue.toDouble() / spent.toDouble())}", summaryAccent))
                                        }
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                    enforceMinTouchTarget = false
                                ),
                            shape = RoundedCornerShape(20.dp),
                            borderBrush = Brush.linearGradient(
                                listOf(summaryAccent.copy(alpha = 0.65f), Color.White.copy(alpha = 0.25f))
                            ),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Всего авто стоят:", color = Text85, fontSize = 12.5.sp)
                                    Text(
                                        text = "${String.format("%,d", totalValue)} $",
                                        color = MoneyGreen,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                }
                                if (spent > 0L) {
                                    val ratio = totalValue.toDouble() / spent.toDouble()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Потрачено на кейсы:", color = Text60, fontSize = 12.sp)
                                        Text(
                                            text = "${String.format("%,d", spent)} $",
                                            color = Text85,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                    HorizontalDivider(color = White08, thickness = 0.5.dp)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isProfit) "Окуп с кейсов:" else "Итог (убыток):",
                                            color = summaryAccent,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "${if (isProfit) "+" else ""}${String.format("%,d", profit)} $ (x${String.format("%.2f", ratio)})",
                                            color = summaryAccent,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp
                                        )
                                    }
                                }
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            displayedPrizes.chunked(2).forEach { rowList ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    rowList.forEach { car ->
                                        val rarityCol = Color(android.graphics.Color.parseColor(car.rarity.colorHex))
                                        AppleGlassCard(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(18.dp),
                                            borderBrush = Brush.linearGradient(
                                                listOf(rarityCol, Color.White.copy(alpha = 0.35f))
                                            ),
                                            contentPadding = PaddingValues(12.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DirectionsCar,
                                                    contentDescription = null,
                                                    tint = rarityCol,
                                                    modifier = Modifier.size(32.dp)
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = car.name,
                                                    color = Color.White,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = car.rarity.displayName,
                                                    color = rarityCol,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${String.format("%,d", car.basePrice)} $",
                                                    color = MoneyGreen,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                    if (rowList.size < 2) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        ApplePrimaryButton(
                            text = "Забрать все авто в гараж",
                            onClick = { viewModel.resetCaseState() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(150.dp))
    }
}

@Composable
fun MinesTab(viewModel: GameViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val betAmount by viewModel.minesBetAmount.collectAsState()
    val mineCount by viewModel.minesMineCount.collectAsState()
    val status by viewModel.minesStatus.collectAsState()
    val board by viewModel.minesBoard.collectAsState()
    val revealed by viewModel.minesRevealed.collectAsState()
    val explodedCell by viewModel.minesExplodedCell.collectAsState()

    val userState by viewModel.userState.collectAsState()

    val currentMultiplier = viewModel.calculateMinesMultiplier(mineCount, revealed.size)
    val nextMultiplier = viewModel.calculateMinesMultiplier(mineCount, revealed.size + 1)
    val possiblePayout = (betAmount * currentMultiplier).toLong()
    val listState = rememberLazyListState()

    var prevMinesStatus by remember { mutableStateOf(status) }
    LaunchedEffect(status) {
        if (prevMinesStatus == "PLAYING" && (status == "LOST" || status == "SUCCESS")) {
            delay(420L)
            listState.animateScrollToItem(0)
        }
        prevMinesStatus = status
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollEdgeFade(listState, topFade = 18.dp, bottomFade = 0.dp),
        contentPadding = PaddingValues(bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Core Control & Info Card
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                borderBrush = AppleLiquidGlassBorder
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "💣 МИНЁР (MINES)",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "Открывайте безопасные ячейки и увеличивайте множитель. Избегайте скрытых мин! Вы можете забрать выигрыш в любой момент.",
                        color = Text60,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    HorizontalDivider(color = White08, thickness = 0.5.dp)

                    // Bet Selection (full-width input + glass presets row)
                    CasinoBetInputSection(
                        label = "Ставка ($):",
                        valueText = if (betAmount == 0L) "" else betAmount.toString(),
                        onValueChange = { str ->
                            viewModel.setMinesBet(str.toLongOrNull() ?: 0L)
                        },
                        presets = listOf(
                            "+100" to 100L,
                            "+500" to 500L,
                            "+1000" to 1000L,
                            "+5000" to 5000L
                        ),
                        onPresetSelect = { preset -> viewModel.setMinesBet(preset) },
                        enabled = status == "IDLE",
                        balance = userState.balance
                    )

                    // Mine Count Selection inside frosted glass niche
                    Text(text = "Количество мин: $mineCount", color = TextLight, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    AppleGlassNiche(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppleGlassPill(
                                onClick = { if (status == "IDLE" && mineCount > 1) viewModel.setMinesCount(mineCount - 1) },
                                backgroundColor = Color(0x1EFFFFFF)
                            ) {
                                Icon(
                                    Icons.Default.Remove,
                                    contentDescription = "Меньше мин",
                                    tint = if (status == "IDLE" && mineCount > 1) Color.White else Text35,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Slider(
                                value = mineCount.toFloat(),
                                onValueChange = { viewModel.setMinesCount(it.toInt()) },
                                valueRange = 1f..24f,
                                steps = 22,
                                enabled = status == "IDLE",
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = AppleAccentBlueLight,
                                    inactiveTrackColor = White08
                                ),
                                modifier = Modifier.weight(1f)
                            )

                            AppleGlassPill(
                                onClick = { if (status == "IDLE" && mineCount < 24) viewModel.setMinesCount(mineCount + 1) },
                                backgroundColor = Color(0x1EFFFFFF)
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Больше мин",
                                    tint = if (status == "IDLE" && mineCount < 24) Color.White else Text35,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    AnimatedContent(
                        targetState = status,
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f)))
                                .togetherWith(fadeOut(tween(160)) + scaleOut(targetScale = 0.96f))
                        },
                        label = "mines_action_anim"
                    ) { curStatus ->
                        if (curStatus == "IDLE") {
                            ApplePrimaryButton(
                                text = "НАЧАТЬ ИГРУ",
                                onClick = {
                                    viewModel.startMinesGame { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else if (curStatus == "PLAYING") {
                            AppleGlassButton(
                                text = "ЗАБРАТЬ ${String.format("%,d", possiblePayout)} $",
                                onClick = { viewModel.cashoutMines() },
                                enabled = revealed.isNotEmpty(),
                                variant = AppleButtonVariant.Success,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            AppleSecondaryButton(
                                text = "СЫГРАТЬ ЕЩЕ",
                                onClick = { viewModel.resetMinesGame() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // Live stats during active round
        item {
            AnimatedVisibility(
                visible = status == "PLAYING",
                enter = fadeIn(tween(240)) + expandVertically(spring(dampingRatio = 0.85f, stiffness = 300f)),
                exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
            ) {
                AppleGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    borderBrush = AppleLiquidGlassBorder
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Текущий множитель", color = Text60, fontSize = 11.sp)
                            Text(
                                text = String.format("%.2f x", currentMultiplier),
                                color = NeonGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text("Следующий шаг", color = Text60, fontSize = 11.sp)
                            Text(
                                text = String.format("%.2f x", nextMultiplier),
                                color = AppleAccentBlueLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                        }
                    }
                }
            }
        }

        // 5x5 Mines Frosted Liquid Glass Grid
        item {
            AppleGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                shape = RoundedCornerShape(24.dp),
                borderBrush = AppleLiquidGlassBorder,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (row in 0 until 5) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            for (col in 0 until 5) {
                                val cellIdx = row * 5 + col
                                val isRevealed = revealed.contains(cellIdx)
                                val isMine = board.getOrNull(cellIdx) ?: false
                                val isExploded = explodedCell == cellIdx
                                val animatedCellBg by animateColorAsState(
                                    targetValue = when {
                                        isExploded -> AlertRed.copy(alpha = 0.72f)
                                        isRevealed -> NeonGreen.copy(alpha = 0.22f)
                                        status != "PLAYING" && isMine -> AlertRed.copy(alpha = 0.22f)
                                        status == "PLAYING" -> Color(0x20FFFFFF)
                                        else -> GlassNicheBackground
                                    },
                                    animationSpec = tween(220),
                                    label = "mines_cell_bg_$cellIdx"
                                )

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(animatedCellBg)
                                        .border(
                                            width = 1.dp,
                                            brush = when {
                                                isExploded -> SolidColor(AlertRed)
                                                isRevealed -> SolidColor(NeonGreen.copy(alpha = 0.85f))
                                                status != "PLAYING" && isMine -> SolidColor(AlertRed.copy(alpha = 0.65f))
                                                status == "PLAYING" -> AppleLiquidGlassBorder
                                                else -> AppleLiquidGlassBorderSubtle
                                            },
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .drawBehind {
                                            if (!isExploded && !isRevealed && status == "PLAYING") {
                                                drawLine(
                                                    color = Color.White.copy(alpha = 0.25f),
                                                    start = Offset(0f, 1f),
                                                    end = Offset(size.width, 1f),
                                                    strokeWidth = 1f
                                                )
                                            }
                                        }
                                        .liquidPress(
                                            onClick = {
                                                if (status == "PLAYING") {
                                                    viewModel.revealMinesCell(cellIdx) { _, _ -> }
                                                }
                                            },
                                            enabled = status == "PLAYING",
                                            shape = RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        isExploded -> {
                                            Icon(
                                                imageVector = Icons.Default.Warning,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                        isRevealed -> {
                                            Icon(
                                                imageVector = Icons.Default.Done,
                                                contentDescription = null,
                                                tint = NeonGreen,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        status != "PLAYING" && isMine -> {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = null,
                                                tint = AlertRed,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        else -> {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .background(
                                                        if (status == "PLAYING") AppleAccentBlueLight.copy(alpha = 0.65f) else White35.copy(alpha = 0.25f),
                                                        CircleShape
                                                    )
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
}

@Composable
fun TowerTab(viewModel: GameViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val betAmount by viewModel.towerBetAmount.collectAsState()
    val difficulty by viewModel.towerDifficulty.collectAsState()
    val status by viewModel.towerStatus.collectAsState()
    val floors by viewModel.towerFloors.collectAsState()
    val currentFloor by viewModel.towerCurrentFloor.collectAsState()
    val revealedCells by viewModel.towerRevealedCells.collectAsState()

    val userState by viewModel.userState.collectAsState()

    val currentMultiplier = com.example.utils.CasinoEngine.calculateTowerMultiplier(difficulty, currentFloor)
    val nextFloorMultiplier = com.example.utils.CasinoEngine.calculateTowerFloorMultiplier(difficulty)
    val nextMultiplier = currentMultiplier * nextFloorMultiplier
    val possiblePayout = (betAmount * currentMultiplier).toLong()
    val nextPayout = (betAmount * nextMultiplier).toLong()

    val themeAccent = LocalThemeAccentColor.current
    val listState = rememberLazyListState()

    var prevTowerStatus by remember { mutableStateOf(status) }
    LaunchedEffect(status) {
        if (prevTowerStatus == "PLAYING" && (status == "LOST" || status == "SUCCESS")) {
            delay(420L)
            listState.animateScrollToItem(0)
        }
        prevTowerStatus = status
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollEdgeFade(listState, topFade = 18.dp, bottomFade = 0.dp),
        contentPadding = PaddingValues(bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                borderBrush = AppleLiquidGlassBorder
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "🏰 БАШНЯ (TOWER)",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "Поднимайтесь по этажам башни, выбирая безопасные ячейки. Избегайте скрытых ловушек! Множитель накапливается с каждым шагом.",
                        color = Text60,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    HorizontalDivider(color = White08, thickness = 0.5.dp)

                    // Bet Selection (full-width input + glass presets row)
                    CasinoBetInputSection(
                        label = "Ставка ($):",
                        valueText = if (betAmount == 0L) "" else betAmount.toString(),
                        onValueChange = { str ->
                            viewModel.setTowerBet(str.toLongOrNull() ?: 0L)
                        },
                        presets = listOf(
                            "+100" to 100L,
                            "+500" to 500L,
                            "+1000" to 1000L,
                            "+5000" to 5000L
                        ),
                        onPresetSelect = { preset -> viewModel.setTowerBet(preset) },
                        enabled = status == "IDLE",
                        balance = userState.balance
                    )

                    // Difficulty Selector (2-line clean glass chips, zero clipping)
                    Text(text = "Сложность (ячеек на этаж):", color = TextLight, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple(2, "Легко", "1 из 2"),
                            Triple(3, "Средне", "2 из 3"),
                            Triple(4, "Сложно", "3 из 4")
                        ).forEach { (cellsCount, label, subLabel) ->
                            CasinoGlassOptionChip(
                                title = label,
                                subtitle = subLabel,
                                isSelected = difficulty == cellsCount,
                                enabled = status == "IDLE",
                                accentColor = themeAccent,
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.setTowerDifficulty(cellsCount) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    AnimatedContent(
                        targetState = status,
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f)))
                                .togetherWith(fadeOut(tween(160)) + scaleOut(targetScale = 0.96f))
                        },
                        label = "tower_action_anim"
                    ) { curStatus ->
                        if (curStatus == "IDLE") {
                            ApplePrimaryButton(
                                text = "НАЧАТЬ ИГРУ",
                                onClick = {
                                    viewModel.startTowerGame { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else if (curStatus == "PLAYING") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppleGlassButton(
                                    text = if (currentFloor > 0) "ЗАБРАТЬ $possiblePayout $" else "ЗАБРАТЬ",
                                    onClick = { viewModel.cashoutTower() },
                                    enabled = currentFloor > 0,
                                    variant = AppleButtonVariant.Success,
                                    modifier = Modifier.weight(1f)
                                )
                                AppleGlassButton(
                                    text = "СБРОС",
                                    onClick = { viewModel.resetTowerGame() },
                                    variant = AppleButtonVariant.Destructive,
                                    modifier = Modifier.weight(0.5f)
                                )
                            }
                        } else {
                            ApplePrimaryButton(
                                text = if (curStatus == "SUCCESS") "ПОБЕДА! СЛЕДУЮЩИЙ РАУНД" else "ПРОИГРЫШ. СЫГРАТЬ СНОВА",
                                onClick = { viewModel.resetTowerGame() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // Active stats or Multiplier view
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                borderBrush = AppleLiquidGlassBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Текущий множитель:", color = Text60, fontSize = 11.sp)
                        Text(
                            text = String.format("%.2fx", currentMultiplier),
                            color = if (currentFloor > 0) NeonGreen else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                    AnimatedVisibility(
                        visible = status == "PLAYING",
                        enter = fadeIn(tween(220)) + expandHorizontally(),
                        exit = fadeOut(tween(180)) + shrinkHorizontally()
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Следующий шаг:", color = Text60, fontSize = 11.sp)
                            Text(
                                text = String.format("%.2fx (+%s $)", nextMultiplier, nextPayout - possiblePayout),
                                color = AppleAccentBlueLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // Frosted Glass Tower
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                borderBrush = AppleLiquidGlassBorder
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "БАШНЯ",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )

                    for (floorIdx in 7 downTo 0) {
                        val isCurrentFloor = status == "PLAYING" && floorIdx == currentFloor
                        val isPassedFloor = floorIdx < currentFloor
                        val floorRevealedIdx = revealedCells[floorIdx]
                        val floorModel = floors.getOrNull(floorIdx)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        isCurrentFloor -> themeAccent.copy(alpha = 0.14f)
                                        isPassedFloor -> NeonGreen.copy(alpha = 0.06f)
                                        else -> GlassNicheBackground
                                    }
                                )
                                .border(
                                    width = 1.dp,
                                    color = when {
                                        isCurrentFloor -> themeAccent.copy(alpha = 0.55f)
                                        isPassedFloor -> NeonGreen.copy(alpha = 0.25f)
                                        else -> GlassNicheBorder
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.width(64.dp)) {
                                Text(
                                    text = "Этаж ${floorIdx + 1}",
                                    color = if (isCurrentFloor) AppleAccentBlueLight else if (isPassedFloor) NeonGreen else Text60,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = String.format("%.2fx", com.example.utils.CasinoEngine.calculateTowerMultiplier(difficulty, floorIdx + 1)),
                                    color = Text60,
                                    fontSize = 10.sp
                                )
                            }

                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                            ) {
                                val numCells = difficulty
                                for (cellIdx in 0 until numCells) {
                                    val isSelected = floorRevealedIdx == cellIdx
                                    val isSafe = floorModel?.cells?.getOrNull(cellIdx) ?: true

                                    val cellBg by animateColorAsState(
                                        targetValue = when {
                                            isSelected && isSafe -> NeonGreen.copy(alpha = 0.26f)
                                            isSelected && !isSafe -> AlertRed.copy(alpha = 0.38f)
                                            status != "PLAYING" && floorModel != null -> {
                                                if (!isSafe) AlertRed.copy(alpha = 0.18f)
                                                else Color.White.copy(alpha = 0.08f)
                                            }
                                            isCurrentFloor -> Color.White.copy(alpha = 0.18f)
                                            else -> Color.White.copy(alpha = 0.06f)
                                        },
                                        animationSpec = tween(220),
                                        label = "tower_cell_bg_${floorIdx}_$cellIdx"
                                    )

                                    val cellBorder by animateColorAsState(
                                        targetValue = when {
                                            isSelected && isSafe -> NeonGreen
                                            isSelected && !isSafe -> AlertRed
                                            isCurrentFloor -> Color.White.copy(alpha = 0.50f)
                                            else -> Color.White.copy(alpha = 0.08f)
                                        },
                                        animationSpec = tween(220),
                                        label = "tower_cell_border_${floorIdx}_$cellIdx"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .size(width = 50.dp, height = 36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(cellBg)
                                            .border(1.dp, cellBorder, RoundedCornerShape(10.dp))
                                            .liquidPress(
                                                onClick = {
                                                    if (isCurrentFloor) {
                                                        viewModel.playTowerStep(cellIdx) { _ -> }
                                                    }
                                                },
                                                enabled = isCurrentFloor,
                                                shape = RoundedCornerShape(10.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            isSelected && isSafe -> {
                                                Icon(
                                                    imageVector = Icons.Default.Done,
                                                    contentDescription = null,
                                                    tint = NeonGreen,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            isSelected && !isSafe -> {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = null,
                                                    tint = AlertRed,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            status != "PLAYING" && floorModel != null && !isSafe -> {
                                                Icon(
                                                    imageVector = Icons.Default.Warning,
                                                    contentDescription = null,
                                                    tint = AlertRed.copy(alpha = 0.55f),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            isCurrentFloor -> {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .background(AppleAccentBlueLight, CircleShape)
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
    }
}

@Composable
fun DiceTab(viewModel: GameViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val betAmount by viewModel.diceBetAmount.collectAsState()
    val target by viewModel.diceTarget.collectAsState()
    val isOver by viewModel.diceIsOver.collectAsState()
    val status by viewModel.diceStatus.collectAsState()
    val rollResult by viewModel.diceRollResult.collectAsState()
    val winAmount by viewModel.diceWinAmount.collectAsState()

    val autoActive by viewModel.diceAutoActive.collectAsState()
    val autoRoundsRemaining by viewModel.diceAutoRoundsRemaining.collectAsState()
    val autoIncreaseOnWin by viewModel.diceAutoIncreaseOnWin.collectAsState()
    val autoIncreaseOnLoss by viewModel.diceAutoIncreaseOnLoss.collectAsState()
    val autoRoundsTotal by viewModel.diceAutoRoundsTotal.collectAsState()

    val userState by viewModel.userState.collectAsState()

    val winChance = if (isOver) 100.0 - target else target
    val multiplier = (100.0 / winChance) * com.example.utils.CasinoEngine.HOUSE_EDGE
    val estimatedPayout = (betAmount * multiplier).toLong()

    val themeAccent = LocalThemeAccentColor.current
    val listState = rememberLazyListState()

    var prevDiceStatus by remember { mutableStateOf(status) }
    LaunchedEffect(status, autoActive) {
        if (!autoActive && prevDiceStatus == "ROLLING" && (status == "WIN" || status == "LOSE")) {
            delay(380L)
            listState.animateScrollToItem(0)
        }
        prevDiceStatus = status
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollEdgeFade(listState, topFade = 18.dp, bottomFade = 0.dp),
        contentPadding = PaddingValues(bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Core Dice Panel
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                borderBrush = AppleLiquidGlassBorder
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "🎲 КОСТИ (DICE)",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "Выберите диапазон чисел (Больше или Меньше порога) и бросьте кости. Чем ниже шанс, тем выше множитель выигрыша!",
                        color = Text60,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    HorizontalDivider(color = White08, thickness = 0.5.dp)

                    // Bet Amount Input + Glass Presets
                    CasinoBetInputSection(
                        label = "Ставка ($):",
                        valueText = if (betAmount == 0L) "" else betAmount.toString(),
                        onValueChange = { str ->
                            viewModel.setDiceBet(str.toLongOrNull() ?: 0L)
                        },
                        presets = listOf(
                            "+100" to 100L,
                            "+500" to 500L,
                            "+1000" to 1000L,
                            "+5000" to 5000L
                        ),
                        onPresetSelect = { preset -> viewModel.setDiceBet(preset) },
                        enabled = status != "ROLLING" && !autoActive,
                        balance = userState.balance
                    )

                    // Target / Threshold slider inside frosted niche
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Порог: ${String.format("%.1f", target)}",
                            color = TextLight,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isOver) "БОЛЬШЕ (OVER)" else "МЕНЬШЕ (UNDER)",
                            color = if (isOver) AppleAccentBlueLight else NeonGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    AppleGlassNiche(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Slider(
                            value = target.toFloat(),
                            onValueChange = { viewModel.setDiceTarget(it.toDouble()) },
                            valueRange = 2.0f..97.0f,
                            enabled = status != "ROLLING" && !autoActive,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = if (isOver) AppleAccentBlueLight else NeonGreen,
                                inactiveTrackColor = White08
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Liquid Glass direction pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CasinoGlassOptionChip(
                            title = "Больше [>]",
                            isSelected = isOver,
                            enabled = status != "ROLLING" && !autoActive,
                            accentColor = themeAccent,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.setDiceIsOver(true) }
                        )
                        CasinoGlassOptionChip(
                            title = "Меньше [<]",
                            isSelected = !isOver,
                            enabled = status != "ROLLING" && !autoActive,
                            accentColor = NeonGreen,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.setDiceIsOver(false) }
                        )
                    }

                    HorizontalDivider(color = White08, thickness = 0.5.dp)

                    // STATS CARDS: clean single-line formatting (zero "1,9000\nx" wrapping!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppleGlassNiche(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    "МНОЖИТЕЛЬ",
                                    color = Text60,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    String.format("%.2fx", multiplier),
                                    color = NeonGreen,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        AppleGlassNiche(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    "ШАНС",
                                    color = Text60,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    String.format("%.1f%%", winChance),
                                    color = AppleAccentBlueLight,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        AppleGlassNiche(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    "ВЫПЛАТА",
                                    color = Text60,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    "${String.format("%,d", estimatedPayout)} $",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (!autoActive) {
                        ApplePrimaryButton(
                            text = if (status == "ROLLING") "БРОСОК КОСТЕЙ..." else "БРОСИТЬ КОСТИ",
                            onClick = {
                                viewModel.rollDice(
                                    onError = { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    }
                                )
                            },
                            enabled = status != "ROLLING",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Live Roll Display Screen (Apple Glass Card)
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                borderBrush = when (status) {
                    "WIN" -> SolidColor(NeonGreen.copy(alpha = 0.55f))
                    "LOSE" -> SolidColor(AlertRed.copy(alpha = 0.55f))
                    "ROLLING" -> SolidColor(AppleAccentBlueLight.copy(alpha = 0.6f))
                    else -> AppleLiquidGlassBorder
                }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "РЕЗУЛЬТАТ БРОСКА",
                        color = Text60,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    val diceStatusColor by animateColorAsState(
                        targetValue = when (status) {
                            "WIN" -> NeonGreen
                            "LOSE" -> AlertRed
                            "ROLLING" -> AppleAccentBlueLight
                            else -> Color.White
                        },
                        animationSpec = tween(220),
                        label = "dice_status_color"
                    )

                    Text(
                        text = if (rollResult == null) "--.-" else String.format("%.2f", rollResult),
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Black,
                        color = diceStatusColor
                    )

                    AnimatedContent(
                        targetState = rollResult != null,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                        },
                        label = "dice_result_row_anim"
                    ) { hasResult ->
                        if (hasResult) {
                            val sign = if (isOver) ">=" else "<="
                            val isWin = status == "WIN"
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Требовалось: $sign ${String.format("%.1f", target)}",
                                    color = Text60,
                                    fontSize = 12.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isWin) NeonGreen.copy(alpha = 0.18f) else AlertRed.copy(alpha = 0.18f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (isWin) "ВЫИГРЫШ!" else "ПРОИГРЫШ",
                                        color = if (isWin) NeonGreen else AlertRed,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            Text(
                                "Нажмите кнопку броска для старта",
                                color = Text60,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }
        }

        // AUTO PLAY PANEL (Frosted Liquid Glass)
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                borderBrush = AppleLiquidGlassBorder
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "🤖 НАСТРОЙКИ АВТОИГРЫ",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        AnimatedVisibility(
                            visible = autoActive,
                            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.9f),
                            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.9f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(AppleAccentBlue.copy(alpha = 0.22f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "АКТИВНО: $autoRoundsRemaining",
                                    color = AppleAccentBlueLight,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = White08, thickness = 0.5.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Количество раундов:", color = TextLight, fontSize = 12.sp)
                        Text("$autoRoundsTotal", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(5, 10, 25, 50, 100).forEach { rnd ->
                            CasinoGlassOptionChip(
                                title = "$rnd",
                                isSelected = autoRoundsTotal == rnd,
                                enabled = !autoActive && status != "ROLLING",
                                accentColor = themeAccent,
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.setDiceAutoRoundsTotal(rnd) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("При победе:", color = TextLight, fontSize = 11.sp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0f, 100f).forEach { pct ->
                                    CasinoGlassOptionChip(
                                        title = if (pct == 0f) "Сброс" else "+100%",
                                        isSelected = autoIncreaseOnWin == pct,
                                        enabled = !autoActive && status != "ROLLING",
                                        accentColor = NeonGreen,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.setDiceAutoIncreaseOnWin(pct) }
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("При проигрыше:", color = TextLight, fontSize = 11.sp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0f, 100f).forEach { pct ->
                                    CasinoGlassOptionChip(
                                        title = if (pct == 0f) "Сброс" else "+100%",
                                        isSelected = autoIncreaseOnLoss == pct,
                                        enabled = !autoActive && status != "ROLLING",
                                        accentColor = AlertRed,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.setDiceAutoIncreaseOnLoss(pct) }
                                    )
                                }
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = autoActive,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                        },
                        label = "dice_autoplay_btn_anim"
                    ) { isAuto ->
                        if (isAuto) {
                            AppleGlassButton(
                                text = "ОСТАНОВИТЬ АВТОИГРУ",
                                onClick = {
                                    viewModel.startDiceAutoPlay { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                variant = AppleButtonVariant.Destructive,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            ApplePrimaryButton(
                                text = "ЗАПУСТИТЬ АВТОИГРУ",
                                onClick = {
                                    viewModel.startDiceAutoPlay { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    }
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

@Composable
fun PlinkoTab(viewModel: GameViewModel) {
    val themePrimary = MaterialTheme.colorScheme.primary
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val betAmount by viewModel.plinkoBetAmount.collectAsState()
    val rows by viewModel.plinkoRows.collectAsState()
    val risk by viewModel.plinkoRisk.collectAsState()
    val status by viewModel.plinkoStatus.collectAsState()
    val ballX by viewModel.plinkoBallX.collectAsState()
    val ballY by viewModel.plinkoBallY.collectAsState()
    val lastPayout by viewModel.plinkoLastPayout.collectAsState()
    val lastMultiplier by viewModel.plinkoLastMultiplier.collectAsState()

    val userState by viewModel.userState.collectAsState()

    val multipliers = com.example.utils.CasinoEngine.getPlinkoMultipliers(rows, risk)
    val listState = rememberLazyListState()

    var prevPlinkoStatus by remember { mutableStateOf(status) }
    LaunchedEffect(status) {
        if (prevPlinkoStatus == "ANIMATING" && status == "FINISHED") {
            delay(450L)
            listState.animateScrollToItem(0)
        }
        prevPlinkoStatus = status
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollEdgeFade(listState, topFade = 18.dp, bottomFade = 0.dp),
        contentPadding = PaddingValues(bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Core Control Panel
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                borderBrush = AppleLiquidGlassBorder
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "🔮 ПЛИНКО (PLINKO)",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "Запустите шарик сверху треугольной доски. Шарик сталкивается с препятствиями и случайным образом скатывается в один из множителей внизу.",
                        color = Text60,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    HorizontalDivider(color = White08, thickness = 0.5.dp)

                    // Bet Selection (full-width input + glass presets row)
                    CasinoBetInputSection(
                        label = "Ставка ($):",
                        valueText = if (betAmount == 0L) "" else betAmount.toString(),
                        onValueChange = { str ->
                            viewModel.setPlinkoBet(str.toLongOrNull() ?: 0L)
                        },
                        presets = listOf(
                            "+100" to 100L,
                            "+500" to 500L,
                            "+1000" to 1000L,
                            "+5000" to 5000L
                        ),
                        onPresetSelect = { preset -> viewModel.setPlinkoBet(preset) },
                        enabled = status != "ANIMATING",
                        balance = userState.balance
                    )

                    // Rows selector (8, 12, 16) — single-line Liquid Glass chips
                    Text(text = "Количество рядов препятствий:", color = TextLight, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(8, 12, 16).forEach { rowOption ->
                            CasinoGlassOptionChip(
                                title = "$rowOption рядов",
                                isSelected = rows == rowOption,
                                enabled = status != "ANIMATING",
                                accentColor = themePrimary,
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.setPlinkoRows(rowOption) }
                            )
                        }
                    }

                    // Risk level selector — crisp single-line Liquid Glass chips (NO wrapping "Низки\nй"!)
                    Text(text = "Уровень риска:", color = TextLight, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("LOW", "Низкий", NeonGreen),
                            Triple("MEDIUM", "Средний", themePrimary),
                            Triple("HIGH", "Высокий", AlertRed)
                        ).forEach { (riskKey, label, riskAccent) ->
                            CasinoGlassOptionChip(
                                title = label,
                                isSelected = risk == riskKey,
                                enabled = status != "ANIMATING",
                                accentColor = riskAccent,
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.setPlinkoRisk(riskKey) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    ApplePrimaryButton(
                        text = if (status == "ANIMATING") "ШАРИК ЛЕТИТ..." else "ЗАПУСТИТЬ ШАРИК",
                        onClick = {
                            viewModel.dropPlinkoBall { err ->
                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = status != "ANIMATING",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Animated Frosted Board Card
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                borderBrush = AppleLiquidGlassBorder
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        "ИГРОВОЕ ПОЛЕ",
                        color = Text60,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .background(GlassNicheBackground, RoundedCornerShape(18.dp))
                            .border(1.dp, GlassNicheBorder, RoundedCornerShape(18.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height

                            val boardWidthFactor = 0.85f
                            val startY = 30.dp.toPx()
                            val endY = h - 10.dp.toPx()
                            val rowHeight = (endY - startY) / rows

                            // 1. Draw Pegs (三角 препятствий)
                            for (rowIdx in 1..rows) {
                                val currentY = startY + rowIdx * rowHeight
                                val numPegs = rowIdx + 2
                                val rowWidth = w * boardWidthFactor * (rowIdx.toFloat() / rows.toFloat())

                                for (pegIdx in 0 until numPegs) {
                                    val pegX = w / 2f + (pegIdx - (numPegs - 1) / 2f) * (rowWidth / numPegs)
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.5f),
                                        radius = 4.dp.toPx(),
                                        center = Offset(pegX, currentY)
                                    )
                                }
                            }

                            // 2. Draw Falling Ball
                            if (status == "ANIMATING") {
                                val ballRowIndex = (ballY * rows).toInt().coerceIn(0, rows)
                                val currentBallRowWidth = w * boardWidthFactor * (ballRowIndex.toFloat() / rows.toFloat())
                                val realBallX = w / 2f + ballX * w * boardWidthFactor
                                val realBallY = startY + ballY * (endY - startY)

                                // Ball outer glow
                                drawCircle(
                                    color = when (risk) {
                                        "LOW" -> NeonGreen.copy(alpha = 0.3f)
                                        "MEDIUM" -> themePrimary.copy(alpha = 0.3f)
                                        else -> AlertRed.copy(alpha = 0.3f)
                                    },
                                    radius = 12.dp.toPx(),
                                    center = Offset(realBallX, realBallY)
                                )

                                // Ball center core
                                drawCircle(
                                    color = when (risk) {
                                        "LOW" -> NeonGreen
                                        "MEDIUM" -> themePrimary
                                        else -> AlertRed
                                    },
                                    radius = 7.dp.toPx(),
                                    center = Offset(realBallX, realBallY)
                                )
                            }
                        }
                    }

                    // 3. Multiplier Buckets displayed horizontally
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        multipliers.forEachIndexed { idx, mult ->
                            val isLandingBucket = status == "FINISHED" && idx == ((ballX * rows + rows) / 2).toInt().coerceIn(0, rows)
                            
                            // Color scheme for Plinko buckets: warm on the edges (high mult), green/yellow in center (low mult)
                            val centerIndex = multipliers.size / 2
                            val distanceFromCenter = Math.abs(idx - centerIndex).toFloat() / centerIndex.toFloat()
                            val bucketBgColor = when {
                                isLandingBucket -> MaterialTheme.colorScheme.primary
                                distanceFromCenter < 0.3f -> Color.White.copy(alpha = 0.10f)
                                distanceFromCenter < 0.7f -> NeonGreen.copy(alpha = 0.2f)
                                else -> AlertRed.copy(alpha = 0.25f)
                            }
                            
                            val bucketBorderColor = when {
                                isLandingBucket -> Color.White
                                distanceFromCenter < 0.3f -> Color.White.copy(alpha = 0.16f)
                                distanceFromCenter < 0.7f -> NeonGreen.copy(alpha = 0.4f)
                                else -> AlertRed.copy(alpha = 0.5f)
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .background(bucketBgColor, RoundedCornerShape(4.dp))
                                    .border(
                                        width = if (isLandingBucket) 2.dp else 1.dp,
                                        color = bucketBorderColor,
                                        shape = RoundedCornerShape(4.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = String.format("%.1f", mult),
                                    color = if (isLandingBucket) Color.Black else Color.White,
                                    fontSize = if (rows == 16) 7.sp else if (rows == 12) 8.sp else 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Landing notification summary card (Apple Liquid Glass)
        item {
            AnimatedVisibility(
                visible = status == "FINISHED",
                enter = fadeIn(tween(260)) +
                    expandVertically(spring(dampingRatio = 0.85f, stiffness = 300f)) +
                    scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.85f, stiffness = 300f)),
                exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
            ) {
                AppleGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    borderBrush = SolidColor(NeonGreen.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Выигрышный множитель:", color = Text60, fontSize = 11.sp)
                            Text(
                                text = String.format("%.2fx", lastMultiplier),
                                color = NeonGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Полученная выплата:", color = Text60, fontSize = 11.sp)
                            Text(
                                text = "+${String.format("%,d", lastPayout)} $",
                                color = AppleAccentBlueLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// ================== SLOTS SUB-TAB ==================
@Composable
fun SlotsTab(viewModel: GameViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val userState by viewModel.userState.collectAsState()
    
    var betString by remember { mutableStateOf("1000") }
    var isSpinning by remember { mutableStateOf(false) }

    var reel1 by remember { mutableIntStateOf(0) }
    var reel2 by remember { mutableIntStateOf(1) }
    var reel3 by remember { mutableIntStateOf(2) }

    var isReel1Spinning by remember { mutableStateOf(false) }
    var isReel2Spinning by remember { mutableStateOf(false) }
    var isReel3Spinning by remember { mutableStateOf(false) }

    var winMultiplier by remember { mutableDoubleStateOf(0.0) }
    var winAmount by remember { mutableLongStateOf(0L) }
    var lastLostBet by remember { mutableLongStateOf(0L) }
    var showResult by remember { mutableStateOf(false) }

    val symbolMeta = listOf(
        "7" to "ДЖЕКПОТ",
        "👑" to "Корона",
        "💎" to "Алмаз",
        "🏎️" to "Гиперкар",
        "🍋" to "Лимон",
        "🍒" to "Вишня"
    )
    val themeAccent = LocalThemeAccentColor.current
    val listState = rememberLazyListState()

    val isTabActive = LocalIsTabActive.current
    val pulseAlpha = if (isTabActive) {
        val infiniteTransition = rememberInfiniteTransition(label = "slots")
        infiniteTransition.animateFloat(
            initialValue = 0.6f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
            label = "jackpotPulse"
        ).value
    } else 0.85f

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollEdgeFade(listState, topFade = 18.dp, bottomFade = 0.dp),
        contentPadding = PaddingValues(bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                borderBrush = AppleLiquidGlassBorder
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "🎰 ТЕНЕВЫЕ СЛОТЫ",
                        color = AppleAccentBlueLight,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        letterSpacing = 0.8.sp
                    )

                    // Frosted Glass Reels with cleanly stacked icon + label (no edge clipping!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val reelsState = listOf(
                            Triple(reel1, isReel1Spinning, "1"),
                            Triple(reel2, isReel2Spinning, "2"),
                            Triple(reel3, isReel3Spinning, "3")
                        )

                        reelsState.forEach { (symbolIdx, isSpinningReel, _) ->
                            AppleGlassNiche(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(106.dp),
                                shape = RoundedCornerShape(18.dp),
                                borderColor = if (isSpinningReel) AppleAccentBlueLight else Color.White.copy(alpha = 0.14f),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                            ) {
                                AnimatedContent(
                                    targetState = symbolIdx,
                                    transitionSpec = {
                                        (slideInVertically(tween(110)) { -it / 2 } + fadeIn(tween(100)))
                                            .togetherWith(slideOutVertically(tween(110)) { it / 2 } + fadeOut(tween(90)))
                                    },
                                    label = "slot_reel_anim"
                                ) { resolvedIdx ->
                                    val (glyph, labelText) = symbolMeta[resolvedIdx.coerceIn(0, symbolMeta.lastIndex)]
                                    val isSeven = resolvedIdx == 0
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = glyph,
                                            color = if (isSeven) Color(0xFFFFD60A) else Color.White,
                                            fontSize = if (isSeven) 32.sp else 28.sp,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = labelText,
                                            color = if (isSeven) Color(0xFFFFD60A) else Text85,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isSpinningReel) {
                                            Text(
                                                text = "⚡",
                                                color = AppleAccentBlueLight,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showResult,
                        enter = fadeIn(tween(260)) +
                            expandVertically(spring(dampingRatio = 0.84f, stiffness = 300f)) +
                            scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.84f, stiffness = 300f)),
                        exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
                    ) {
                        val isJackpot = reel1 == 0 && reel2 == 0 && reel3 == 0 && winAmount > 0

                        if (isJackpot) {
                            AppleGlassNiche(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                borderColor = Color(0xFFFFD60A),
                                backgroundColor = Color(0xFFFFD60A).copy(alpha = pulseAlpha * 0.22f)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "🎉 ДЖЕКПОТ 777! 🎉",
                                        color = Color(0xFFFFD60A),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 20.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "+${String.format("%,d", winAmount)} $ (Выигрыш x50!)",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        } else {
                            AppleGlassNiche(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                borderColor = if (winAmount > 0) NeonGreen.copy(alpha = 0.55f) else AlertRed.copy(alpha = 0.45f),
                                backgroundColor = if (winAmount > 0) NeonGreen.copy(alpha = 0.14f) else AlertRed.copy(alpha = 0.12f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (winAmount > 0) "ПОБЕДА! x${winMultiplier}" else "НЕ ПОВЕЗЛО",
                                        color = if (winAmount > 0) NeonGreen else AlertRed,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    )
                                    Text(
                                        text = if (winAmount > 0) "+${String.format("%,d", winAmount)} $" else "-${String.format("%,d", lastLostBet)} $",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                    }

                    CasinoBetInputSection(
                        label = "Сумма ставки ($):",
                        valueText = betString,
                        onValueChange = { betString = it },
                        presets = listOf(
                            "1k" to 1000L,
                            "10k" to 10000L,
                            "100k" to 100000L,
                            "МАКС" to userState.balance
                        ),
                        onPresetSelect = { amt -> betString = amt.toString() },
                        enabled = !isSpinning,
                        balance = userState.balance
                    )

                    ApplePrimaryButton(
                        text = if (isSpinning) "КРУТИМ СЛОТЫ..." else "КРУТИТЬ СЛОТЫ 🎰",
                        enabled = !isSpinning,
                        onClick = {
                            val bet = betString.toLongOrNull() ?: 0L
                            if (bet <= 0 || bet > userState.balance) {
                                Toast.makeText(context, "Некорректная ставка!", Toast.LENGTH_SHORT).show()
                                return@ApplePrimaryButton
                            }
                            lastLostBet = bet
                            scope.launch { listState.animateScrollToItem(0) }
                            isSpinning = true
                            showResult = false
                            isReel1Spinning = true
                            isReel2Spinning = true
                            isReel3Spinning = true

                            viewModel.spinSlots(
                                bet = bet,
                                onResult = { r1, r2, r3, mult, win ->
                                    winMultiplier = mult
                                    winAmount = win

                                    scope.launch {
                                        val start1 = System.currentTimeMillis()
                                        while (System.currentTimeMillis() - start1 < 800) {
                                            reel1 = Random.nextInt(6)
                                            reel2 = Random.nextInt(6)
                                            reel3 = Random.nextInt(6)
                                            delay(60)
                                        }
                                        reel1 = r1
                                        isReel1Spinning = false
                                        delay(250)

                                        val start2 = System.currentTimeMillis()
                                        var d2 = 60L
                                        while (System.currentTimeMillis() - start2 < 1100) {
                                            reel2 = Random.nextInt(6)
                                            reel3 = Random.nextInt(6)
                                            delay(d2)
                                            d2 = (d2 + 18).coerceAtMost(220L)
                                        }
                                        reel2 = r2
                                        isReel2Spinning = false
                                        delay(350)

                                        val start3 = System.currentTimeMillis()
                                        var d3 = 80L
                                        while (System.currentTimeMillis() - start3 < 1800) {
                                            reel3 = Random.nextInt(6)
                                            delay(d3)
                                            d3 = (d3 + 35).coerceAtMost(480L)
                                        }
                                        reel3 = r3
                                        isReel3Spinning = false

                                        viewModel.applySlotsPayout(
                                            bet = bet,
                                            winAmount = win,
                                            multiplier = mult
                                        )

                                        isSpinning = false
                                        showResult = true
                                        delay(350L)
                                        listState.animateScrollToItem(0)
                                    }
                                },
                                onError = { err ->
                                    isSpinning = false
                                    isReel1Spinning = false
                                    isReel2Spinning = false
                                    isReel3Spinning = false
                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

// ================== DRAG RACE SUB-TAB ==================
@Composable
fun DragRaceTab(viewModel: GameViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val ownedCars by viewModel.inventoryCars.collectAsState()
    val userState by viewModel.userState.collectAsState()

    var selectedCarId by remember { mutableStateOf<Int?>(null) }
    val selectedCar = ownedCars.find { it.id == selectedCarId } ?: ownedCars.firstOrNull()
    var opponentPower by remember { mutableDoubleStateOf(15000.0) }
    var betString by remember { mutableStateOf("5000") }

    var isRacing by remember { mutableStateOf(false) }

    var resultWon by remember { mutableStateOf<Boolean?>(null) }
    var timeUser by remember { mutableDoubleStateOf(0.0) }
    var timeOpponent by remember { mutableDoubleStateOf(0.0) }
    var prizeWon by remember { mutableLongStateOf(0L) }

    val opponents = listOf(
        "Lada 2107 Спринт" to 15000.0,
        "Mark II Трековый" to 50000.0,
        "Camry XV70 Люкс" to 120000.0,
        "BMW M5 Чемпион" to 450000.0,
        "Bugatti Chiron Абсолют" to 1500000.0
    )

    val themeAccent = LocalThemeAccentColor.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollEdgeFade(listState, topFade = 18.dp, bottomFade = 0.dp),
        contentPadding = PaddingValues(bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                borderBrush = AppleLiquidGlassBorder
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "🏁 УЛИЧНЫЕ ДРАГ-ГОНКИ",
                        color = AppleAccentBlueLight,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        letterSpacing = 0.8.sp
                    )

                    AppleGlassNiche(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Победы / Поражения:", color = Text60, fontSize = 12.sp)
                            Text(
                                text = "🏆 ${userState.dragRaceWins}В / ❌ ${userState.dragRaceLosses}П",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                        }
                    }

                    Text(
                        "Выберите ваш автомобиль:",
                        color = Text60,
                        fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (ownedCars.isEmpty()) {
                        Text("У вас нет автомобилей в гараже!", color = AlertRed, fontSize = 12.sp)
                    } else {
                        val currentCar = selectedCar ?: ownedCars.first()
                        val model = GameData.cars.find { it.key == currentCar.carKey }
                        AppleGlassNiche(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            borderColor = AppleAccentBlue.copy(alpha = 0.45f),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CarBrandLogo(
                                        carKey = model?.key ?: currentCar.carKey,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = model?.name ?: currentCar.carKey,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Тюнинг: +${currentCar.engineTuningLevel * 15}%",
                                    color = AppleAccentBlueLight,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                    softWrap = false
                                )
                            }
                        }

                        if (ownedCars.size > 1) {
                            val dragCarsScroll = rememberScrollState()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScrollEdgeFade(dragCarsScroll, startFade = 16.dp, endFade = 16.dp)
                                    .horizontalScroll(dragCarsScroll),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ownedCars.forEach { car ->
                                    val carModel = GameData.cars.find { it.key == car.carKey }
                                    val isCarSelected = car.id == currentCar.id
                                    AppleGlassPill(
                                        onClick = { selectedCarId = car.id },
                                        backgroundColor = if (isCarSelected) themeAccent.copy(alpha = 0.30f) else Color(0x16FFFFFF),
                                        borderStroke = BorderStroke(
                                            1.dp,
                                            if (isCarSelected) SolidColor(AppleAccentBlueLight) else AppleLiquidGlassBorderSubtle
                                        )
                                    ) {
                                        CarBrandLogo(
                                            carKey = carModel?.key ?: car.carKey,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = carModel?.name ?: car.carKey,
                                            color = Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isCarSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        "Выберите соперника:",
                        color = Text60,
                        fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val opponentDetails = listOf(
                            Triple("Lada 2107 Спринт", 15000.0, "zhiguli"),
                            Triple("Mark II Трековый", 50000.0, "toyota_mark2"),
                            Triple("Camry XV70 Люкс", 120000.0, "toyota_camry"),
                            Triple("BMW M5 Чемпион", 450000.0, "bavaria_m5"),
                            Triple("Bugatti Chiron Абсолют", 1500000.0, "bugatello_chiron"),
                            Triple("Koenigsegg Jesko", 12000000.0, "koenig_jesko"),
                            Triple("Bugatti Bolide Pro", 55000000.0, "bugatello_bolide")
                        )

                        val currentCar = selectedCar ?: ownedCars.firstOrNull()
                        val model = GameData.cars.find { it.key == currentCar?.carKey }
                        val carBaseVal = model?.basePrice ?: 10000L
                        val engineBonus = (currentCar?.engineTuningLevel ?: 0) * 0.14
                        val nitroBonus = if (currentCar?.nitroInstalled == true) 0.24 else 0.0
                        val bodykitBonus = if (currentCar?.hasBodyKit == true) 0.12 else 0.0
                        val suspBonus = (currentCar?.suspensionTuningLevel ?: 0) * 0.07
                        val totalCarPower = carBaseVal * (1.0 + engineBonus + nitroBonus + bodykitBonus + suspBonus)

                        opponentDetails.forEach { (name, pwr, key) ->
                            val isSelected = opponentPower == pwr
                            val (winChance, mult) = viewModel.calculateDragRaceOdds(totalCarPower, pwr)
                            val winPctText = "${Math.round(winChance * 100.0)}%"
                            val multText = String.format("x%.2f", mult)
                            val cardShape = RoundedCornerShape(16.dp)
                            val rivalScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.02f else 1f,
                                animationSpec = spring(dampingRatio = 0.70f, stiffness = 400f),
                                label = "drag_rival_scale_$key"
                            )
                            val badgeBg by animateColorAsState(
                                targetValue = if (isSelected) Color.White.copy(alpha = 0.22f) else AppleAccentBlue.copy(alpha = 0.14f),
                                animationSpec = tween(220),
                                label = "drag_rival_badge_$key"
                            )
                            val badgeText by animateColorAsState(
                                targetValue = if (isSelected) Color.White else AppleAccentBlueLight,
                                animationSpec = tween(220),
                                label = "drag_rival_badge_txt_$key"
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = rivalScale
                                        scaleY = rivalScale
                                    }
                                    .clip(cardShape)
                                    .background(
                                        if (isSelected) {
                                            Brush.verticalGradient(
                                                listOf(themeAccent.copy(alpha = 0.28f), themeAccent.copy(alpha = 0.14f))
                                            )
                                        } else {
                                            SolidColor(GlassNicheBackground)
                                        }
                                    )
                                    .border(
                                        width = if (isSelected) 1.3.dp else 1.dp,
                                        brush = if (isSelected) {
                                            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.72f), themeAccent.copy(alpha = 0.45f)))
                                        } else {
                                            AppleLiquidGlassBorderSubtle
                                        },
                                        shape = cardShape
                                    )
                                    .liquidPress(
                                        onClick = { opponentPower = pwr },
                                        shape = cardShape
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CarBrandLogo(carKey = key, modifier = Modifier.size(26.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = name,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Шанс: $winPctText • Мощность: ${String.format("%,d", pwr.toInt())}",
                                                color = Text60,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(badgeBg)
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "Коэф $multText",
                                            color = badgeText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    CasinoBetInputSection(
                        label = "Ставка на заезд ($):",
                        valueText = betString,
                        onValueChange = { betString = it },
                        presets = listOf(
                            "5k" to 5000L,
                            "25k" to 25000L,
                            "100k" to 100000L,
                            "МАКС" to userState.balance
                        ),
                        onPresetSelect = { amt -> betString = amt.toString() },
                        enabled = !isRacing,
                        balance = userState.balance
                    )

                    AnimatedVisibility(
                        visible = resultWon != null,
                        enter = fadeIn(tween(260)) +
                            expandVertically(spring(dampingRatio = 0.84f, stiffness = 300f)) +
                            scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.84f, stiffness = 300f)),
                        exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
                    ) {
                        val won = resultWon ?: false
                        AppleGlassNiche(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            borderColor = if (won) NeonGreen.copy(alpha = 0.55f) else AlertRed.copy(alpha = 0.50f),
                            backgroundColor = if (won) NeonGreen.copy(alpha = 0.14f) else AlertRed.copy(alpha = 0.12f)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (won) "🏆 ВЫ ПОБЕДИЛИ В ЗАЕЗДЕ!" else "❌ ПОРАЖЕНИЕ В ЗАЕЗДЕ",
                                    color = if (won) NeonGreen else AlertRed,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "Ваше время: ${timeUser}с | Соперник: ${timeOpponent}с",
                                    color = Color.White,
                                    fontSize = 12.sp
                                )
                                if (won) {
                                    Text(
                                        "Приз: +${String.format("%,d", prizeWon)} $",
                                        color = MoneyGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    ApplePrimaryButton(
                        text = if (isRacing) "ГОНКА ИДЁТ..." else "СТАРТ ЗАЕЗДА 🏁",
                        enabled = !isRacing && ownedCars.isNotEmpty(),
                        onClick = {
                            val car = selectedCar ?: ownedCars.firstOrNull()
                            if (car == null) {
                                Toast.makeText(context, "Купите авто в Магазине!", Toast.LENGTH_SHORT).show()
                                return@ApplePrimaryButton
                            }
                            val bet = betString.toLongOrNull() ?: 0L
                            if (bet < 0 || bet > userState.balance) {
                                Toast.makeText(context, "Некорректная ставка!", Toast.LENGTH_SHORT).show()
                                return@ApplePrimaryButton
                            }

                            isRacing = true
                            resultWon = null
                            scope.launch { listState.animateScrollToItem(0) }
                            viewModel.performDragRace(
                                car = car,
                                opponentPower = opponentPower,
                                betAmount = bet,
                                userTimingScore = 1.0f + Random.nextFloat() * 0.2f,
                                onFinished = { won, tUser, tOpp, prize ->
                                    isRacing = false
                                    resultWon = won
                                    timeUser = tUser
                                    timeOpponent = tOpp
                                    prizeWon = prize
                                    scope.launch {
                                        delay(350L)
                                        listState.animateScrollToItem(0)
                                    }
                                },
                                onError = { err ->
                                    isRacing = false
                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

