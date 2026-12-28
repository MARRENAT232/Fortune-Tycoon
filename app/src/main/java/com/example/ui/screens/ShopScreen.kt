package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.GameViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.CarModel
import com.example.utils.FactionModel
import com.example.utils.GameData
import com.example.utils.Rarity
import com.example.utils.BusinessModel
import com.example.data.OwnedBusiness
import com.example.data.UserState
import kotlinx.coroutines.delay
import com.example.ui.availableWatches
import com.example.ui.WatchModel
import androidx.compose.foundation.shape.CircleShape

private data class ShopPurchaseConfirm(
    val title: String,
    val description: String,
    val priceText: String,
    val onConfirm: () -> Unit
)

@Composable
fun ShopScreen(
    viewModel: GameViewModel
) {
    val userState by viewModel.userState.collectAsState()
    val activeEpoch by viewModel.activeEpochTheme.collectAsState()
    val ownedBusinesses by viewModel.ownedBusinesses.collectAsState()
    val ownedCars by viewModel.inventoryCars.collectAsState()

    var activeTab by remember { mutableStateOf("CARS") } // CARS, LICENSES, FACTIONS
    var selectedCarClass by remember { mutableStateOf("ВСЕ") }

    var errorPopupMessage by remember { mutableStateOf("") }
    var successPopupMessage by remember { mutableStateOf("") }
    var pendingShopConfirm by remember { mutableStateOf<ShopPurchaseConfirm?>(null) }
    var showBankDialog by remember { mutableStateOf(false) }
    var showSmartphoneDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = LocalTopContentInsetDp.current + 4.dp,
                bottom = 16.dp
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // --- Apple Liquid Glass Tab Bar (Unified with CryptoScreen AppleSubtabRail) ---
        val shopSubtabs = remember {
            listOf(
                SubtabItem("CARS", "Автосалон", Icons.Filled.DirectionsCar),
                SubtabItem("PHONES", "Связь & SIM", Icons.Filled.Smartphone),
                SubtabItem("PROPERTIES", "Недвижимость", Icons.Filled.HomeWork),
                SubtabItem("AUCTION", "Аукционы", Icons.Filled.Gavel),
                SubtabItem("BANK", "Банк & Вклады", Icons.Filled.AccountBalance),
                SubtabItem("BUSINESSES", "Бизнесы", Icons.Filled.BusinessCenter),
                SubtabItem("WATCHES", "Роскошь", Icons.Filled.Watch),
                SubtabItem("LICENSES", "Лицензии", Icons.Filled.Badge),
                SubtabItem("FACTIONS", "Фракции", Icons.Filled.Shield)
            )
        }
        val shopTabs = remember(shopSubtabs) { shopSubtabs.map { it.key to it.title } }
        AppleSubtabRail(
            items = shopSubtabs,
            selectedId = activeTab,
            onSelect = { activeTab = it },
            modifier = Modifier.fillMaxWidth()
        )

        // --- Class Filter Chips in Apple Glass Style ---
        AnimatedVisibility(
            visible = activeTab == "CARS",
            enter = fadeIn(tween(240)) + expandVertically(spring(dampingRatio = 0.86f, stiffness = 320f)),
            exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
        ) {
            val chipScrollState = rememberScrollState()
            val chipLayouts = remember { mutableStateMapOf<String, Pair<Float, Float>>() }
            var chipViewportWidth by remember { mutableStateOf(0) }
            LaunchedEffect(selectedCarClass, chipViewportWidth) {
                val layout = chipLayouts[selectedCarClass] ?: return@LaunchedEffect
                if (chipViewportWidth > 0) {
                    val target = (layout.first + layout.second / 2f - chipViewportWidth / 2f)
                        .toInt()
                        .coerceIn(0, chipScrollState.maxValue)
                    chipScrollState.animateScrollTo(
                        value = target,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 340f)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { chipViewportWidth = it.size.width }
                    .horizontalScrollEdgeFade(chipScrollState, startFade = 16.dp, endFade = 16.dp)
                    .horizontalScroll(chipScrollState),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val themeAccent = LocalThemeAccentColor.current
                listOf("ВСЕ", "ЭКОНОМ", "КОМФОРТ", "СПОРТ", "ВНЕДОРОЖНИКИ", "СУПЕРКАРЫ", "ГИПЕРКАРЫ", "ЛЮКС").forEach { cls ->
                    val isSelected = selectedCarClass == cls
                    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val chipScale by animateFloatAsState(
                        targetValue = if (isPressed) 0.94f else if (isSelected) 1.03f else 1f,
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
                        label = "chip_scale"
                    )
                    val selProgress by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                        label = "chip_sel"
                    )
                    val chipTextColor by animateColorAsState(
                        targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.65f),
                        animationSpec = tween(200),
                        label = "chip_text_color"
                    )

                    Box(
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                chipLayouts[cls] = coords.positionInParent().x to coords.size.width.toFloat()
                            }
                            .minimumInteractiveComponentSize()
                            .graphicsLayer {
                                scaleX = chipScale
                                scaleY = chipScale
                            }
                            .clip(CircleShape)
                            .drawBehind {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        listOf(Color(0x26262E46), Color(0x14182030))
                                    )
                                )
                                if (selProgress > 0.01f) {
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.12f * selProgress),
                                                themeAccent.copy(alpha = 0.34f * selProgress),
                                                themeAccent.copy(alpha = 0.18f * selProgress)
                                            )
                                        )
                                    )
                                    drawLine(
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                Color.Transparent,
                                                Color.White.copy(alpha = 0.52f * selProgress),
                                                Color.Transparent
                                            )
                                        ),
                                        start = Offset(size.width * 0.14f, 1.2f),
                                        end = Offset(size.width * 0.86f, 1.2f),
                                        strokeWidth = 1.1f
                                    )
                                }
                            }
                            .border(
                                1.dp,
                                if (selProgress > 0.5f) {
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.55f * selProgress),
                                            themeAccent.lighten(0.30f).copy(alpha = 0.65f * selProgress),
                                            themeAccent.copy(alpha = 0.30f * selProgress)
                                        )
                                    )
                                } else {
                                    AppleLiquidGlassBorder
                                },
                                CircleShape
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) { selectedCarClass = cls }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cls,
                            color = chipTextColor,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }

        // --- Tabs Content (AnimatedContent) ---
        val shopTabKeys = remember { shopTabs.map { it.first } }
        AnimatedContent(
            targetState = activeTab to (if (activeTab == "CARS") selectedCarClass else ""),
            transitionSpec = {
                val fromIdx = shopTabKeys.indexOf(initialState.first)
                val toIdx = shopTabKeys.indexOf(targetState.first)
                iosTabContentTransition(if (toIdx >= fromIdx) 1 else -1)
            },
            modifier = Modifier
                .weight(1f)
                .subtabSwipeNavigation(
                    tabs = shopTabKeys,
                    selectedTab = activeTab,
                    onSelectTab = { activeTab = it }
                ),
            label = "shop_tab_anim"
        ) { (targetTab, targetCarClass) ->
            val filteredCars = remember(targetCarClass) {
                val baseList = if (targetCarClass == "ВСЕ") {
                    GameData.cars
                } else {
                    GameData.cars.filter { it.carClass.uppercase() == targetCarClass }
                }
                baseList.sortedBy { it.basePrice }
            }
            val sortedPhones = remember { com.example.utils.PhoneCatalog.phones.sortedBy { it.price } }
            val sortedProperties = remember { GameData.properties.sortedBy { it.basePrice } }
            val sortedBusinesses = remember { GameData.businesses.sortedBy { it.basePrice } }
            val sortedWatches = remember { com.example.ui.availableWatches.sortedBy { it.price } }
            val sortedFactions = remember { GameData.factions.sortedBy { it.joinPrice } }
            val ownedPropertyKeys = remember(userState.ownedHouseKey, userState.ownedYachtKey, userState.ownedLuxuryProperties) {
                viewModel.getOwnedPropertyKeys(userState)
            }
            val shopListState = androidx.compose.foundation.lazy.rememberLazyListState()
            LazyColumn(
                state = shopListState,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScrollEdgeFade(shopListState, topFade = 18.dp, bottomFade = 0.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 150.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (targetTab) {
                "CARS" -> {
                    item {
                        val maxSlots = 3 + userState.garagesCount
                        val nextCost = 150_000L * (userState.garagesCount + 1)
                        AppleGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            borderBrush = AppleLiquidGlassBorder,
                            contentPadding = PaddingValues(14.dp)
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
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Гараж: ${ownedCars.size} / $maxSlots мест",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (userState.garagesCount < 7) {
                                            "Расширение (+1 место): ${String.format("%,d", nextCost)} $"
                                        } else {
                                            "Максимальная вместимость открыта"
                                        },
                                        color = if (userState.garagesCount < 7) Text60 else NeonGreen,
                                        fontSize = 11.5.sp
                                    )
                                }
                                if (userState.garagesCount < 7) {
                                    ApplePrimaryButton(
                                        text = "+1 место",
                                        onClick = {
                                            pendingShopConfirm = ShopPurchaseConfirm(
                                                title = "Расширение гаража",
                                                description = "Приобрести +1 парковочное место в гараже?",
                                                priceText = "${String.format("%,d", nextCost)} $",
                                                onConfirm = {
                                                    viewModel.buyGarage { error ->
                                                        errorPopupMessage = error
                                                    }
                                                }
                                            )
                                        },
                                        fontSize = 11.5.sp,
                                        minHeight = 36.dp,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("shop_expand_garage_button")
                                    )
                                }
                            }
                        }
                    }
                    items(filteredCars, key = { it.key }) { car ->
                        CarShopRow(
                            car = car,
                            epochKey = activeEpoch.key,
                            userLvl = userState.level,
                            userPrestige = userState.prestigeLevel,
                            hasDriver = userState.hasDriverLicense,
                            hasLuxury = userState.hasLuxuryLicense,
                            onBuyClick = {
                                val (dispName, _) = com.example.utils.EpochSkinMapper.getItemDisplay(
                                    epochKey = activeEpoch.key,
                                    baseItemKey = car.key,
                                    defaultName = car.name,
                                    defaultEmoji = car.emoji
                                )
                                val executeBuy = {
                                    viewModel.buyCar(car, onSuccess = {
                                        successPopupMessage = "Вы успешно купили $dispName за ${String.format("%,d", car.basePrice)} $!"
                                    }, onError = { error ->
                                        errorPopupMessage = error
                                    })
                                }
                                if (car.basePrice >= 25_000L) {
                                    pendingShopConfirm = ShopPurchaseConfirm(
                                        title = "Подтверждение покупки",
                                        description = "Купить автомобиль «$dispName»?",
                                        priceText = "${String.format("%,d", car.basePrice)} $",
                                        onConfirm = executeBuy
                                    )
                                } else {
                                    executeBuy()
                                }
                            }
                        )
                    }
                }
                "PHONES" -> {
                    item {
                        AppleGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(text = "📱", fontSize = 30.sp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Салон Мобильной Связи & SIM",
                                            color = Text100,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Телефоны, выбивание номеров и VIP-контракты",
                                            color = GoldAccent,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                Text(
                                    text = "Покупайте флагманские смартфоны, выбивайте редкие номера с красивыми комбинациями, продавайте их с прибылью и получайте бонус к доходу!",
                                    color = TextMuted,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )

                                ApplePrimaryButton(
                                    text = "Открыть Смартфон и Управление SIM",
                                    onClick = { showSmartphoneDialog = true },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "⚡ Доступные модели телефонов:",
                            color = TextLight,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    val ownedPhoneKeys = userState.ownedPhones.split(",").filter { it.isNotBlank() }

                    items(sortedPhones, key = { it.key }) { phone ->
                        val isOwned = ownedPhoneKeys.contains(phone.key)
                        val isActive = userState.activePhoneKey == phone.key

                        val phoneBorderColor by animateColorAsState(
                            targetValue = if (isActive) GoldAccent.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.16f),
                            animationSpec = tween(260),
                            label = "phone_border"
                        )
                        AppleGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(
                                if (isActive) 1.4.dp else 1.dp,
                                phoneBorderColor
                            ),
                            contentPadding = PaddingValues(14.dp)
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
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        PhoneBrandLogo(brand = phone.brand, phoneKey = phone.key, modifier = Modifier.size(38.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = phone.name,
                                                color = Text100,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${phone.brand} • Требуется ${phone.minLevel} уровень",
                                                color = TextMuted,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    AnimatedVisibility(
                                        visible = isActive,
                                        enter = fadeIn(tween(200)) + scaleIn(spring(0.65f, 400f), initialScale = 0.85f),
                                        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(GoldAccent.copy(alpha = 0.18f))
                                                .border(1.dp, GoldAccent.copy(alpha = 0.65f), CircleShape)
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = "В РУКАХ",
                                                color = GoldAccent,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                Text(text = phone.description, color = TextMuted, fontSize = 11.sp)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "SIM-слотов: ${phone.maxSimSlots}", color = SkyBlue, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    Text(text = "Доход: +${phone.incomeBonusPercent}%", color = EmeraldMint, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    Text(text = "Скидка SIM: -${phone.luckyDrawDiscountPercent}%", color = GoldAccent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val priceColor by animateColorAsState(
                                        targetValue = if (isOwned) EmeraldMint else GoldAccent,
                                        animationSpec = tween(220),
                                        label = "phone_price_color"
                                    )
                                    Text(
                                        text = if (isOwned) "Куплено" else "${String.format("%,d", phone.price)} $",
                                        color = priceColor,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )

                                    val phoneActionState = when {
                                        !isOwned -> "BUY"
                                        !isActive -> "EQUIP"
                                        else -> "ACTIVE"
                                    }
                                    AnimatedContent(
                                        targetState = phoneActionState,
                                        transitionSpec = {
                                            (fadeIn(tween(180)) + scaleIn(spring(0.75f, 400f), initialScale = 0.9f))
                                                .togetherWith(fadeOut(tween(130)))
                                        },
                                        label = "phone_action_anim"
                                    ) { state ->
                                        when (state) {
                                            "BUY" -> ApplePrimaryButton(
                                                text = "Купить",
                                                onClick = {
                                                    val executeBuy = {
                                                        viewModel.buyPhone(phone, onSuccess = {
                                                            successPopupMessage = "Вы успешно приобрели ${phone.name}!"
                                                        }, onError = { err ->
                                                            errorPopupMessage = err
                                                        })
                                                    }
                                                    if (phone.price >= 25_000L) {
                                                        pendingShopConfirm = ShopPurchaseConfirm(
                                                            title = "Подтверждение покупки",
                                                            description = "Приобрести смартфон «${phone.name}»?",
                                                            priceText = "${String.format("%,d", phone.price)} $",
                                                            onConfirm = executeBuy
                                                        )
                                                    } else {
                                                        executeBuy()
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                                modifier = Modifier.height(38.dp)
                                            )
                                            "EQUIP" -> AppleSecondaryButton(
                                                text = "В руки",
                                                onClick = {
                                                    viewModel.selectActivePhone(phone.key, onSuccess = {
                                                        successPopupMessage = "Телефон ${phone.name} выбран активным!"
                                                    }, onError = { err ->
                                                        errorPopupMessage = err
                                                    })
                                                },
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                                modifier = Modifier.height(38.dp)
                                            )
                                            else -> Spacer(modifier = Modifier.height(38.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "PROPERTIES" -> {
                    item {
                        PropertyTaxCard(
                            viewModel = viewModel,
                            userState = userState,
                            onSuccessMsg = { successPopupMessage = it },
                            onErrorMsg = { errorPopupMessage = it }
                        )
                    }
                    items(sortedProperties, key = { it.key }) { property ->
                        val owned = ownedPropertyKeys.contains(property.key)
                        PropertyShopRow(
                            property = property,
                            userLvl = userState.level,
                            owned = owned,
                            onBuyClick = {
                                val executeBuy = {
                                    viewModel.buyProperty(property, onSuccess = {
                                        successPopupMessage = "Вы успешно приобрели ${property.name} за ${String.format("%,d", property.basePrice)} $!"
                                    }, onError = { error ->
                                        errorPopupMessage = error
                                    })
                                }
                                if (property.basePrice >= 25_000L) {
                                    pendingShopConfirm = ShopPurchaseConfirm(
                                        title = "Подтверждение покупки",
                                        description = "Приобрести объект «${property.name}»?",
                                        priceText = "${String.format("%,d", property.basePrice)} $",
                                        onConfirm = executeBuy
                                    )
                                } else {
                                    executeBuy()
                                }
                            }
                        )
                    }
                }
                "AUCTION" -> {
                    item {
                        MergedAuctionSection(
                            viewModel = viewModel,
                            userState = userState
                        )
                    }
                }
                "LICENSES" -> {
                    item {
                        LicenseShopCard(
                            name = "Лицензия Водителя",
                            description = "Открывает работу в Такси, Автомехаником и покупку авто эпической редкости.",
                            price = 3000L,
                            purchased = userState.hasDriverLicense,
                            onBuyClick = {
                                viewModel.buyLicense("driver", onSuccess = {
                                    successPopupMessage = "Лицензия водителя получена!"
                                }, onError = { error ->
                                    errorPopupMessage = error
                                })
                            }
                        )
                    }
                    item {
                        LicenseShopCard(
                            name = "Элитная Лицензия",
                            description = "Позволяет приобретать элитные легендарные гиперкары и заводить бизнес.",
                            price = 35000L,
                            purchased = userState.hasLuxuryLicense,
                            onBuyClick = {
                                pendingShopConfirm = ShopPurchaseConfirm(
                                    title = "Покупка лицензии",
                                    description = "Приобрести «Элитную Лицензию»?",
                                    priceText = "35,000 $",
                                    onConfirm = {
                                        viewModel.buyLicense("luxury", onSuccess = {
                                            successPopupMessage = "Элитная лицензия выдана!"
                                        }, onError = { error ->
                                            errorPopupMessage = error
                                        })
                                    }
                                )
                            }
                        )
                    }
                    item {
                        LicenseShopCard(
                            name = "Пропуск Казино VIP",
                            description = "Снимает лимиты на максимальные ставки в Upgrader и Crash. Позволяет ставить больше 5,000 $.",
                            price = 75000L,
                            purchased = userState.hasCasinoLicense,
                            onBuyClick = {
                                pendingShopConfirm = ShopPurchaseConfirm(
                                    title = "Покупка лицензии",
                                    description = "Приобрести «Пропуск Казино VIP»?",
                                    priceText = "75,000 $",
                                    onConfirm = {
                                        viewModel.buyLicense("casino", onSuccess = {
                                            successPopupMessage = "Добро пожаловать в VIP ложу казино!"
                                        }, onError = { error ->
                                            errorPopupMessage = error
                                        })
                                    }
                                )
                            }
                        )
                    }
                }
                "BANK" -> {
                    item {
                        AppleGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(20.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("🏦", fontSize = 46.sp)
                                Text(
                                    text = "FORTUNE PRIVATE BANK",
                                    color = GoldAccent,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 19.sp,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Премиальное обслуживание, вклады под 0.05%/мин (до 20% в сутки) со сложным процентом и мгновенные кредиты на развитие бизнеса.",
                                    color = TextLight,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )

                                AppleGlassNiche(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceAround
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("Текущий вклад", color = TextMuted, fontSize = 11.sp)
                                            Text(
                                                text = String.format("%,d $", userState.bankDeposit),
                                                color = GoldAccent,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("Кредитный долг", color = TextMuted, fontSize = 11.sp)
                                            Text(
                                                text = String.format("%,d $", userState.bankLoan),
                                                color = if (userState.bankLoan > 0L) AlertRed else NeonGreen,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            )
                                        }
                                    }
                                }

                                ApplePrimaryButton(
                                    text = "Открыть Банковский Терминал",
                                    onClick = { showBankDialog = true },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
                "BUSINESSES" -> {
                    item {
                        BusinessProfitCollectCard(viewModel = viewModel, ownedBusinesses = ownedBusinesses)
                    }
                    items(sortedBusinesses, key = { it.key }) { business ->
                        val isOwned = ownedBusinesses.any { it.businessKey == business.key }
                        BusinessShopRow(
                            business = business,
                            userLvl = userState.level,
                            owned = isOwned,
                            onBuyClick = {
                                val executeBuy = {
                                    viewModel.buyBusiness(business, onSuccess = {
                                        successPopupMessage = "Вы успешно приобрели бизнес '${business.name}' за ${String.format("%,d", business.basePrice)} $! Теперь он приносит вам пассивный доход."
                                    }, onError = { error ->
                                        errorPopupMessage = error
                                    })
                                }
                                if (business.basePrice >= 25_000L) {
                                    pendingShopConfirm = ShopPurchaseConfirm(
                                        title = "Подтверждение покупки",
                                        description = "Приобрести бизнес «${business.name}»?",
                                        priceText = "${String.format("%,d", business.basePrice)} $",
                                        onConfirm = executeBuy
                                    )
                                } else {
                                    executeBuy()
                                }
                            }
                        )
                    }
                }
                "WATCHES" -> {
                    val ownedSet = userState.purchasedWatches.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                    val ownedCount = sortedWatches.count { ownedSet.contains(it.key) }
                    item {
                        AppleGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            borderBrush = AppleLiquidGlassBorder,
                            contentPadding = PaddingValues(14.dp)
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
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "⌚ Коллекция часов: $ownedCount / ${sortedWatches.size}",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Любые часы можно улучшать в Казино → Upgrader",
                                        color = GoldAccent.copy(alpha = 0.9f),
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    }
                    items(sortedWatches, key = { it.key }) { watch ->
                        val isOwned = ownedSet.contains(watch.key)
                        WatchShopRow(
                            watch = watch,
                            isOwned = isOwned,
                            onBuyClick = {
                                val executeBuy = {
                                    viewModel.buyWatch(watch, onSuccess = {
                                        successPopupMessage = "Вы успешно купили роскошные часы ${watch.name}!"
                                    }, onError = { error ->
                                        errorPopupMessage = error
                                    })
                                }
                                if (watch.price >= 25_000L) {
                                    pendingShopConfirm = ShopPurchaseConfirm(
                                        title = "Подтверждение покупки",
                                        description = "Приобрести аксессуар «${watch.name}»?",
                                        priceText = "${String.format("%,d", watch.price)} $",
                                        onConfirm = executeBuy
                                    )
                                } else {
                                    executeBuy()
                                }
                            }
                        )
                    }
                }
                "FACTIONS" -> {
                    items(sortedFactions, key = { it.key }) { faction ->
                        FactionShopCard(
                            faction = faction,
                            currentFactionId = userState.factionId,
                            userLvl = userState.level,
                            onJoinClick = {
                                val executeJoin = {
                                    viewModel.joinFaction(faction, onSuccess = {
                                        successPopupMessage = "Вы вступили во фракцию ${faction.name}!"
                                    }, onError = { error ->
                                        errorPopupMessage = error
                                    })
                                }
                                if (faction.joinPrice >= 25_000L) {
                                    pendingShopConfirm = ShopPurchaseConfirm(
                                        title = "Вступление во фракцию",
                                        description = "Вступить во фракцию «${faction.name}»?",
                                        priceText = "${String.format("%,d", faction.joinPrice)} $",
                                        onConfirm = executeJoin
                                    )
                                } else {
                                    executeJoin()
                                }
                            },
                            onLeaveClick = {
                                viewModel.leaveFaction()
                            }
                        )
                    }
                }
            }
        }
        }
    }

    // --- Expensive Purchase Confirmation ---
    pendingShopConfirm?.let { confirm ->
        GlassDialog(
            onDismissRequest = { pendingShopConfirm = null },
            type = GlassDialogType.CONFIRM,
            title = confirm.title,
            confirmButton = {
                ApplePrimaryButton(
                    text = "Купить",
                    onClick = {
                        val action = confirm.onConfirm
                        pendingShopConfirm = null
                        action()
                    }
                )
            },
            dismissButton = {
                AppleSecondaryButton(
                    text = "Отмена",
                    onClick = { pendingShopConfirm = null }
                )
            }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = confirm.description,
                    color = Text85,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Стоимость: ${confirm.priceText}",
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }

    // --- Error Popups ---
    if (errorPopupMessage.isNotEmpty()) {
        GlassDialog(
            onDismissRequest = { errorPopupMessage = "" },
            type = GlassDialogType.FAILURE,
            title = "Ошибка покупки",
            text = errorPopupMessage,
            confirmButton = {
                ApplePrimaryButton(
                    text = "Понятно",
                    onClick = { errorPopupMessage = "" },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    // --- Success Popups ---
    if (successPopupMessage.isNotEmpty()) {
        GlassDialog(
            onDismissRequest = { successPopupMessage = "" },
            type = GlassDialogType.SUCCESS,
            title = "Операция успешна",
            text = successPopupMessage,
            confirmButton = {
                ApplePrimaryButton(
                    text = "Супер",
                    onClick = { successPopupMessage = "" },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    if (showBankDialog) {
        BankDialog(
            viewModel = viewModel,
            userState = userState,
            onDismissRequest = { showBankDialog = false }
        )
    }

    if (showSmartphoneDialog) {
        SmartphoneDialog(
            viewModel = viewModel,
            onDismiss = { showSmartphoneDialog = false }
        )
    }
}

@Composable
fun PropertyShopRow(
    property: com.example.utils.PropertyModel,
    userLvl: Int,
    owned: Boolean,
    onBuyClick: () -> Unit
) {
    val isLvlLocked = userLvl < property.minLevel
    val propBorderColor by animateColorAsState(
        targetValue = if (owned) NeonGreen.copy(alpha = 0.45f)
        else if (isLvlLocked) AlertRed.copy(alpha = 0.38f)
        else Color.White.copy(alpha = 0.16f),
        animationSpec = tween(250),
        label = "prop_border"
    )

    AppleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, propBorderColor),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = property.name,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Тип: ${property.type.displayName}",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }

                AnimatedVisibility(
                    visible = owned,
                    enter = fadeIn(tween(200)) + scaleIn(spring(0.65f, 400f), initialScale = 0.85f),
                    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NeonGreen.copy(alpha = 0.16f))
                            .border(1.dp, NeonGreen.copy(alpha = 0.45f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Куплено",
                            color = NeonGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Text(
                text = property.description,
                color = TextLight,
                fontSize = 12.sp
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Цена:",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                    Text(
                        text = String.format("%,d $", property.basePrice),
                        color = if (owned) NeonGreen else GoldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Уровень",
                            tint = if (isLvlLocked) AlertRed else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Lvl ${property.minLevel}",
                            color = if (isLvlLocked) AlertRed else TextLight,
                            fontSize = 11.sp
                        )
                    }

                    AnimatedContent(
                        targetState = when {
                            owned -> "OWNED"
                            isLvlLocked -> "LOCKED"
                            else -> "BUY"
                        },
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(spring(0.75f, 400f), initialScale = 0.9f))
                                .togetherWith(fadeOut(tween(130)))
                        },
                        label = "prop_action_anim"
                    ) { state ->
                        when (state) {
                            "OWNED" -> AppleSecondaryButton(
                                text = "Во владении",
                                enabled = false,
                                onClick = {},
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.height(36.dp)
                            )
                            "LOCKED" -> Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(AlertRed.copy(alpha = 0.15f))
                                    .border(1.dp, AlertRed.copy(alpha = 0.4f), CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "С Lvl ${property.minLevel}",
                                    color = AlertRed,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            else -> ApplePrimaryButton(
                                text = "Купить",
                                onClick = onBuyClick,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                modifier = Modifier.height(36.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CarShopRow(
    car: CarModel,
    epochKey: String,
    userLvl: Int,
    userPrestige: Int,
    hasDriver: Boolean,
    hasLuxury: Boolean,
    onBuyClick: () -> Unit
) {
    val isPrestigeLocked = userPrestige < car.minPrestige
    val isLvlLocked = userLvl < car.minLevel
    val isLicenseLocked = (car.rarity == Rarity.EPIC && !hasDriver) || (car.rarity == Rarity.LEGENDARY && !hasLuxury)

    val (displayCarName, displayCarEmoji) = com.example.utils.EpochSkinMapper.getItemDisplay(
        epochKey = epochKey,
        baseItemKey = car.key,
        defaultName = car.name,
        defaultEmoji = car.emoji
    )

    AppleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CarBrandLogo(carKey = car.key, modifier = Modifier.size(36.dp))
                        Text(
                            text = displayCarName,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Rarity badge - капсула 11-12px, заливка белый 8%, текст белый 70%
                        Box(
                            modifier = Modifier
                                .infoHint(
                                    title = "Редкость: ${car.rarity.displayName}",
                                    category = "Автомобиль",
                                    description = carRarityExplanation(car.rarity),
                                    icon = Icons.Default.AutoAwesome,
                                    accentColor = AppleAccentBlueLight,
                                    metrics = listOf(
                                        InfoHintMetric("Редкость", car.rarity.displayName, AppleAccentBlueLight),
                                        InfoHintMetric("Класс", car.carClass, Text100)
                                    ),
                                    shape = CircleShape
                                )
                                .clip(CircleShape)
                                .background(White08)
                                .border(0.5.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = car.rarity.displayName,
                                color = Color.White.copy(alpha = 0.70f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        // Class badge - капсула 11-12px, заливка белый 8%, текст белый 70%
                        Box(
                            modifier = Modifier
                                .infoHint(
                                    title = "Класс авто: ${car.carClass}",
                                    category = "Категория",
                                    description = "Класс отражает тип и уровень автомобиля в автосалоне. По классу удобно фильтровать каталог, подбирать машины для коллекции и драг-рейса.",
                                    icon = Icons.Default.DirectionsCar,
                                    accentColor = MoneyGreen,
                                    shape = CircleShape
                                )
                                .clip(CircleShape)
                                .background(White08)
                                .border(0.5.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = car.carClass,
                                color = Color.White.copy(alpha = 0.70f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Text(
                text = car.description,
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Цена:",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 11.sp
                    )
                    Text(
                        text = String.format("%,d $", car.basePrice),
                        color = MoneyGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (car.basePrice >= 100_000_000L) 14.sp else 15.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Requirements info
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Level requirement
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Уровень",
                                tint = if (isLvlLocked) AlertRed else AppleAccentBlueLight,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Lvl ${car.minLevel}",
                                color = if (isLvlLocked) AlertRed else Color.White.copy(alpha = 0.75f),
                                fontSize = 11.sp
                            )
                        }

                        // Prestige requirement (if > 0)
                        if (car.minPrestige > 0) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Престиж",
                                    tint = if (isPrestigeLocked) AlertRed else MoneyGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Пр. ${car.minPrestige}",
                                    color = if (isPrestigeLocked) AlertRed else Color.White.copy(alpha = 0.75f),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = when {
                            isPrestigeLocked -> "PRESTIGE"
                            isLvlLocked -> "LVL"
                            isLicenseLocked -> "LICENSE"
                            else -> "BUY"
                        },
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(spring(0.75f, 400f), initialScale = 0.9f))
                                .togetherWith(fadeOut(tween(130)))
                        },
                        label = "car_action_anim"
                    ) { state ->
                        when (state) {
                            "PRESTIGE" -> Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(AlertRed.copy(alpha = 0.12f))
                                    .border(1.dp, AlertRed.copy(alpha = 0.4f), CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Престиж ${car.minPrestige}",
                                    color = AlertRed,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            "LVL" -> Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(AlertRed.copy(alpha = 0.12f))
                                    .border(1.dp, AlertRed.copy(alpha = 0.4f), CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Lvl ${car.minLevel}",
                                    color = AlertRed,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            "LICENSE" -> Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(AlertRed.copy(alpha = 0.12f))
                                    .border(1.dp, AlertRed.copy(alpha = 0.4f), CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Нет Лицензии",
                                    color = AlertRed,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            else -> ApplePrimaryButton(
                                text = "Купить",
                                onClick = onBuyClick,
                                modifier = Modifier.height(38.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LicenseShopCard(
    name: String,
    description: String,
    price: Long,
    purchased: Boolean,
    onBuyClick: () -> Unit
) {
    val licBorderColor by animateColorAsState(
        targetValue = if (purchased) NeonGreen.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.16f),
        animationSpec = tween(250),
        label = "lic_border"
    )
    AppleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, licBorderColor),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    text = description,
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            AnimatedContent(
                targetState = purchased,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(spring(0.75f, 400f), initialScale = 0.88f))
                        .togetherWith(fadeOut(tween(130)))
                },
                label = "lic_action_anim"
            ) { isPurchased ->
                if (isPurchased) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NeonGreen.copy(alpha = 0.16f))
                            .border(1.dp, NeonGreen.copy(alpha = 0.45f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Куплено",
                            color = NeonGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                } else {
                    ApplePrimaryButton(
                        text = String.format("%,d $", price),
                        onClick = onBuyClick,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FactionShopCard(
    faction: FactionModel,
    currentFactionId: String?,
    userLvl: Int,
    onJoinClick: () -> Unit,
    onLeaveClick: () -> Unit
) {
    val isCurrent = currentFactionId == faction.key
    val isLvlLocked = userLvl < faction.minLevel
    val factionBorderColor by animateColorAsState(
        targetValue = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        else if (isLvlLocked) AlertRed.copy(alpha = 0.4f)
        else Color.White.copy(alpha = 0.16f),
        animationSpec = tween(250),
        label = "faction_border"
    )

    AppleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, factionBorderColor),
        contentPadding = PaddingValues(16.dp)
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
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = faction.name,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                            .border(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CircleShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = faction.tag,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                if (!isCurrent && !isLvlLocked) {
                    Text(
                        text = String.format("%,d $", faction.joinPrice),
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Text(
                text = faction.description,
                color = TextLight,
                fontSize = 12.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Уровень",
                        tint = if (isLvlLocked) AlertRed else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Lvl ${faction.minLevel}",
                        color = if (isLvlLocked) AlertRed else TextLight,
                        fontSize = 11.sp
                    )
                }

                AnimatedContent(
                    targetState = when {
                        isCurrent -> "CURRENT"
                        isLvlLocked -> "LOCKED"
                        else -> "JOIN"
                    },
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(spring(0.75f, 400f), initialScale = 0.9f))
                            .togetherWith(fadeOut(tween(130)))
                    },
                    label = "faction_action_anim"
                ) { state ->
                    when (state) {
                        "CURRENT" -> AppleSecondaryButton(
                            text = "Покинуть",
                            onClick = onLeaveClick,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.height(36.dp)
                        )
                        "LOCKED" -> Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(AlertRed.copy(alpha = 0.15f))
                                .border(1.dp, AlertRed.copy(alpha = 0.4f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "С Lvl ${faction.minLevel}",
                                color = AlertRed,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        else -> ApplePrimaryButton(
                            text = "Вступить",
                            onClick = onJoinClick,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier.height(36.dp)
                        )
                    }
                }
            }
        }
    }
}

// Custom Extension to skip ripple where we want snappy responsive clicks
@Composable
fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier {
    return this.clickable(
        interactionSource = null,
        indication = null,
        onClick = onClick
    )
}

@Composable
fun BusinessProfitCollectCard(
    viewModel: GameViewModel,
    ownedBusinesses: List<OwnedBusiness>
) {
    if (ownedBusinesses.isEmpty()) return

    val userState by viewModel.userState.collectAsState()

    // Ticking timer for real-time profit counting
    var currentTime by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            currentTime = System.currentTimeMillis()
        }
    }

    val summary = viewModel.calculatePendingBusinessProfit(
        businesses = ownedBusinesses,
        state = userState,
        nowMs = currentTime
    )
    val unclaimedProfit = summary.finalProfit
    val totalIncomePerMinute = summary.totalIncomePerMinute

    var showSuccessToast by remember { mutableStateOf("") }
    var showErrorToast by remember { mutableStateOf("") }

    AppleGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Пассивный доход",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (summary.hasCappedBusiness) {
                            "Предприятий: ${ownedBusinesses.size} • Сейф полон (4 ч)"
                        } else {
                            "Предприятий: ${ownedBusinesses.size} • Лимит: 4 ч"
                        },
                        color = if (summary.hasCappedBusiness) GoldAccent else TextMuted,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                        .border(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "+${String.format("%,d", totalIncomePerMinute)} $/мин",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Накопилось прибыли:",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                    Text(
                        text = String.format("%,d $", unclaimedProfit),
                        color = NeonGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                ApplePrimaryButton(
                    text = "Собрать",
                    enabled = unclaimedProfit > 0,
                    onClick = {
                        viewModel.collectBusinessesProfit(
                            onSuccess = { collected ->
                                showSuccessToast = "Вы успешно собрали ${String.format("%,d", collected)} $ прибыли!"
                            },
                            onError = { err ->
                                showErrorToast = err
                            }
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    modifier = Modifier.height(40.dp)
                )
            }
        }
    }

    if (showSuccessToast.isNotEmpty()) {
        GlassDialog(
            onDismissRequest = { showSuccessToast = "" },
            type = GlassDialogType.SUCCESS,
            title = "Прибыль собрана!",
            text = showSuccessToast,
            confirmButton = {
                ApplePrimaryButton(
                    text = "Отлично",
                    onClick = { showSuccessToast = "" },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    if (showErrorToast.isNotEmpty()) {
        GlassDialog(
            onDismissRequest = { showErrorToast = "" },
            type = GlassDialogType.FAILURE,
            title = "Ошибка сбора",
            text = showErrorToast,
            confirmButton = {
                ApplePrimaryButton(
                    text = "ОК",
                    destructive = true,
                    onClick = { showErrorToast = "" },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }
}

@Composable
fun BusinessShopRow(
    business: BusinessModel,
    userLvl: Int,
    owned: Boolean,
    onBuyClick: () -> Unit
) {
    val isLvlLocked = userLvl < business.minLevel
    val bizBorderColor by animateColorAsState(
        targetValue = if (owned) NeonGreen.copy(alpha = 0.45f)
        else if (isLvlLocked) AlertRed.copy(alpha = 0.35f)
        else Color.White.copy(alpha = 0.16f),
        animationSpec = tween(250),
        label = "biz_border"
    )

    AppleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, bizBorderColor),
        contentPadding = PaddingValues(14.dp)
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
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(GlassNicheBackground)
                            .border(0.8.dp, AppleLiquidGlassBorder, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(business.iconEmoji, fontSize = 18.sp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = business.name,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Категория: ${business.category}",
                            color = TextMuted,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                if (owned) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NeonGreen.copy(alpha = 0.16f))
                            .border(0.8.dp, NeonGreen.copy(alpha = 0.5f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "✓ Во владении",
                            color = NeonGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                } else {
                    Text(
                        text = String.format("%,d $", business.basePrice),
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (business.description.isNotEmpty()) {
                Text(
                    text = business.description,
                    color = TextLight,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "+${String.format("%,d", business.incomePerMinute)} $/мин",
                        color = NeonGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Уровень",
                            tint = if (isLvlLocked) AlertRed else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Lvl ${business.minLevel}",
                            color = if (isLvlLocked) AlertRed else TextMuted,
                            fontSize = 10.sp
                        )
                    }

                    AnimatedContent(
                        targetState = when {
                            owned -> "OWNED"
                            isLvlLocked -> "LOCKED"
                            else -> "BUY"
                        },
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(spring(0.75f, 400f), initialScale = 0.9f))
                                .togetherWith(fadeOut(tween(130)))
                        },
                        label = "biz_action_anim"
                    ) { state ->
                        when (state) {
                            "OWNED" -> Spacer(modifier = Modifier.width(1.dp))
                            "LOCKED" -> Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(AlertRed.copy(alpha = 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Закрыто",
                                    color = AlertRed,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            else -> ApplePrimaryButton(
                                text = "Купить",
                                onClick = onBuyClick,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WatchShopRow(
    watch: com.example.ui.WatchModel,
    isOwned: Boolean,
    onBuyClick: () -> Unit
) {
    val watchBorderColor by animateColorAsState(
        targetValue = if (isOwned) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.16f),
        animationSpec = tween(250),
        label = "watch_border"
    )
    AppleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, watchBorderColor),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(GlassNicheBackground)
                            .border(1.dp, if (isOwned) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(watch.emoji, fontSize = 24.sp)
                    }
                    Column {
                        Text(
                            text = watch.name,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Бонус: +${(watch.multiplierBonus * 100).toInt()}% к доходам",
                            color = NeonGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                AnimatedVisibility(
                    visible = isOwned,
                    enter = fadeIn(tween(200)) + scaleIn(spring(0.65f, 400f), initialScale = 0.85f),
                    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "КУПЛЕНО",
                            color = GoldAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Text(
                text = watch.desc,
                color = TextLight,
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Цена:",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                    Text(
                        text = String.format("%,d $", watch.price),
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                AnimatedContent(
                    targetState = isOwned,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(spring(0.75f, 400f), initialScale = 0.9f))
                            .togetherWith(fadeOut(tween(130)))
                    },
                    label = "watch_action_anim"
                ) { ownedNow ->
                    if (!ownedNow) {
                        ApplePrimaryButton(
                            text = "Купить",
                            onClick = onBuyClick,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                            modifier = Modifier.height(38.dp)
                        )
                    } else {
                        AppleSecondaryButton(
                            text = "В коллекции",
                            enabled = false,
                            onClick = {},
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier.height(38.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PropertyTaxCard(
    viewModel: GameViewModel,
    userState: UserState,
    onSuccessMsg: (String) -> Unit,
    onErrorMsg: (String) -> Unit
) {
    val ownedKeys = remember(userState.ownedHouseKey, userState.ownedYachtKey, userState.ownedLuxuryProperties) {
        viewModel.getOwnedPropertyKeys(userState)
    }
    if (ownedKeys.isEmpty()) return

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(userState.lastTaxCheckTimestamp, userState.unpaidPropertyTaxAmount) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val bill = viewModel.calculatePropertyUtilityBill(userState)
    if (bill <= 0L) {
        val secRemaining = viewModel.getUtilityNextBillSeconds(userState, nowMs)
        val mins = (secRemaining / 60L).coerceAtLeast(0L)
        val secs = (secRemaining % 60L).coerceAtLeast(0L)
        AppleGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.2.dp, MoneyGreen.copy(alpha = 0.45f)),
            contentPadding = PaddingValues(16.dp)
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("✅", fontSize = 20.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Коммунальные услуги оплачены",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = if (secRemaining > 0L) {
                                String.format("Следующий счёт через %d:%02d", mins, secs)
                            } else {
                                "Счёт скоро будет сформирован"
                            },
                            color = TextMuted,
                            fontSize = 11.5.sp
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MoneyGreen.copy(alpha = 0.16f))
                        .border(0.8.dp, MoneyGreen.copy(alpha = 0.45f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "0 $",
                        color = MoneyGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        return
    }

    val lightBill = (bill * 0.35).toLong()
    val waterBill = (bill * 0.25).toLong()
    val gasBill = (bill * 0.25).toLong()
    val taxBill = bill - lightBill - waterBill - gasBill

    AppleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            1.4.dp,
            if (userState.propertyTaxWarnings >= 2) Color(0xFFFF4D4D)
            else if (userState.propertyTaxWarnings == 1) Color(0xFFFFB703)
            else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        ),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("📜", fontSize = 22.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Коммунальные Услуги & Налоги",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Свет, вода, газ и налог",
                            color = TextMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val (badgeBg, badgeText, badgeColor) = when (userState.propertyTaxWarnings) {
                    0 -> Triple(Color(0x331B382B), "✅ 0/3", Color(0xFF4EFEA3))
                    1 -> Triple(Color(0x33382F1B), "⚠️ 1/3", Color(0xFFFFB703))
                    else -> Triple(Color(0x444A1818), "🚨 ${userState.propertyTaxWarnings}/3", Color(0xFFFF4D4D))
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(badgeBg)
                        .border(0.8.dp, badgeColor.copy(alpha = 0.45f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("⚡ Свет: ${String.format("%,d", lightBill)} $", color = TextLight, fontSize = 12.sp)
                    Text("💧 Вода: ${String.format("%,d", waterBill)} $", color = TextLight, fontSize = 12.sp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("🔥 Газ: ${String.format("%,d", gasBill)} $", color = TextLight, fontSize = 12.sp)
                    Text("🏛️ Налог: ${String.format("%,d", taxBill)} $", color = TextLight, fontSize = 12.sp)
                }
            }

            AppleGlassNiche(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ИТОГО К ОПЛАТЕ:",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "${String.format("%,d", bill)} $",
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ApplePrimaryButton(
                    text = "💳 Оплатить",
                    onClick = {
                        viewModel.payPropertyTax(
                            onSuccess = { paid ->
                                onSuccessMsg("Коммунальные услуги и налоги оплачены на ${String.format("%,d", paid)} $!")
                            },
                            onError = { err -> onErrorMsg(err) }
                        )
                    },
                    modifier = Modifier.weight(1.15f)
                )

                AppleSecondaryButton(
                    text = "⏳ Отложить",
                    onClick = {
                        viewModel.postponePropertyTax { msg, wasEvicted ->
                            if (wasEvicted) {
                                onErrorMsg(msg)
                            } else {
                                onSuccessMsg(msg)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun MergedAuctionSection(
    viewModel: GameViewModel,
    userState: UserState
) {
    var auctionMode by remember { mutableStateOf("UNIQUE") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AppleSegmentedControl(
            items = listOf(
                "UNIQUE" to "🔥 Лоты 1/1",
                "PLATES" to "🚘 Гос. номера"
            ),
            selectedItem = auctionMode,
            onItemSelected = { auctionMode = it },
            modifier = Modifier.fillMaxWidth()
        )

        val auctionTabKeys = listOf("UNIQUE", "PLATES")
        AnimatedContent(
            targetState = auctionMode,
            transitionSpec = {
                val oldIdx = auctionTabKeys.indexOf(initialState).coerceAtLeast(0)
                val newIdx = auctionTabKeys.indexOf(targetState).coerceAtLeast(0)
                iosTabContentTransition(if (newIdx >= oldIdx) 1 else -1)
            },
            label = "merged_auction_anim"
        ) { mode ->
            if (mode == "UNIQUE") {
                UniqueAuctionSection(viewModel = viewModel, userState = userState)
            } else {
                PlateAuctionSection(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun PlateAuctionSection(
    viewModel: GameViewModel
) {
    val context = LocalContext.current
    val auction by viewModel.activeAuction.collectAsState()
    val auctionLogs by viewModel.auctionLogs.collectAsState()
    val themeAccent = LocalThemeAccentColor.current

    AppleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.65f)),
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "🚘 АУКЦИОН ГОС. НОМЕРОВ",
                color = GoldAccent,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            HorizontalDivider(color = White08)

            AnimatedContent(
                targetState = auction != null && auction!!.isActive,
                transitionSpec = {
                    (fadeIn(tween(220)) + expandVertically(spring(0.84f, 320f)))
                        .togetherWith(fadeOut(tween(150)) + shrinkVertically(tween(180)))
                },
                label = "plate_auction_anim"
            ) { activeNow ->
                val activeAuction = auction
                if (activeNow && activeAuction != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "ТЕКУЩИЙ ЛОТ:",
                            color = Text60,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        LicensePlateView(plate = activeAuction.plateName)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Лидер", color = Text60, fontSize = 10.5.sp)
                                Text(activeAuction.highestBidder, color = MoneyGreen, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Ставка", color = Text60, fontSize = 10.5.sp)
                                Text("${String.format("%,d", activeAuction.currentBid)} $", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Осталось", color = Text60, fontSize = 10.5.sp)
                                Text("${activeAuction.secondsLeft} сек", color = AlertRed, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }

                        ApplePrimaryButton(
                            text = "Сделать ставку +10,000 $",
                            onClick = {
                                viewModel.placeAuctionBid(null) { err ->
                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        AnimatedVisibility(
                            visible = auctionLogs.isNotEmpty(),
                            enter = fadeIn(tween(200)) + expandVertically(),
                            exit = fadeOut(tween(150)) + shrinkVertically()
                        ) {
                            AppleGlassNiche(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("ИСТОРИЯ СТАВОК", color = themeAccent, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                    auctionLogs.take(5).forEach { log ->
                                        Text(log, color = TextLight, fontSize = 11.5.sp)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Подготовка нового коллекционного номера...",
                        color = Text60,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun UniqueAuctionSection(
    viewModel: GameViewModel,
    userState: UserState
) {
    val activeItem by viewModel.selectedUniqueAuctionItem.collectAsState()
    val currentBid by viewModel.uniqueAuctionCurrentBid.collectAsState()
    val highestBidder by viewModel.uniqueAuctionHighestBidder.collectAsState()
    val secondsLeft by viewModel.uniqueAuctionTimeLeft.collectAsState()
    val isActive by viewModel.uniqueAuctionIsActive.collectAsState()
    val logs by viewModel.uniqueAuctionLogs.collectAsState()
    val isUserHighest by viewModel.uniqueAuctionIsUserHighest.collectAsState()

    val wonSet = remember(userState.wonAuctionItems) {
        userState.wonAuctionItems.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    var toastError by remember { mutableStateOf("") }
    var pendingAuctionItem by remember { mutableStateOf<com.example.utils.AuctionItem?>(null) }

    pendingAuctionItem?.let { auctionItem ->
        GlassDialog(
            onDismissRequest = { pendingAuctionItem = null },
            type = GlassDialogType.CONFIRM,
            title = "Запуск аукциона 1/1",
            confirmButton = {
                ApplePrimaryButton(
                    text = "Начать торги",
                    onClick = {
                        pendingAuctionItem = null
                        viewModel.startUniqueAuction(auctionItem, onError = { toastError = it })
                    }
                )
            },
            dismissButton = {
                AppleSecondaryButton(
                    text = "Отмена",
                    onClick = { pendingAuctionItem = null }
                )
            }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Начать торги за уникальный лот «${auctionItem.name}»?",
                    color = Text85,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Стартовая ставка: ${String.format("%,d", auctionItem.startingBid)} $",
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AnimatedVisibility(
            visible = toastError.isNotEmpty(),
            enter = fadeIn(tween(200)) + expandVertically(spring(0.84f, 360f)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
        ) {
            AppleGlassCard(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.6f)),
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = toastError,
                    color = AlertRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        AnimatedVisibility(
            visible = isActive && activeItem != null,
            enter = fadeIn(tween(240)) + expandVertically(spring(0.84f, 320f)),
            exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
        ) {
            activeItem?.let { currentLot ->
                val auctionCardBorder by animateColorAsState(
                    targetValue = if (isUserHighest) NeonGreen.copy(alpha = 0.72f) else GoldAccent.copy(alpha = 0.72f),
                    animationSpec = tween(280),
                    label = "unique_auction_border"
                )
                val timerColor by animateColorAsState(
                    targetValue = if (secondsLeft <= 5) AlertRed else Color.White,
                    animationSpec = tween(240),
                    label = "unique_auction_timer_color"
                )
                val urgentPulse = if (secondsLeft in 1..5 && LocalIsTabActive.current && LocalFxTier.current != FxTier.LITE) {
                    val inf = rememberInfiniteTransition(label = "auction_urgent")
                    inf.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.09f,
                        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                        label = "auction_urgent_scale"
                    ).value
                } else 1f

                AppleGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.5.dp, auctionCardBorder),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(GoldAccent.copy(alpha = 0.16f))
                                    .border(0.8.dp, GoldAccent.copy(alpha = 0.45f), CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("🔥 ПРЯМОЙ ЭФИР АУКЦИОНА 1/1", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.graphicsLayer {
                                    scaleX = urgentPulse
                                    scaleY = urgentPulse
                                }
                            ) {
                                Text("⏱️", fontSize = 15.sp)
                                Text(
                                    text = "00:${if (secondsLeft < 10) "0$secondsLeft" else "$secondsLeft"}",
                                    color = timerColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                            }
                        }

                        Text(
                            text = currentLot.name,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )

                        Text(
                            text = currentLot.description,
                            color = TextMuted,
                            fontSize = 12.sp
                        )

                        AppleGlassNiche(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val leadTextColor by animateColorAsState(
                                    targetValue = if (isUserHighest) NeonGreen else TextMuted,
                                    animationSpec = tween(240),
                                    label = "auction_lead_color"
                                )
                                Text(
                                    text = if (isUserHighest) "👑 ВАША СТАВКА ЛИДИРУЕТ!" else "📈 ТЕКУЩАЯ МАКСИМАЛЬНАЯ СТАВКА",
                                    color = leadTextColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${String.format("%,d", currentBid)} $",
                                    color = GoldAccent,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 25.sp
                                )
                                Text(
                                    text = "Лидер торгов: $highestBidder",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "+50k" to 50000L,
                                "+250k" to 250000L,
                                "+1M" to 1000000L
                            ).forEach { (label, amount) ->
                                ApplePrimaryButton(
                                    text = label,
                                    onClick = {
                                        viewModel.placeUniqueAuctionBid(amount, onError = { toastError = it })
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f).height(40.dp)
                                )
                            }
                        }

                        AppleGlassNiche(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 130.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            val logListState = androidx.compose.foundation.lazy.rememberLazyListState()
                            LazyColumn(
                                state = logListState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScrollEdgeFade(logListState, topFade = 14.dp, bottomFade = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                itemsIndexed(logs, key = { idx, _ -> idx }) { _, log ->
                                    Text(text = log, color = TextLight, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = "🏛️ Уникальные Лоты (Win-Once 1/1)",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )

        val sortedAuctionItems = remember { GameData.uniqueAuctionItems.sortedBy { it.startingBid } }
        sortedAuctionItems.forEach { item ->
            val isWon = wonSet.contains(item.id)
            val lotBorderColor by animateColorAsState(
                targetValue = if (isWon) NeonGreen.copy(alpha = 0.35f) else GoldAccent.copy(alpha = 0.45f),
                animationSpec = tween(250),
                label = "lot_border"
            )

            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, lotBorderColor),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = item.name,
                            color = if (isWon) TextMuted else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = item.description,
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "Старт: ${String.format("%,d", item.startingBid)} $",
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    AnimatedContent(
                        targetState = isWon,
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(spring(0.75f, 400f), initialScale = 0.88f))
                                .togetherWith(fadeOut(tween(130)))
                        },
                        label = "lot_action_anim"
                    ) { won ->
                        if (won) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(NeonGreen.copy(alpha = 0.16f))
                                    .border(0.8.dp, NeonGreen.copy(alpha = 0.45f), CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("🏆 1/1", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, softWrap = false)
                            }
                        } else {
                            ApplePrimaryButton(
                                text = "🔥 Торги",
                                enabled = !isActive,
                                onClick = {
                                    if (item.startingBid >= 25_000L) {
                                        pendingAuctionItem = item
                                    } else {
                                        viewModel.startUniqueAuction(item, onError = { toastError = it })
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.height(38.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
