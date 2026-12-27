package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.Text100
import com.example.ui.theme.Text60
import com.example.ui.theme.Text85
import com.example.utils.Rarity

data class InfoHintMetric(
    val label: String,
    val value: String,
    val valueColor: Color? = null
)

data class InfoHintData(
    val id: Long = System.nanoTime(),
    val title: String,
    val category: String? = null,
    val description: String,
    val icon: ImageVector = Icons.Filled.Info,
    val accentColor: Color? = null,
    val metrics: List<InfoHintMetric> = emptyList()
)

class InfoHintController {
    var currentHint by mutableStateOf<InfoHintData?>(null)
        private set

    fun show(
        title: String,
        description: String,
        category: String? = null,
        icon: ImageVector = Icons.Filled.Info,
        accentColor: Color? = null,
        metrics: List<InfoHintMetric> = emptyList()
    ) {
        currentHint = InfoHintData(
            id = System.nanoTime(),
            title = title,
            category = category,
            description = description,
            icon = icon,
            accentColor = accentColor,
            metrics = metrics
        )
    }

    fun dismiss() {
        currentHint = null
    }
}

val LocalInfoHintController = staticCompositionLocalOf<InfoHintController?> { null }

@Composable
fun rememberInfoHintController(): InfoHintController = remember { InfoHintController() }

/**
 * Makes any non-clickable badge, chip, icon, or label smoothly open a Liquid Glass explanation card.
 */
fun Modifier.infoHint(
    title: String,
    description: String,
    category: String? = null,
    icon: ImageVector = Icons.Filled.Info,
    accentColor: Color? = null,
    metrics: List<InfoHintMetric> = emptyList(),
    shape: Shape = RoundedCornerShape(10.dp),
    enforceMinTouchTarget: Boolean = true
): Modifier = composed {
    val controller = LocalInfoHintController.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val base = if (enforceMinTouchTarget) this.minimumInteractiveComponentSize() else this
    base
        .clip(shape)
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            controller?.show(
                title = title,
                description = description,
                category = category,
                icon = icon,
                accentColor = accentColor,
                metrics = metrics
            )
        }
}

/**
 * Shared friendly Russian explanation for car rarities across Profile and Shop.
 */
fun carRarityExplanation(rarity: Rarity): String = when (rarity) {
    Rarity.COMMON -> "Обычный автомобиль — отличный выбор для старта, недорогой в обслуживании и тюнинге."
    Rarity.RARE -> "Редкая модель с повышенной стоимостью, стильным статусом и более выгодными гонками."
    Rarity.EPIC -> "Эпический суперкар: заметно повышает общую стоимость имущества и отлично выступает в драг-рейсе."
    Rarity.LEGENDARY -> "Легендарная техника, которая редко встречается в кейсах, даёт рекордную цену и максимальный престиж."
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlassInfoHintOverlay(
    controller: InfoHintController,
    modifier: Modifier = Modifier
) {
    val hint = controller.currentHint
    val visible = hint != null
    val fallbackAccent = LocalThemeAccentColor.current

    BackHandler(enabled = visible) {
        controller.dismiss()
    }

    // Keep the last hint around during exit animation so content doesn't vanish mid-slide
    var displayedHint by remember { mutableStateOf(hint) }
    if (hint != null) {
        displayedHint = hint
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(85f),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Soft translucent tap-to-dismiss scrim
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBackground.copy(alpha = 0.44f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { controller.dismiss() }
                    )
            )
        }

        // Smooth spring floating Liquid Glass popover card
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(190)) +
                slideInVertically(
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = 380f
                    ),
                    initialOffsetY = { it / 2 + 48 }
                ) +
                scaleIn(
                    initialScale = 0.92f,
                    animationSpec = spring(
                        dampingRatio = 0.80f,
                        stiffness = 380f
                    )
                ),
            exit = fadeOut(tween(150)) +
                slideOutVertically(
                    animationSpec = tween(160),
                    targetOffsetY = { it / 2 + 32 }
                ) +
                scaleOut(
                    targetScale = 0.94f,
                    animationSpec = tween(150)
                )
        ) {
            val data = displayedHint ?: return@AnimatedVisibility
            val accent = data.accentColor ?: fallbackAccent
            val cardShape = RoundedCornerShape(26.dp)

            Surface(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, bottom = 92.dp)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .clip(cardShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {} // Swallow taps inside card
                    )
                    .testTag("info_hint_card"),
                shape = cardShape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = 1.15.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.42f),
                            accent.copy(alpha = 0.48f),
                            Color.White.copy(alpha = 0.14f)
                        )
                    )
                ),
                shadowElevation = 18.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xE8171C2B),
                                    Color(0xF00E121D)
                                )
                            )
                        )
                        .drawBehind {
                            // Subtle top radial glow matching the tapped element's accent
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accent.copy(alpha = 0.24f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.22f, 0f),
                                    radius = size.width * 0.68f
                                ),
                                radius = size.width * 0.68f,
                                center = Offset(size.width * 0.22f, 0f)
                            )
                            // Specular Liquid Glass top edge sheen
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.55f),
                                        accent.copy(alpha = 0.50f),
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(size.width * 0.12f, 1.5f),
                                end = Offset(size.width * 0.88f, 1.5f),
                                strokeWidth = 1.4f
                            )
                        }
                        .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top grabber indicator
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(end = 6.dp)
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f))
                        )

                        // Header row: glowing icon tile + title/category + close button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                accent.copy(alpha = 0.30f),
                                                accent.copy(alpha = 0.12f)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = accent.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(14.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = data.icon,
                                    contentDescription = data.title,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (!data.category.isNullOrBlank()) {
                                    Text(
                                        text = data.category.uppercase(),
                                        color = accent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.9.sp,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = data.title,
                                    color = Text100,
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 20.sp
                                )
                            }

                            IconButton(
                                onClick = { controller.dismiss() },
                                modifier = Modifier.testTag("info_hint_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Закрыть подсказку",
                                    tint = Text60,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Explanation text
                        Text(
                            text = data.description,
                            color = Text85,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(end = 6.dp)
                        )

                        // Optional metric chips
                        if (data.metrics.isNotEmpty()) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                data.metrics.forEach { metric ->
                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(Color.White.copy(alpha = 0.07f))
                                            .border(
                                                0.8.dp,
                                                Color.White.copy(alpha = 0.14f),
                                                RoundedCornerShape(13.dp)
                                            )
                                            .padding(horizontal = 11.dp, vertical = 7.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = metric.label,
                                            color = Text60,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = metric.value,
                                            color = metric.valueColor ?: Text100,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        // Clean confirm button
                        ApplePrimaryButton(
                            text = "Понятно",
                            onClick = { controller.dismiss() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 6.dp)
                                .testTag("info_hint_ok_button")
                        )
                    }
                }
            }
        }
    }
}
