package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserState
import com.example.ui.GameViewModel
import com.example.ui.theme.*
import com.example.utils.EnergyCatalog

@Composable
fun EnergyShopDialog(
    viewModel: GameViewModel,
    userState: UserState,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val maxEnergy = 100 + userState.level * 5
    val energyRatio = (userState.energy.toFloat() / maxEnergy.toFloat()).coerceIn(0f, 1f)
    val themeAccent = LocalThemeAccentColor.current

    GlassDialog(
        onDismissRequest = onDismissRequest,
        type = GlassDialogType.NEUTRAL,
        icon = {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(GoldAccent.copy(alpha = 0.16f))
                    .border(1.dp, GoldAccent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = "Магазин энергии",
                    tint = GoldAccent,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = "⚡ БУСТЕРЫ ЭНЕРГИИ",
        confirmButton = {
            ApplePrimaryButton(
                text = "Закрыть",
                onClick = onDismissRequest,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("close_energy_shop_btn")
            )
        }
    ) {
        val energyScrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 440.dp)
                .verticalScrollEdgeFade(energyScrollState, topFade = 18.dp, bottomFade = 30.dp)
                .verticalScroll(energyScrollState),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppleGlassNiche(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val animatedEnergyRatio by animateFloatAsState(
                        targetValue = energyRatio.coerceAtLeast(0.02f),
                        animationSpec = spring(dampingRatio = 0.80f, stiffness = 280f),
                        label = "energy_dialog_ratio"
                    )
                    val energyTextColor by animateColorAsState(
                        targetValue = if (userState.energy > maxEnergy) Color(0xFF00F5D4) else Color.White,
                        animationSpec = Motion.smoothSpec(),
                        label = "energy_dialog_text_color"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Энергия: ${userState.energy}/$maxEnergy ⚡",
                            color = energyTextColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "${String.format("%,d", userState.balance).replace(',', ' ')} $",
                            color = MoneyGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = animatedEnergyRatio
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                }
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(GoldAccent, themeAccent.lighten(0.2f))
                                    )
                                )
                        )
                    }
                }
            }

            val overchargePurchases by viewModel.overchargePurchaseCount.collectAsState()
            EnergyCatalog.items.forEach { item ->
                val actualPrice = viewModel.getEnergyBoostPrice(item, userState)
                val overchargeStep = if (item.allowOvercharge) viewModel.getEnergyOverchargeStep(userState) else 0
                val overchargeMult = if (item.allowOvercharge) viewModel.getEnergyOverchargeMultiplier(userState) else 1.0
                val canAfford = userState.balance >= actualPrice
                val isBlockedByFull = !item.allowOvercharge && userState.energy >= maxEnergy
                val priceStr = String.format("%,d", actualPrice).replace(',', ' ')
                val itemBorderColor by animateColorAsState(
                    targetValue = if (canAfford && !isBlockedByFull) GoldAccent.copy(alpha = 0.34f) else GlassNicheBorder,
                    animationSpec = Motion.smoothSpec(),
                    label = "energy_item_border_${item.key}"
                )

                AppleGlassNiche(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    borderColor = itemBorderColor,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GoldAccent.copy(alpha = 0.14f))
                                .border(1.dp, GoldAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = item.emoji, fontSize = 20.sp)
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item.name,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(SkyBlue.copy(alpha = 0.18f))
                                        .border(0.7.dp, SkyBlue.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = item.badgeText,
                                        color = SkyBlue,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Text(
                                text = item.description,
                                color = TextMuted,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (item.allowOvercharge) {
                                val multLabel = String.format(java.util.Locale.US, "×%.2f", overchargeMult)
                                Text(
                                    text = if (overchargeStep > 0 || overchargePurchases > 0) {
                                        "Наценка сверх макс. (ур. $overchargeStep • $multLabel) — растёт с каждой покупкой"
                                    } else {
                                        "Каждая покупка сверх максимума повышает цену"
                                    },
                                    color = if (overchargeStep > 0) AttentionOrange else GoldAccent.copy(alpha = 0.85f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    lineHeight = 12.sp
                                )
                            }
                        }

                        ApplePrimaryButton(
                            text = "$priceStr $",
                            enabled = canAfford && !isBlockedByFull,
                            onClick = {
                                viewModel.buyEnergyBoost(
                                    item = item,
                                    onSuccess = { newEnergy ->
                                        Toast.makeText(
                                            context,
                                            "${item.emoji} ${item.name} куплен! Энергия: $newEnergy ⚡",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    onError = { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    }
                                )
                            },
                            fontSize = 11.sp,
                            minHeight = 40.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("buy_energy_${item.key}")
                        )
                    }
                }
            }
        }
    }
}
