package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserState
import com.example.ui.GameViewModel
import com.example.ui.theme.*

@Composable
fun BankDialog(
    viewModel: GameViewModel,
    userState: UserState,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf("DEPOSIT") } // DEPOSIT, LOAN, OVERVIEW
    var customDepositAmount by remember { mutableStateOf("") }
    var customWithdrawAmount by remember { mutableStateOf("") }

    val pendingInterest = viewModel.calculatePendingBankInterest(userState)
    val maxLoanLimit = userState.level * 150000L
    val availableLoan = (maxLoanLimit - userState.bankLoan).coerceAtLeast(0L)

    val themeAccent = LocalThemeAccentColor.current

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val bankScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.90f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
        label = "bank_scale"
    )
    val bankAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(220),
        label = "bank_alpha"
    )

    ModalOverlay(onDismissRequest = onDismissRequest) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.40f * bankAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                )
                .systemBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.90f)
                    .padding(vertical = 10.dp)
                    .graphicsLayer {
                        scaleX = bankScale
                        scaleY = bankScale
                        alpha = bankAlpha
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0xC2080E1E))
                    .border(
                        BorderStroke(
                            1.2.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.52f),
                                    themeAccent.copy(alpha = 0.36f),
                                    Color.White.copy(alpha = 0.14f)
                                )
                            )
                        ),
                        RoundedCornerShape(30.dp)
                    )
                    .drawBehind {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(themeAccent.copy(alpha = 0.16f), Color.Transparent),
                                startY = 0f,
                                endY = size.height * 0.28f
                            )
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.35f),
                            start = androidx.compose.ui.geometry.Offset(18f, 1f),
                            end = androidx.compose.ui.geometry.Offset(size.width - 18f, 1f),
                            strokeWidth = 1.5f
                        )
                    }
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0x55121D36),
                                Color(0x440A1020),
                                Color(0x55060912)
                            )
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // iOS Grabber
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 36.dp, height = 4.5.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(Color.White.copy(alpha = 0.3f))
                )

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Color(0x33FFFFFF))
                                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🏦", fontSize = 22.sp)
                        }
                        Column {
                            Text(
                                text = "FORTUNE BANK",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "Apple Pay & Private Wealth Management",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Apple circular glass close button (48.dp touch target)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .liquidPress(onClick = onDismissRequest, shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0x33FFFFFF))
                                .border(1.dp, Color(0x33FFFFFF), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Закрыть банк",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Balance summary Apple Glass niche
                AppleGlassNiche(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Наличные:", color = TextMuted, fontSize = 11.sp)
                            Text(
                                text = String.format("%,d $", userState.balance),
                                color = AppleSystemGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("На депозите:", color = TextMuted, fontSize = 11.sp)
                            Text(
                                text = String.format("%,d $", userState.bankDeposit),
                                color = AppleSystemYellow,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                // Apple Segmented Control Tab Selector
                AppleSegmentedControl(
                    items = listOf(
                        "DEPOSIT" to "💰 Вклад",
                        "LOAN" to "💳 Кредит",
                        "OVERVIEW" to "📊 Активы"
                    ),
                    selectedItem = activeTab,
                    onItemSelected = { activeTab = it },
                    modifier = Modifier.fillMaxWidth()
                )

                val bankTabOrder = listOf("DEPOSIT", "LOAN", "OVERVIEW")
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        val oldIdx = bankTabOrder.indexOf(initialState).coerceAtLeast(0)
                        val newIdx = bankTabOrder.indexOf(targetState).coerceAtLeast(0)
                        iosTabContentTransition(if (newIdx >= oldIdx) 1 else -1)
                    },
                    modifier = Modifier.weight(1f),
                    label = "bank_tab_anim"
                ) { targetTab ->
                val tabScrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScrollEdgeFade(tabScrollState, topFade = 18.dp, bottomFade = 28.dp)
                        .verticalScroll(tabScrollState),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (targetTab == "DEPOSIT") {
                        // 1. Accrued Interest Card
                        AppleGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val pendingColor by animateColorAsState(
                                        targetValue = if (pendingInterest > 0) NeonGreen else TextLight,
                                        animationSpec = Motion.smoothSpec(),
                                        label = "bank_interest_color"
                                    )
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Начисленные проценты:", color = TextMuted, fontSize = 12.sp)
                                        Text(
                                            text = "+${String.format("%,d", pendingInterest)} $",
                                            color = pendingColor,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 18.sp
                                        )
                                    }
                                    ApplePrimaryButton(
                                        text = "Собрать",
                                        enabled = pendingInterest > 0L,
                                        onClick = {
                                            viewModel.collectBankInterest(
                                                onSuccess = { interest ->
                                                    Toast.makeText(context, "Начислено на депозит: +${String.format("%,d", interest)} $", Toast.LENGTH_SHORT).show()
                                                },
                                                onError = { err ->
                                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                }
                                            )
                                        },
                                        fontSize = 12.sp,
                                        minHeight = 38.dp,
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }
                                Text(
                                    text = "⚡ Ставка: 0.05% в минуту на весь остаток вклада (до 20% в сутки). Проценты начисляются в реальном времени.",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        // 2. Deposit Funds
                        AppleGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Пополнение депозита", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(10000L to "10K", 100000L to "100K", 1000000L to "1M").forEach { (amt, label) ->
                                        BankPresetGlassChip(
                                            label = label,
                                            accent = GoldAccent,
                                            filled = false,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                viewModel.depositToBank(
                                                    amount = amt,
                                                    onSuccess = { Toast.makeText(context, "Внесено $label!", Toast.LENGTH_SHORT).show() },
                                                    onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                                )
                                            }
                                        )
                                    }
                                    BankPresetGlassChip(
                                        label = "Всё $",
                                        accent = themeAccent,
                                        filled = true,
                                        modifier = Modifier.weight(1.1f),
                                        onClick = {
                                            if (userState.balance > 0L) {
                                                viewModel.depositToBank(
                                                    amount = userState.balance,
                                                    onSuccess = { Toast.makeText(context, "Внесено всё!", Toast.LENGTH_SHORT).show() },
                                                    onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                                )
                                            } else {
                                                Toast.makeText(context, "У вас нет наличных!", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = customDepositAmount,
                                        onValueChange = { if (it.length <= 14 && it.all { ch -> ch.isDigit() }) customDepositAmount = it },
                                        placeholder = { Text("Сумма...", color = TextMuted, fontSize = 12.sp) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = GlassNicheBackground,
                                            unfocusedContainerColor = GlassNicheBackground,
                                            focusedBorderColor = themeAccent,
                                            unfocusedBorderColor = GlassNicheBorder,
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White
                                        )
                                    )
                                    ApplePrimaryButton(
                                        text = "Внести",
                                        onClick = {
                                            val amt = customDepositAmount.toLongOrNull() ?: 0L
                                            if (amt > 0L) {
                                                viewModel.depositToBank(
                                                    amount = amt,
                                                    onSuccess = {
                                                        customDepositAmount = ""
                                                        Toast.makeText(context, "Депозит пополнен!", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                                )
                                            }
                                        },
                                        fontSize = 12.sp,
                                        minHeight = 46.dp,
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        // 3. Withdraw Funds
                        AppleGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Снятие средств со счёта", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(10000L to "10K", 100000L to "100K", 1000000L to "1M").forEach { (amt, label) ->
                                        BankPresetGlassChip(
                                            label = label,
                                            accent = Color.White,
                                            filled = false,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                viewModel.withdrawFromBank(
                                                    amount = amt,
                                                    onSuccess = { Toast.makeText(context, "Снято $label!", Toast.LENGTH_SHORT).show() },
                                                    onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                                )
                                            }
                                        )
                                    }
                                    BankPresetGlassChip(
                                        label = "Всё",
                                        accent = themeAccent,
                                        filled = true,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            if (userState.bankDeposit > 0L) {
                                                viewModel.withdrawFromBank(
                                                    amount = userState.bankDeposit,
                                                    onSuccess = { Toast.makeText(context, "Снят весь депозит!", Toast.LENGTH_SHORT).show() },
                                                    onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                                )
                                            } else {
                                                Toast.makeText(context, "На депозите нет средств!", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = customWithdrawAmount,
                                        onValueChange = { if (it.length <= 14 && it.all { ch -> ch.isDigit() }) customWithdrawAmount = it },
                                        placeholder = { Text("Сумма...", color = TextMuted, fontSize = 12.sp) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = GlassNicheBackground,
                                            unfocusedContainerColor = GlassNicheBackground,
                                            focusedBorderColor = themeAccent,
                                            unfocusedBorderColor = GlassNicheBorder,
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White
                                        )
                                    )
                                    AppleSecondaryButton(
                                        text = "Снять",
                                        onClick = {
                                            val amt = customWithdrawAmount.toLongOrNull() ?: 0L
                                            if (amt > 0L) {
                                                viewModel.withdrawFromBank(
                                                    amount = amt,
                                                    onSuccess = {
                                                        customWithdrawAmount = ""
                                                        Toast.makeText(context, "Средства сняты на наличный баланс!", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                                )
                                            }
                                        },
                                        fontSize = 12.sp,
                                        minHeight = 46.dp,
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (targetTab == "LOAN") {
                        val loanCardBorderColor by animateColorAsState(
                            targetValue = if (userState.bankLoan > 0L) AlertRed.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.24f),
                            animationSpec = Motion.smoothSpec(),
                            label = "bank_loan_border"
                        )
                        val loanAmountColor by animateColorAsState(
                            targetValue = if (userState.bankLoan > 0L) AlertRed else NeonGreen,
                            animationSpec = Motion.smoothSpec(),
                            label = "bank_loan_amount_color"
                        )
                        AppleGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            borderColor = loanCardBorderColor
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Текущий кредитный долг:", color = TextMuted, fontSize = 12.sp)
                                        Text(
                                            text = String.format("%,d $", userState.bankLoan),
                                            color = loanAmountColor,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 18.sp
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Кредитный лимит:", color = TextMuted, fontSize = 11.sp)
                                        Text(
                                            text = String.format("%,d $", maxLoanLimit),
                                            color = GoldAccent,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }

                                HorizontalDivider(color = White08, thickness = 0.5.dp)

                                Text(
                                    text = "Доступно для оформления: ${String.format("%,d", availableLoan)} $",
                                    color = TextLight,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = "ℹ️ Комиссия банка: фиксированные 15% к телу займа при выдаче. Лимит растет с каждым уровнем персонажа.",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        AppleGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Оформить экспресс-займ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(50000L to "+50K", 150000L to "+150K", 500000L to "+500K").forEach { (amt, label) ->
                                        BankPresetGlassChip(
                                            label = label,
                                            accent = Color.White,
                                            filled = false,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                viewModel.takeBankLoan(
                                                    amount = amt,
                                                    onSuccess = { Toast.makeText(context, "Кредит $label одобрен и зачислен!", Toast.LENGTH_SHORT).show() },
                                                    onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                                )
                                            }
                                        )
                                    }
                                }

                                ApplePrimaryButton(
                                    text = "Взять максимум (${String.format("%,d", availableLoan)} $)",
                                    onClick = {
                                        if (availableLoan > 0L) {
                                            viewModel.takeBankLoan(
                                                amount = availableLoan,
                                                onSuccess = { Toast.makeText(context, "Максимальный займ одобрен!", Toast.LENGTH_SHORT).show() },
                                                onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                            )
                                        } else {
                                            Toast.makeText(context, "Лимит исчерпан!", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    fontSize = 12.sp
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = userState.bankLoan > 0L,
                            enter = fadeIn(Motion.smoothSpec()) + expandVertically(Motion.smoothSpec()),
                            exit = fadeOut(Motion.snappySpec()) + shrinkVertically(Motion.smoothSpec())
                        ) {
                            AppleGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                borderColor = AlertRed.copy(alpha = 0.45f)
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Погашение задолженности", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AppleSecondaryButton(
                                            text = "Погасить 50K",
                                            onClick = {
                                                viewModel.repayBankLoan(
                                                    amount = 50000L,
                                                    onSuccess = { Toast.makeText(context, "Погашено 50,000 $!", Toast.LENGTH_SHORT).show() },
                                                    onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                                )
                                            },
                                            modifier = Modifier.weight(1f),
                                            fontSize = 12.sp
                                        )
                                        ApplePrimaryButton(
                                            text = "Закрыть всё",
                                            onClick = {
                                                viewModel.repayBankLoan(
                                                    amount = userState.bankLoan,
                                                    onSuccess = { Toast.makeText(context, "Кредит полностью закрыт!", Toast.LENGTH_SHORT).show() },
                                                    onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                                )
                                            },
                                            modifier = Modifier.weight(1f),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (targetTab == "OVERVIEW") {
                        val totalPropertyVal = viewModel.calculateTotalPropertyValue()
                        val netWorth = userState.balance + userState.bankDeposit + totalPropertyVal - userState.bankLoan

                        AppleGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            borderColor = GoldAccent.copy(alpha = 0.45f)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Финансовый Портфель & Капитал", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)

                                HorizontalDivider(color = White08, thickness = 0.5.dp)

                                val loanObligationColor by animateColorAsState(
                                    targetValue = if (userState.bankLoan > 0L) AlertRed else TextMuted,
                                    animationSpec = Motion.smoothSpec(),
                                    label = "bank_obligation_color"
                                )
                                val netWorthColor by animateColorAsState(
                                    targetValue = if (netWorth >= 0L) NeonGreen else AlertRed,
                                    animationSpec = Motion.smoothSpec(),
                                    label = "bank_net_worth_color"
                                )

                                FinancialRow(label = "💵 Наличные средства", value = userState.balance, color = NeonGreen)
                                FinancialRow(label = "🏦 Депозит в банке", value = userState.bankDeposit, color = GoldAccent)
                                FinancialRow(label = "🏎️ Автопарк и недвижимость", value = totalPropertyVal, color = SkyBlue)
                                FinancialRow(label = "💳 Кредитные обязательства", value = -userState.bankLoan, color = loanObligationColor)

                                HorizontalDivider(color = Color.White.copy(alpha = 0.14f), thickness = 1.dp)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Чистый капитал",
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Net Worth",
                                            color = TextMuted,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 10.5.sp,
                                            maxLines = 1
                                        )
                                    }
                                    val netWorthText = String.format("%,d $", netWorth).replace(',', ' ')
                                    Text(
                                        text = netWorthText,
                                        color = netWorthColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = if (netWorthText.length >= 16) 13.sp else 14.5.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        textAlign = TextAlign.End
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
private fun BankPresetGlassChip(
    label: String,
    accent: Color,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .liquidPress(onClick = onClick, shape = CircleShape)
            .clip(CircleShape)
            .background(
                if (filled) {
                    Brush.verticalGradient(listOf(accent.lighten(0.12f), accent.darken(0.32f)))
                } else {
                    Brush.verticalGradient(listOf(Color(0x28FFFFFF), Color(0x14FFFFFF)))
                }
            )
            .border(
                1.dp,
                if (filled) accent.lighten(0.30f).copy(alpha = 0.7f) else accent.copy(alpha = 0.42f),
                CircleShape
            )
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (filled) getDynamicOnButtonTextColor(accent) else Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FinancialRow(
    label: String,
    value: Long,
    color: Color
) {
    val valueText = String.format("%,d $", value).replace(',', ' ')
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = TextMuted,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valueText,
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = if (valueText.length >= 16) 11.5.sp else 12.5.sp,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.End
        )
    }
}
