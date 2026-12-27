package com.example.utils

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OwnedNft
import com.example.data.UserState
import com.example.ui.components.LocalThemeAccentColor
import com.example.ui.components.blendWith
import com.example.ui.components.lighten
import com.example.ui.components.realBackdropBlur
import com.example.ui.theme.AppleAccentBlue
import com.example.ui.theme.AppleAccentBlueLight
import com.example.ui.theme.FxTier
import com.example.ui.theme.LocalFxTier
import com.example.ui.theme.Text100
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class AvatarFrameCosmetic(
    val key: String,
    val title: String,
    val description: String,
    val minLevel: Int,
    val minPrestige: Int,
    val colors: List<Color>,
    val glowColor: Color,
    val badgeIcon: String,
    val animatedRotation: Boolean = true,
    val adminOnly: Boolean = false,
    val dualRing: Boolean = false
)

data class NickEffectCosmetic(
    val key: String,
    val title: String,
    val description: String,
    val minLevel: Int,
    val minPrestige: Int,
    val gradientColors: List<Color>,
    val animatedShimmer: Boolean = true,
    val adminOnly: Boolean = false
)

data class BannerThemeCosmetic(
    val key: String,
    val title: String,
    val description: String,
    val minLevel: Int,
    val minPrestige: Int,
    val baseColors: List<Color>,
    val accentColor: Color,
    val adminOnly: Boolean = false,
    val secondaryAccent: Color = accentColor
)

data class StatusBadgeCosmetic(
    val key: String,
    val title: String,
    val badgeText: String,
    val description: String,
    val icon: String,
    val colors: List<Color>,
    val glowColor: Color,
    val minLevel: Int,
    val minPrestige: Int,
    val adminOnly: Boolean = false
)

data class AvatarAuraCosmetic(
    val key: String,
    val title: String,
    val description: String,
    val ringColors: List<Color>,
    val glowColor: Color,
    val bubbleAccent: Color,
    val minLevel: Int,
    val minPrestige: Int,
    val adminOnly: Boolean = false
)

data class ProfileStylePreset(
    val key: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val frameKey: String?,
    val nickEffectKey: String?,
    val bannerThemeKey: String?,
    val statusBadgeKey: String?,
    val avatarAuraKey: String?,
    val minLevel: Int,
    val minPrestige: Int,
    val accentColor: Color,
    val adminOnly: Boolean = false
)

data class FloatingCollectibleItem(
    val id: String,
    val icon: String,
    val label: String,
    val rarityColor: Color,
    val isNft: Boolean,
    val detailText: String = "",
    val rarityLabel: String = ""
)

object ProfileCosmeticsCatalog {
    val frames = listOf(
        AvatarFrameCosmetic(
            key = "GLASS_FROST",
            title = "Жидкое стекло",
            description = "Прозрачное кольцо с мягким голубым переливом.",
            minLevel = 1,
            minPrestige = 0,
            colors = listOf(Color.White.copy(alpha = 0.9f), Color(0xFF5AC8FA), Color(0xFF0A84FF), Color.White.copy(alpha = 0.7f)),
            glowColor = Color(0xFF5AC8FA),
            badgeIcon = "❄"
        ),
        AvatarFrameCosmetic(
            key = "LIQUID_MERCURY",
            title = "Жидкая ртуть",
            description = "Гладкое зеркально-хромированное стекло с водяным бликом.",
            minLevel = 1,
            minPrestige = 0,
            colors = listOf(Color.White, Color(0xFFA9C9FF), Color(0xFF64D2FF), Color(0xFFE5F0FF), Color.White),
            glowColor = Color(0xFFA9C9FF),
            badgeIcon = "💧",
            dualRing = true
        ),
        AvatarFrameCosmetic(
            key = "CELESTIAL_STAR",
            title = "Звёздный сапфир",
            description = "Небесно-сапфировая премиум-рамка с золотым акцентом.",
            minLevel = 2,
            minPrestige = 0,
            colors = listOf(Color(0xFF5AC8FA), Color(0xFF0A84FF), Color(0xFFFFD60A), Color(0xFF64D2FF), Color(0xFF5AC8FA)),
            glowColor = Color(0xFF5AC8FA),
            badgeIcon = "★",
            dualRing = true
        ),
        AvatarFrameCosmetic(
            key = "AURORA_BOREALIS",
            title = "Северное сияние",
            description = "Плавный перелив бирюзы, индиго и розового неона.",
            minLevel = 3,
            minPrestige = 0,
            colors = listOf(Color(0xFF00F5D4), Color(0xFF5E5CE6), Color(0xFFFF375F), Color(0xFF00F5D4)),
            glowColor = Color(0xFF5E5CE6),
            badgeIcon = "✦"
        ),
        AvatarFrameCosmetic(
            key = "SAKURA_SILK",
            title = "Сакура Шёлк",
            description = "Воздушный розово-персиковый ореол с хрустальным свечением.",
            minLevel = 4,
            minPrestige = 0,
            colors = listOf(Color(0xFFFFB3D1), Color(0xFFFF5C8A), Color(0xFFBF5AF2), Color(0xFFFFE5F0), Color(0xFFFFB3D1)),
            glowColor = Color(0xFFFF5C8A),
            badgeIcon = "🌸",
            dualRing = true
        ),
        AvatarFrameCosmetic(
            key = "BIOLUMINESCENT_WAVE",
            title = "Биолюминесценция",
            description = "Сияние глубокого океана и неонового аквамарина.",
            minLevel = 5,
            minPrestige = 0,
            colors = listOf(Color(0xFF00F5D4), Color(0xFF00B4D8), Color(0xFF0077B6), Color(0xFF90E0EF), Color(0xFF00F5D4)),
            glowColor = Color(0xFF00F5D4),
            badgeIcon = "🫧",
            dualRing = true
        ),
        AvatarFrameCosmetic(
            key = "EMERALD_PULSE",
            title = "Изумрудный импульс",
            description = "Энергичное мятно-изумрудное кольцо успеха.",
            minLevel = 6,
            minPrestige = 0,
            colors = listOf(Color(0xFF30D158), Color(0xFF64D2FF), Color(0xFF00C7BE), Color(0xFF30D158)),
            glowColor = Color(0xFF30D158),
            badgeIcon = "◈"
        ),
        AvatarFrameCosmetic(
            key = "OPAL_MIRAGE",
            title = "Опаловый мираж",
            description = "Двойной перламутровый ободок с мягким голографическим блеском.",
            minLevel = 7,
            minPrestige = 0,
            colors = listOf(Color(0xFFF3E5F5), Color(0xFF80D8FF), Color(0xFFFF80AB), Color(0xFFB2DFDB), Color(0xFFF3E5F5)),
            glowColor = Color(0xFF80D8FF),
            badgeIcon = "🔮",
            dualRing = true
        ),
        AvatarFrameCosmetic(
            key = "FROST_DIAMOND",
            title = "Ледяной алмаз",
            description = "Чистый зимний кристалл с морозным блеском.",
            minLevel = 8,
            minPrestige = 0,
            colors = listOf(Color(0xFFE5F8FF), Color(0xFF64D2FF), Color(0xFF90E0EF), Color(0xFFE5F8FF)),
            glowColor = Color(0xFF64D2FF),
            badgeIcon = "❆"
        ),
        AvatarFrameCosmetic(
            key = "LIQUID_OBSIDIAN",
            title = "Тёмное стекло",
            description = "Обсидиановый глянец с бирюзовой окантовкой премиум-класса.",
            minLevel = 9,
            minPrestige = 0,
            colors = listOf(Color(0xFF141824), Color(0xFF00E5FF), Color(0xFF1C2233), Color.White.copy(alpha = 0.85f), Color(0xFF141824)),
            glowColor = Color(0xFF00E5FF),
            badgeIcon = "🖤",
            dualRing = true
        ),
        AvatarFrameCosmetic(
            key = "CRIMSON_TURBO",
            title = "Алый турбо",
            description = "Динамичный рубиново-оранжевый контур.",
            minLevel = 10,
            minPrestige = 0,
            colors = listOf(Color(0xFFFF3B30), Color(0xFFFF9F0A), Color(0xFFFF2D55), Color(0xFFFF3B30)),
            glowColor = Color(0xFFFF453A),
            badgeIcon = "★"
        ),
        AvatarFrameCosmetic(
            key = "CYBER_HOLOGRAM",
            title = "Голограмма 2077",
            description = "Двойная кибер-линза из электрик-циана и мадженты.",
            minLevel = 11,
            minPrestige = 0,
            colors = listOf(Color(0xFF00F0FF), Color(0xFFFF007F), Color(0xFF7000FF), Color(0xFF00F0FF)),
            glowColor = Color(0xFF00F0FF),
            badgeIcon = "💠",
            dualRing = true
        ),
        AvatarFrameCosmetic(
            key = "NEON_HYPER",
            title = "Гиперволна",
            description = "Электрический неон мадженты и яркого циана.",
            minLevel = 12,
            minPrestige = 0,
            colors = listOf(Color(0xFFFF2D55), Color(0xFF00E5FF), Color(0xFFBF5AF2), Color(0xFFFF2D55)),
            glowColor = Color(0xFFFF2D55),
            badgeIcon = "⚡"
        ),
        AvatarFrameCosmetic(
            key = "TOXIC_EMERALD",
            title = "Кибер-лайм",
            description = "Ультра-контрастный неоново-лаймовый импульс.",
            minLevel = 13,
            minPrestige = 0,
            colors = listOf(Color(0xFFA8FF00), Color(0xFF00F5D4), Color(0xFF30D158), Color(0xFFA8FF00)),
            glowColor = Color(0xFFA8FF00),
            badgeIcon = "🧪",
            dualRing = true
        ),
        AvatarFrameCosmetic(
            key = "SAPPHIRE_PRISM",
            title = "Сапфировая призма",
            description = "Чистый сапфир и холодная платина.",
            minLevel = 14,
            minPrestige = 0,
            colors = listOf(Color(0xFF0A84FF), Color(0xFFE5F0FF), Color(0xFF64D2FF), Color(0xFF0A84FF)),
            glowColor = Color(0xFF64D2FF),
            badgeIcon = "❖"
        ),
        AvatarFrameCosmetic(
            key = "PHOENIX_FLARE",
            title = "Перо Феникса",
            description = "Раскалённое двойное кольцо пламени и золотых искр.",
            minLevel = 15,
            minPrestige = 0,
            colors = listOf(Color(0xFFFFD60A), Color(0xFFFF5E3A), Color(0xFFFF2D55), Color(0xFFFF9F0A), Color(0xFFFFD60A)),
            glowColor = Color(0xFFFF5E3A),
            badgeIcon = "🔥",
            dualRing = true
        ),
        AvatarFrameCosmetic(
            key = "SOLAR_ECLIPSE",
            title = "Солнечное затмение",
            description = "Контрастная золотая корона на тёмном обсидиане.",
            minLevel = 16,
            minPrestige = 0,
            colors = listOf(Color(0xFFFFD60A), Color(0xFF1A1508), Color(0xFFFF9F0A), Color(0xFFFFD60A)),
            glowColor = Color(0xFFFF9F0A),
            badgeIcon = "☀"
        ),
        AvatarFrameCosmetic(
            key = "NORTHERN_CRYSTAL",
            title = "Хрусталь Севера",
            description = "Многослойный арктический лёд со стеклянной огранкой.",
            minLevel = 18,
            minPrestige = 0,
            colors = listOf(Color.White, Color(0xFF80D8FF), Color(0xFF00B4D8), Color(0xFFE0F7FA), Color.White),
            glowColor = Color(0xFF80D8FF),
            badgeIcon = "❄",
            dualRing = true
        ),
        AvatarFrameCosmetic(
            key = "GOLDEN_CROWN",
            title = "Золотая корона",
            description = "Классический золотой ободок с тёплым сиянием.",
            minLevel = 1,
            minPrestige = 1,
            colors = listOf(Color(0xFFFFD60A), Color(0xFFFF9F0A), Color(0xFFFFF2B2), Color(0xFFFFD60A)),
            glowColor = Color(0xFFFFD60A),
            badgeIcon = "♛"
        ),
        AvatarFrameCosmetic(
            key = "CYBER_NEBULA",
            title = "Кибер-туманность",
            description = "Ультрафиолетовое кольцо с неоновыми орбитами.",
            minLevel = 1,
            minPrestige = 1,
            colors = listOf(Color(0xFFBF5AF2), Color(0xFF00E5FF), Color(0xFFFF2D55), Color(0xFFBF5AF2)),
            glowColor = Color(0xFFBF5AF2),
            badgeIcon = "✧"
        ),
        AvatarFrameCosmetic(
            key = "VELVET_AMETHYST",
            title = "Королевский аметист",
            description = "Бархатисто-сиреневый люкс с сияющей двойной кромкой.",
            minLevel = 1,
            minPrestige = 1,
            colors = listOf(Color(0xFFE0AAFF), Color(0xFF9D4EDD), Color(0xFF5A189A), Color(0xFFC77DFF), Color(0xFFE0AAFF)),
            glowColor = Color(0xFFC77DFF),
            badgeIcon = "💜",
            dualRing = true
        ),
        AvatarFrameCosmetic(
            key = "DIAMOND_PRISM",
            title = "Бриллиантовая грань",
            description = "Радужная голограмма высокого статуса.",
            minLevel = 1,
            minPrestige = 2,
            colors = listOf(Color(0xFFE0F7FA), Color(0xFFFF80AB), Color(0xFF80D8FF), Color(0xFFFFFF8D), Color(0xFFE0F7FA)),
            glowColor = Color(0xFF80D8FF),
            badgeIcon = "♦"
        ),
        AvatarFrameCosmetic(
            key = "GALAXY_ORBIT",
            title = "Орбита галактики",
            description = "Звёздная пыль с мягким кобальтовым переливом.",
            minLevel = 1,
            minPrestige = 2,
            colors = listOf(Color(0xFF5E5CE6), Color(0xFF64D2FF), Color(0xFFE0B0FF), Color(0xFF5E5CE6)),
            glowColor = Color(0xFF5E5CE6),
            badgeIcon = "🪐"
        ),
        AvatarFrameCosmetic(
            key = "CHROMATIC_SINGULARITY",
            title = "Сингулярность Pro",
            description = "Двойная призма чистого спектра с плавным переливом.",
            minLevel = 1,
            minPrestige = 2,
            colors = listOf(Color(0xFF00F5D4), Color(0xFFFF375F), Color(0xFFFFD60A), Color(0xFF5E5CE6), Color(0xFF00F5D4)),
            glowColor = Color(0xFF00F5D4),
            badgeIcon = "✦",
            dualRing = true
        ),
        AvatarFrameCosmetic(
            key = "ETERNAL_MONARCH",
            title = "Орбита абсолюта",
            description = "Элитарное вращающееся платино-золотое свечение.",
            minLevel = 1,
            minPrestige = 3,
            colors = listOf(Color(0xFFFFE57F), Color.White, Color(0xFF64D2FF), Color(0xFFFFD60A)),
            glowColor = Color(0xFFFFE57F),
            badgeIcon = "❖",
            dualRing = true
        ),
        AvatarFrameCosmetic(
            key = "ADMIN_ARCHITECT",
            title = "ADMIN: Архитектор Системы",
            description = "Эксклюзивная сдержанная рамка из матового титана и графита.",
            minLevel = 1,
            minPrestige = 0,
            colors = listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF475569), Color(0xFFCBD5E1), Color(0xFFE2E8F0)),
            glowColor = Color(0xFF94A3B8),
            badgeIcon = "⚡",
            adminOnly = true,
            dualRing = true
        )
    )

    val nickEffects = listOf(
        NickEffectCosmetic(
            key = "ICE_SILVER",
            title = "Титановый блик",
            description = "Сдержанный металлический отлив для имени.",
            minLevel = 1,
            minPrestige = 0,
            gradientColors = listOf(Color.White, Color(0xFFA9C9FF), Color.White)
        ),
        NickEffectCosmetic(
            key = "LIQUID_CHROME",
            title = "Жидкий хром",
            description = "Зеркальное бегущее сияние жидкого стекла.",
            minLevel = 1,
            minPrestige = 0,
            gradientColors = listOf(Color.White, Color(0xFF64D2FF), Color(0xFFE5F0FF), Color(0xFF5AC8FA), Color.White)
        ),
        NickEffectCosmetic(
            key = "CELESTIAL_AZURE",
            title = "Звёздная лазурь",
            description = "Чистый сапфирово-лазурный перелив с мягким белым бликом.",
            minLevel = 2,
            minPrestige = 0,
            gradientColors = listOf(Color(0xFF80D8FF), Color(0xFF0A84FF), Color(0xFF5AC8FA), Color.White, Color(0xFF80D8FF))
        ),
        NickEffectCosmetic(
            key = "SAKURA_NEON",
            title = "Сакура Неон",
            description = "Нежный перелив лепестков сакуры и мягкой сирени.",
            minLevel = 3,
            minPrestige = 0,
            gradientColors = listOf(Color(0xFFFFD6E8), Color(0xFFFF5C8A), Color(0xFFBF5AF2), Color(0xFFFFB3D1))
        ),
        NickEffectCosmetic(
            key = "OCEAN_GLASS",
            title = "Океанское стекло",
            description = "Свежий лазурно-голубой градиент.",
            minLevel = 4,
            minPrestige = 0,
            gradientColors = listOf(Color(0xFF64D2FF), Color(0xFF0A84FF), Color(0xFF5E5CE6), Color(0xFF64D2FF))
        ),
        NickEffectCosmetic(
            key = "WINTER_CRYSTAL",
            title = "Зимний кристалл",
            description = "Морозное сияние арктического льда и серебра.",
            minLevel = 5,
            minPrestige = 0,
            gradientColors = listOf(Color.White, Color(0xFF90E0EF), Color(0xFF00B4D8), Color(0xFFE5F8FF), Color.White)
        ),
        NickEffectCosmetic(
            key = "ARCTIC_AURORA",
            title = "Арктический иней",
            description = "Прозрачный морозный блеск полярной ночи.",
            minLevel = 6,
            minPrestige = 0,
            gradientColors = listOf(Color(0xFFE5F8FF), Color(0xFF64D2FF), Color(0xFFA9C9FF), Color(0xFFE5F8FF))
        ),
        NickEffectCosmetic(
            key = "OPAL_SHIMMER",
            title = "Перламутр",
            description = "Мягкий радужный опал с пастельным блеском.",
            minLevel = 7,
            minPrestige = 0,
            gradientColors = listOf(Color(0xFFF3E5F5), Color(0xFF80D8FF), Color(0xFFFF80AB), Color(0xFFB2DFDB), Color(0xFFF3E5F5))
        ),
        NickEffectCosmetic(
            key = "MINT_MATRIX",
            title = "Изумрудный поток",
            description = "Плавный перелив зелёных и мятных оттенков.",
            minLevel = 8,
            minPrestige = 0,
            gradientColors = listOf(Color(0xFF30D158), Color(0xFF00F5D4), Color(0xFF64D2FF), Color(0xFF30D158))
        ),
        NickEffectCosmetic(
            key = "TOXIC_LIME",
            title = "Электрический лайм",
            description = "Энергичный кислотно-мятный контрастный блик.",
            minLevel = 9,
            minPrestige = 0,
            gradientColors = listOf(Color(0xFFA8FF00), Color(0xFF00F5D4), Color(0xFF30D158), Color(0xFFE0FF80), Color(0xFFA8FF00))
        ),
        NickEffectCosmetic(
            key = "CRIMSON_VELVET",
            title = "Рубиновый бархат",
            description = "Насыщенный гранатово-розовый перелив.",
            minLevel = 10,
            minPrestige = 0,
            gradientColors = listOf(Color(0xFFFF453A), Color(0xFFFF2D55), Color(0xFFFF9F0A), Color(0xFFFF453A))
        ),
        NickEffectCosmetic(
            key = "BLUE_DIAMOND",
            title = "Голубой бриллиант",
            description = "Холодный сапфир с ослепительной белой искрой.",
            minLevel = 11,
            minPrestige = 0,
            gradientColors = listOf(Color(0xFF0A84FF), Color(0xFF64D2FF), Color.White, Color(0xFF5E5CE6), Color(0xFF0A84FF))
        ),
        NickEffectCosmetic(
            key = "SUNSET_AMBER",
            title = "Закатный янтарь",
            description = "Тёплый золотисто-коралловый перелив.",
            minLevel = 12,
            minPrestige = 0,
            gradientColors = listOf(Color(0xFFFFD60A), Color(0xFFFF9F0A), Color(0xFFFF375F), Color(0xFFFFD60A))
        ),
        NickEffectCosmetic(
            key = "AMETHYST_DREAM",
            title = "Аметистовый шлейф",
            description = "Глубокий фиолетово-лавандовый градиент.",
            minLevel = 13,
            minPrestige = 0,
            gradientColors = listOf(Color(0xFFE0AAFF), Color(0xFF9D4EDD), Color(0xFF5E5CE6), Color(0xFFFF80AB), Color(0xFFE0AAFF))
        ),
        NickEffectCosmetic(
            key = "CYBER_PRISM",
            title = "Кибер-призма",
            description = "Контрастная смесь ультрафиолета и неона.",
            minLevel = 15,
            minPrestige = 0,
            gradientColors = listOf(Color(0xFF00E5FF), Color(0xFFBF5AF2), Color(0xFFFF2D55), Color(0xFF00E5FF))
        ),
        NickEffectCosmetic(
            key = "DRAGON_EMBER",
            title = "Драконий жар",
            description = "Мощный перелив пламени, пурпура и жидкого золота.",
            minLevel = 16,
            minPrestige = 0,
            gradientColors = listOf(Color(0xFFFF375F), Color(0xFFFF9F0A), Color(0xFFFFD60A), Color(0xFFBF5AF2), Color(0xFFFF375F))
        ),
        NickEffectCosmetic(
            key = "ROYAL_GOLD",
            title = "Королевское золото",
            description = "Благородный блеск чистого золота.",
            minLevel = 1,
            minPrestige = 1,
            gradientColors = listOf(Color(0xFFFFF3B0), Color(0xFFFFD60A), Color(0xFFFF9F0A), Color(0xFFFFF3B0))
        ),
        NickEffectCosmetic(
            key = "LIQUID_RAINBOW",
            title = "Жидкая призма",
            description = "Непрерывная стеклянная радуга премиум-класса.",
            minLevel = 1,
            minPrestige = 1,
            gradientColors = listOf(Color(0xFF00F5D4), Color(0xFF0A84FF), Color(0xFFBF5AF2), Color(0xFFFF2D55), Color(0xFFFFD60A), Color(0xFF00F5D4))
        ),
        NickEffectCosmetic(
            key = "FLAME_GLOW",
            title = "Пламенный неон",
            description = "Интенсивный огненно-рубиновый градиент.",
            minLevel = 1,
            minPrestige = 2,
            gradientColors = listOf(Color(0xFFFF453A), Color(0xFFFF9F0A), Color(0xFFFFD60A), Color(0xFFFF375F))
        ),
        NickEffectCosmetic(
            key = "STARDUST_HOLO",
            title = "Звёздная пыль",
            description = "Мультицветное голографическое сияние.",
            minLevel = 1,
            minPrestige = 2,
            gradientColors = listOf(Color(0xFF64D2FF), Color(0xFFBF5AF2), Color(0xFFFF375F), Color(0xFFFFD60A), Color(0xFF64D2FF))
        ),
        NickEffectCosmetic(
            key = "COSMIC_CROWN",
            title = "Платина премиума",
            description = "Редкое сияние бриллианта и ультрамарина.",
            minLevel = 1,
            minPrestige = 3,
            gradientColors = listOf(Color.White, Color(0xFF80D8FF), Color(0xFFE0B0FF), Color.White)
        ),
        NickEffectCosmetic(
            key = "ADMIN_SPECTRUM",
            title = "ADMIN: Титановый шёлк",
            description = "Строгий платино-серебристый перелив без лишней пестроты.",
            minLevel = 1,
            minPrestige = 0,
            gradientColors = listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFF94A3B8), Color(0xFFF1F5F9), Color(0xFFF8FAFC)),
            adminOnly = true
        )
    )

    val bannerThemes = listOf(
        BannerThemeCosmetic(
            key = "LIQUID_GLASS_PRO",
            title = "Жидкое стекло Pro",
            description = "Плавные объёмные стеклянные сферы с небесно-хрустальным бликом.",
            minLevel = 1,
            minPrestige = 0,
            baseColors = listOf(Color(0x465AC8FA), Color(0x2A0A84FF), Color(0x140A1428)),
            accentColor = Color(0xFF64D2FF),
            secondaryAccent = Color(0xFFE5F8FF)
        ),
        BannerThemeCosmetic(
            key = "DEEP_ARCTIC",
            title = "Арктическое стекло",
            description = "Мягкое сияние льда и сапфировой глубины.",
            minLevel = 2,
            minPrestige = 0,
            baseColors = listOf(Color(0x400A84FF), Color(0x285AC8FA), Color(0x100E1628)),
            accentColor = Color(0xFF5AC8FA),
            secondaryAccent = Color(0xFF0A84FF)
        ),
        BannerThemeCosmetic(
            key = "CELESTIAL_STARLIGHT",
            title = "Звёздное небо",
            description = "Премиальное сапфировое небо со звёздной дымкой и тёплой искрой.",
            minLevel = 2,
            minPrestige = 0,
            baseColors = listOf(Color(0x4A0A84FF), Color(0x2F5E5CE6), Color(0x16091024)),
            accentColor = Color(0xFF5AC8FA),
            secondaryAccent = Color(0xFFFFD60A)
        ),
        BannerThemeCosmetic(
            key = "SAKURA_TWILIGHT",
            title = "Сакура на закате",
            description = "Лёгкое розово-сиреневое стекло с плавающими бликами.",
            minLevel = 4,
            minPrestige = 0,
            baseColors = listOf(Color(0x44FF5C8A), Color(0x2ABF5AF2), Color(0x141B0D22)),
            accentColor = Color(0xFFFF80AB),
            secondaryAccent = Color(0xFFBF5AF2)
        ),
        BannerThemeCosmetic(
            key = "FROST_NORTHERN_ICE",
            title = "Северный лёд",
            description = "Кристально-прозрачный зимний туман со снежными искрами.",
            minLevel = 5,
            minPrestige = 0,
            baseColors = listOf(Color(0x4290E0EF), Color(0x2A00B4D8), Color(0x14081826)),
            accentColor = Color(0xFFE5F8FF),
            secondaryAccent = Color(0xFF64D2FF)
        ),
        BannerThemeCosmetic(
            key = "COSMIC_PURPLE",
            title = "Космический индиго",
            description = "Глубокий неоновый космос с мерцающими созвездиями.",
            minLevel = 5,
            minPrestige = 0,
            baseColors = listOf(Color(0x455E5CE6), Color(0x30BF5AF2), Color(0x12121024)),
            accentColor = Color(0xFFBF5AF2),
            secondaryAccent = Color(0xFF5E5CE6)
        ),
        BannerThemeCosmetic(
            key = "MIDNIGHT_CYBER",
            title = "Полночный мегаполис",
            description = "Глубокая ночная панорама с лазурными огнями.",
            minLevel = 7,
            minPrestige = 0,
            baseColors = listOf(Color(0x4500E5FF), Color(0x2A0A84FF), Color(0x14060D1E)),
            accentColor = Color(0xFF00E5FF),
            secondaryAccent = Color(0xFF0A84FF)
        ),
        BannerThemeCosmetic(
            key = "BIOLUMINESCENT_DEEP",
            title = "Ночной океан",
            description = "Магическое аквамариновое свечение глубин под матовым стеклом.",
            minLevel = 7,
            minPrestige = 0,
            baseColors = listOf(Color(0x4600F5D4), Color(0x2B0077B6), Color(0x14041421)),
            accentColor = Color(0xFF00F5D4),
            secondaryAccent = Color(0xFF64D2FF)
        ),
        BannerThemeCosmetic(
            key = "EMERALD_VAULT",
            title = "Финансовый оазис",
            description = "Изумрудное северное сияние в верхней части карточки.",
            minLevel = 9,
            minPrestige = 0,
            baseColors = listOf(Color(0x4530D158), Color(0x2800C7BE), Color(0x120A1E1A)),
            accentColor = Color(0xFF30D158),
            secondaryAccent = Color(0xFF00C7BE)
        ),
        BannerThemeCosmetic(
            key = "OPAL_SILK_MIST",
            title = "Опаловый туман",
            description = "Мягкий перламутровый градиент с переливающимися сферами.",
            minLevel = 9,
            minPrestige = 0,
            baseColors = listOf(Color(0x3E80D8FF), Color(0x2EFF80AB), Color(0x18B2DFDB)),
            accentColor = Color(0xFF80D8FF),
            secondaryAccent = Color(0xFFFF80AB)
        ),
        BannerThemeCosmetic(
            key = "NEBULA_ROSE",
            title = "Розовая туманность",
            description = "Бархатистый переход малинового и индиго.",
            minLevel = 11,
            minPrestige = 0,
            baseColors = listOf(Color(0x45FF2D55), Color(0x2EBF5AF2), Color(0x141A0B1C)),
            accentColor = Color(0xFFFF375F),
            secondaryAccent = Color(0xFFBF5AF2)
        ),
        BannerThemeCosmetic(
            key = "CYBER_TOKYO_RAIN",
            title = "Кибер-Токио",
            description = "Неоновый неон мегаполиса с бликами дождя на стекле.",
            minLevel = 11,
            minPrestige = 0,
            baseColors = listOf(Color(0x48FF007F), Color(0x307000FF), Color(0x1800F0FF)),
            accentColor = Color(0xFF00F0FF),
            secondaryAccent = Color(0xFFFF007F)
        ),
        BannerThemeCosmetic(
            key = "VELVET_AMETHYST_NIGHT",
            title = "Бархатный аметист",
            description = "Глубокое сиренево-фиолетовое полотно с тёплым бликом.",
            minLevel = 13,
            minPrestige = 0,
            baseColors = listOf(Color(0x469D4EDD), Color(0x2E5A189A), Color(0x14120822)),
            accentColor = Color(0xFFE0AAFF),
            secondaryAccent = Color(0xFFC77DFF)
        ),
        BannerThemeCosmetic(
            key = "SUNSET_HORIZON",
            title = "Закат над мегаполисом",
            description = "Тёплое ало-золотое свечение вечернего неба.",
            minLevel = 14,
            minPrestige = 0,
            baseColors = listOf(Color(0x48FF375F), Color(0x30FF9F0A), Color(0x141F1018)),
            accentColor = Color(0xFFFF9F0A),
            secondaryAccent = Color(0xFFFF375F)
        ),
        BannerThemeCosmetic(
            key = "MOLTEN_RUBY_LUX",
            title = "Расплавленный рубин",
            description = "Жаркий гранатово-золотой блеск элитного зала.",
            minLevel = 15,
            minPrestige = 0,
            baseColors = listOf(Color(0x4AFF2D55), Color(0x30FF5E3A), Color(0x161E0A0E)),
            accentColor = Color(0xFFFF5E3A),
            secondaryAccent = Color(0xFFFFD60A)
        ),
        BannerThemeCosmetic(
            key = "EMERALD_GLASS_AURORA",
            title = "Изумрудная волна",
            description = "Гладкое лаймово-нефритовое стекло с переливающейся волной.",
            minLevel = 17,
            minPrestige = 0,
            baseColors = listOf(Color(0x4200F5D4), Color(0x2B30D158), Color(0x14061E16)),
            accentColor = Color(0xFFA8FF00),
            secondaryAccent = Color(0xFF00F5D4)
        ),
        BannerThemeCosmetic(
            key = "IMPERIAL_GOLD",
            title = "Золотой резерв",
            description = "Переливающиеся золотые частицы на обсидиане.",
            minLevel = 1,
            minPrestige = 1,
            baseColors = listOf(Color(0x45FFD60A), Color(0x28FF9F0A), Color(0x141A1508)),
            accentColor = Color(0xFFFFD60A),
            secondaryAccent = Color(0xFFFF9F0A)
        ),
        BannerThemeCosmetic(
            key = "OBSIDIAN_PLATINUM",
            title = "Холодная платина",
            description = "Строгий монохром с серебристым инеем.",
            minLevel = 1,
            minPrestige = 1,
            baseColors = listOf(Color(0x3AE5F0FF), Color(0x2490A4AE), Color(0x14080C14)),
            accentColor = Color(0xFFE5F0FF),
            secondaryAccent = Color(0xFFA9C9FF)
        ),
        BannerThemeCosmetic(
            key = "PEARL_HOLOGRAM",
            title = "Жемчужная голограмма",
            description = "Лёгкий светло-голографический шёлк с белыми сферами.",
            minLevel = 1,
            minPrestige = 1,
            baseColors = listOf(Color(0x44E0F7FA), Color(0x2EC77DFF), Color(0x1C80D8FF)),
            accentColor = Color(0xFFE0F7FA),
            secondaryAccent = Color(0xFFC77DFF)
        ),
        BannerThemeCosmetic(
            key = "QUANTUM_PRISM",
            title = "Квантовая призма",
            description = "Живые переливы циана, сирени и рубина.",
            minLevel = 1,
            minPrestige = 2,
            baseColors = listOf(Color(0x4500E5FF), Color(0x30FF2D55), Color(0x205E5CE6)),
            accentColor = Color(0xFF00E5FF),
            secondaryAccent = Color(0xFFFF2D55)
        ),
        BannerThemeCosmetic(
            key = "SUPERNOVA_CORE",
            title = "Ядро сверхновой",
            description = "Максимальная платиново-ультрамариновая вспышка.",
            minLevel = 1,
            minPrestige = 2,
            baseColors = listOf(Color(0x4CFFE57F), Color(0x34FF375F), Color(0x225E5CE6)),
            accentColor = Color(0xFFFFE57F),
            secondaryAccent = Color(0xFF00F5D4)
        ),
        BannerThemeCosmetic(
            key = "ADMIN_NEXUS",
            title = "ADMIN: Горизонт Титана",
            description = "Сдержанный глубокий графитовый фон с мягким лунным свечением.",
            minLevel = 1,
            minPrestige = 0,
            baseColors = listOf(Color(0x46334155), Color(0x301E293B), Color(0x1C0F172A)),
            accentColor = Color(0xFF94A3B8),
            adminOnly = true,
            secondaryAccent = Color(0xFFCBD5E1)
        )
    )

    val statusBadges = listOf(
        StatusBadgeCosmetic(
            key = "LIQUID_PRO",
            title = "Жидкий стиль",
            badgeText = "LIQUID",
            description = "Стильная стеклянно-зеркальная капсула с небесным свечением.",
            icon = "💧",
            colors = listOf(Color(0xFFE5F8FF), Color(0xFF5AC8FA)),
            glowColor = Color(0xFF5AC8FA),
            minLevel = 1,
            minPrestige = 0
        ),
        StatusBadgeCosmetic(
            key = "VIP_TYCOON",
            title = "Финансовый титан",
            badgeText = "ТИТАН",
            description = "Строгая сапфировая капсула статуса рядом с именем.",
            icon = "💎",
            colors = listOf(Color(0xFF64D2FF), Color(0xFF0A84FF)),
            glowColor = Color(0xFF64D2FF),
            minLevel = 2,
            minPrestige = 0
        ),
        StatusBadgeCosmetic(
            key = "CELESTIAL_STAR_BADGE",
            title = "Звезда премиума",
            badgeText = "STAR",
            description = "Золотисто-голубая глянцевая метка элитного стиля.",
            icon = "⭐",
            colors = listOf(Color(0xFFFFD60A), Color(0xFF0A84FF)),
            glowColor = Color(0xFFFFD60A),
            minLevel = 2,
            minPrestige = 0
        ),
        StatusBadgeCosmetic(
            key = "SAKURA_VIBE",
            title = "Эстетика Сакуры",
            badgeText = "SAKURA",
            description = "Нежная розово-лиловая отметка мягкого стиля.",
            icon = "🌸",
            colors = listOf(Color(0xFFFF80AB), Color(0xFFBF5AF2)),
            glowColor = Color(0xFFFF80AB),
            minLevel = 4,
            minPrestige = 0
        ),
        StatusBadgeCosmetic(
            key = "APEX_INVESTOR",
            title = "Инвестор Apex",
            badgeText = "ИНВЕСТОР",
            description = "Изумрудный индикатор стабильного роста капитала.",
            icon = "📈",
            colors = listOf(Color(0xFF30D158), Color(0xFF00C7BE)),
            glowColor = Color(0xFF30D158),
            minLevel = 5,
            minPrestige = 0
        ),
        StatusBadgeCosmetic(
            key = "WINTER_SOUL",
            title = "Зимний мажор",
            badgeText = "ICE",
            description = "Морозная стеклянная капсула с белым инеем.",
            icon = "❄️",
            colors = listOf(Color.White, Color(0xFF80D8FF)),
            glowColor = Color(0xFF80D8FF),
            minLevel = 6,
            minPrestige = 0
        ),
        StatusBadgeCosmetic(
            key = "CRYPTO_WHALE",
            title = "Крипто-кит",
            badgeText = "CRYPTO",
            description = "Фиолетово-циановый знак владельца цифровых активов.",
            icon = "🪙",
            colors = listOf(Color(0xFF00E5FF), Color(0xFF5E5CE6)),
            glowColor = Color(0xFF00E5FF),
            minLevel = 8,
            minPrestige = 0
        ),
        StatusBadgeCosmetic(
            key = "NEON_CYBER",
            title = "Кибер-резидент",
            badgeText = "CYBER",
            description = "Контрастная футуристичная табличка ночного мегаполиса.",
            icon = "⚡",
            colors = listOf(Color(0xFF00F0FF), Color(0xFFFF007F)),
            glowColor = Color(0xFF00F0FF),
            minLevel = 9,
            minPrestige = 0
        ),
        StatusBadgeCosmetic(
            key = "DRIFT_MASTER",
            title = "Король трека",
            badgeText = "APEX",
            description = "Ало-золотая эмблема для ценителей скорости.",
            icon = "🏁",
            colors = listOf(Color(0xFFFF453A), Color(0xFFFF9F0A)),
            glowColor = Color(0xFFFF453A),
            minLevel = 11,
            minPrestige = 0
        ),
        StatusBadgeCosmetic(
            key = "MILLIARDER",
            title = "Клуб миллиардеров",
            badgeText = "BOSS",
            description = "Авторитетная тёмно-изумрудная метка крупного бизнеса.",
            icon = "💼",
            colors = listOf(Color(0xFF00F5D4), Color(0xFF30D158)),
            glowColor = Color(0xFF00F5D4),
            minLevel = 12,
            minPrestige = 0
        ),
        StatusBadgeCosmetic(
            key = "FROST_BARON",
            title = "Полярный барон",
            badgeText = "FROST",
            description = "Хрустально-голубой знак зимнего сезона.",
            icon = "🧊",
            colors = listOf(Color(0xFFE5F8FF), Color(0xFF64D2FF)),
            glowColor = Color(0xFF64D2FF),
            minLevel = 14,
            minPrestige = 0
        ),
        StatusBadgeCosmetic(
            key = "PHOENIX_VIP",
            title = "Огненный Феникс",
            badgeText = "PHOENIX",
            description = "Яркая ало-янтарная вспышка перерождения.",
            icon = "🔥",
            colors = listOf(Color(0xFFFF5E3A), Color(0xFFFFD60A)),
            glowColor = Color(0xFFFF5E3A),
            minLevel = 15,
            minPrestige = 0
        ),
        StatusBadgeCosmetic(
            key = "OPAL_VISION",
            title = "Визионер",
            badgeText = "VISION",
            description = "Магическая перламутровая капсула интуиции.",
            icon = "🔮",
            colors = listOf(Color(0xFFC77DFF), Color(0xFF80D8FF)),
            glowColor = Color(0xFFC77DFF),
            minLevel = 17,
            minPrestige = 0
        ),
        StatusBadgeCosmetic(
            key = "GALAXY_ELITE",
            title = "Мастер элиты",
            badgeText = "ELITE",
            description = "Ультрафиолетовый бейдж закрытого клуба.",
            icon = "✦",
            colors = listOf(Color(0xFFBF5AF2), Color(0xFFFF2D55)),
            glowColor = Color(0xFFBF5AF2),
            minLevel = 1,
            minPrestige = 1
        ),
        StatusBadgeCosmetic(
            key = "DIAMOND_KING",
            title = "Алмазный статус",
            badgeText = "DIAMOND",
            description = "Чистый сапфирово-бриллиантовый шик престижа.",
            icon = "💠",
            colors = listOf(Color(0xFFE0F7FA), Color(0xFF0A84FF)),
            glowColor = Color(0xFF80D8FF),
            minLevel = 1,
            minPrestige = 1
        ),
        StatusBadgeCosmetic(
            key = "SOLAR_EMPEROR",
            title = "Золотой монолит",
            badgeText = "GOLD",
            description = "Яркое золото высокого престижа.",
            icon = "👑",
            colors = listOf(Color(0xFFFFD60A), Color(0xFFFF9F0A)),
            glowColor = Color(0xFFFFD60A),
            minLevel = 1,
            minPrestige = 2
        ),
        StatusBadgeCosmetic(
            key = "MONARCH_APEX",
            title = "Легенда Империи",
            badgeText = "LEGEND",
            description = "Высшая корона переливающегося неона и золота.",
            icon = "⚜️",
            colors = listOf(Color(0xFFFFE57F), Color(0xFFFF375F), Color(0xFF5E5CE6)),
            glowColor = Color(0xFFFFE57F),
            minLevel = 1,
            minPrestige = 2
        ),
        StatusBadgeCosmetic(
            key = "ROYAL_ARCHITECT",
            title = "Платиновый лидер",
            badgeText = "PRIME",
            description = "Высший платиново-голубой знак престижа.",
            icon = "✨",
            colors = listOf(Color.White, Color(0xFF64D2FF), Color(0xFFE0B0FF)),
            glowColor = Color(0xFF80D8FF),
            minLevel = 1,
            minPrestige = 3
        ),
        StatusBadgeCosmetic(
            key = "ADMIN_ROOT",
            title = "ADMIN: Системный статус",
            badgeText = "SYSTEM",
            description = "Сдержанный графитово-стальной статусный бейдж.",
            icon = "🛡️",
            colors = listOf(Color(0xFFCBD5E1), Color(0xFF64748B)),
            glowColor = Color(0xFF94A3B8),
            minLevel = 1,
            minPrestige = 0,
            adminOnly = true
        )
    )

    val avatarAuras = listOf(
        AvatarAuraCosmetic(
            key = "SAPPHIRE_HALO",
            title = "Сапфировое гало",
            description = "Нежное ледяное свечение и орбита вокруг аватара.",
            ringColors = listOf(Color(0xFF64D2FF), Color(0xFF0A84FF), Color(0xFF5AC8FA)),
            glowColor = Color(0xFF64D2FF),
            bubbleAccent = Color(0xFF64D2FF),
            minLevel = 1,
            minPrestige = 0
        ),
        AvatarAuraCosmetic(
            key = "LIQUID_DROP",
            title = "Жидкая сфера",
            description = "Мягкий водяной ореол с хрустальным отблеском.",
            ringColors = listOf(Color.White, Color(0xFF5AC8FA), Color(0xFFE5F8FF), Color(0xFF0A84FF)),
            glowColor = Color(0xFF5AC8FA),
            bubbleAccent = Color(0xFFE5F8FF),
            minLevel = 1,
            minPrestige = 0
        ),
        AvatarAuraCosmetic(
            key = "CELESTIAL_STARDUST",
            title = "Звёздная пыль",
            description = "Небесное свечение с золотистым орбитальным следом.",
            ringColors = listOf(Color(0xFF5AC8FA), Color(0xFFFFD60A), Color(0xFF0A84FF), Color(0xFF64D2FF)),
            glowColor = Color(0xFF5AC8FA),
            bubbleAccent = Color(0xFFFFD60A),
            minLevel = 2,
            minPrestige = 0
        ),
        AvatarAuraCosmetic(
            key = "SAKURA_BLOOM",
            title = "Вихрь сакуры",
            description = "Мягкое розово-сиреневое вращение вокруг фото.",
            ringColors = listOf(Color(0xFFFFB3D1), Color(0xFFFF5C8A), Color(0xFFBF5AF2)),
            glowColor = Color(0xFFFF80AB),
            bubbleAccent = Color(0xFFFF80AB),
            minLevel = 4,
            minPrestige = 0
        ),
        AvatarAuraCosmetic(
            key = "AURORA_PULSE",
            title = "Пульс сияния",
            description = "Бирюзово-фиолетовый ореол с мягкой волной.",
            ringColors = listOf(Color(0xFF00F5D4), Color(0xFF5E5CE6), Color(0xFFFF375F)),
            glowColor = Color(0xFF00F5D4),
            bubbleAccent = Color(0xFFBF5AF2),
            minLevel = 5,
            minPrestige = 0
        ),
        AvatarAuraCosmetic(
            key = "WINTER_FROST_DOME",
            title = "Ледяной купол",
            description = "Прозрачная зимняя дымка с кристальной орбитой.",
            ringColors = listOf(Color.White, Color(0xFF90E0EF), Color(0xFF00B4D8), Color(0xFFE5F8FF)),
            glowColor = Color(0xFF90E0EF),
            bubbleAccent = Color(0xFF80D8FF),
            minLevel = 6,
            minPrestige = 0
        ),
        AvatarAuraCosmetic(
            key = "MERCURY_RING",
            title = "Ртутное кольцо",
            description = "Холодный серебристо-платиновый контур.",
            ringColors = listOf(Color.White, Color(0xFFA9C9FF), Color(0xFF64D2FF), Color(0xFFE5F0FF)),
            glowColor = Color(0xFFA9C9FF),
            bubbleAccent = Color(0xFFA9C9FF),
            minLevel = 8,
            minPrestige = 0
        ),
        AvatarAuraCosmetic(
            key = "EMERALD_VORTEX",
            title = "Изумрудный вихрь",
            description = "Светящийся поток изумрудных частиц за аватаром.",
            ringColors = listOf(Color(0xFF30D158), Color(0xFF00C7BE), Color(0xFF64D2FF)),
            glowColor = Color(0xFF30D158),
            bubbleAccent = Color(0xFF30D158),
            minLevel = 9,
            minPrestige = 0
        ),
        AvatarAuraCosmetic(
            key = "CYBER_MATRIX",
            title = "Кибер-матрица",
            description = "Двойной ультрамарин и неоново-розовое свечение.",
            ringColors = listOf(Color(0xFF00F0FF), Color(0xFFFF007F), Color(0xFF7000FF)),
            glowColor = Color(0xFF00F0FF),
            bubbleAccent = Color(0xFFFF007F),
            minLevel = 10,
            minPrestige = 0
        ),
        AvatarAuraCosmetic(
            key = "CRIMSON_PULSE",
            title = "Алый импульс",
            description = "Динамичный гранатово-золотой ореол энергии.",
            ringColors = listOf(Color(0xFFFF2D55), Color(0xFFFF5E3A), Color(0xFFFFD60A)),
            glowColor = Color(0xFFFF5E3A),
            bubbleAccent = Color(0xFFFF9F0A),
            minLevel = 12,
            minPrestige = 0
        ),
        AvatarAuraCosmetic(
            key = "SOLAR_CORONA",
            title = "Золотая корона",
            description = "Тёплая золотая сфера с орбитальными лучами.",
            ringColors = listOf(Color(0xFFFFD60A), Color(0xFFFF9F0A), Color(0xFFFFE57F)),
            glowColor = Color(0xFFFFD60A),
            bubbleAccent = Color(0xFFFFD60A),
            minLevel = 13,
            minPrestige = 0
        ),
        AvatarAuraCosmetic(
            key = "OPAL_HALO",
            title = "Опаловое гало",
            description = "Пастельно-голографические лучи жидкого кристалла.",
            ringColors = listOf(Color(0xFFF3E5F5), Color(0xFF80D8FF), Color(0xFFFF80AB), Color(0xFFB2DFDB)),
            glowColor = Color(0xFF80D8FF),
            bubbleAccent = Color(0xFFFF80AB),
            minLevel = 14,
            minPrestige = 0
        ),
        AvatarAuraCosmetic(
            key = "NEBULA_ORBIT",
            title = "Неоновая орбита",
            description = "Динамичное кольцо мадженты и электрик-синего.",
            ringColors = listOf(Color(0xFFFF2D55), Color(0xFFBF5AF2), Color(0xFF00E5FF)),
            glowColor = Color(0xFFFF2D55),
            bubbleAccent = Color(0xFFFF2D55),
            minLevel = 1,
            minPrestige = 1
        ),
        AvatarAuraCosmetic(
            key = "ROYAL_AMETHYST",
            title = "Аметистовый венец",
            description = "Бархатисто-фиолетовая сфера с королевским блеском.",
            ringColors = listOf(Color(0xFFE0AAFF), Color(0xFF9D4EDD), Color(0xFF5E5CE6)),
            glowColor = Color(0xFFC77DFF),
            bubbleAccent = Color(0xFFE0AAFF),
            minLevel = 1,
            minPrestige = 1
        ),
        AvatarAuraCosmetic(
            key = "PRISM_SHIELD",
            title = "Призматический купол",
            description = "Голографическая сфера с радужным преломлением.",
            ringColors = listOf(Color(0xFF80D8FF), Color(0xFFFF80AB), Color(0xFFFFFF8D), Color(0xFF00F5D4)),
            glowColor = Color(0xFF80D8FF),
            bubbleAccent = Color(0xFF80D8FF),
            minLevel = 1,
            minPrestige = 2
        ),
        AvatarAuraCosmetic(
            key = "SUPERNOVA_AURA",
            title = "Энергия сверхновой",
            description = "Сверкающая контрастная орбита звёздного ядра.",
            ringColors = listOf(Color(0xFFFFE57F), Color(0xFFFF375F), Color(0xFF00F5D4), Color(0xFF5E5CE6)),
            glowColor = Color(0xFFFFE57F),
            bubbleAccent = Color(0xFF00F5D4),
            minLevel = 1,
            minPrestige = 2
        ),
        AvatarAuraCosmetic(
            key = "CROWN_GLOW",
            title = "Платиновый венец",
            description = "Чистый хрустальный свет максимального престижа.",
            ringColors = listOf(Color.White, Color(0xFF64D2FF), Color(0xFFE0B0FF), Color.White),
            glowColor = Color.White,
            bubbleAccent = Color(0xFFE0B0FF),
            minLevel = 1,
            minPrestige = 3
        ),
        AvatarAuraCosmetic(
            key = "ADMIN_ORBIT",
            title = "ADMIN: Титановая Орбита",
            description = "Спокойная платиновая сфера со сдержанным стеклянным контуром.",
            ringColors = listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF475569)),
            glowColor = Color(0xFF94A3B8),
            bubbleAccent = Color(0xFFCBD5E1),
            minLevel = 1,
            minPrestige = 0,
            adminOnly = true
        )
    )

    val presets = listOf(
        ProfileStylePreset(
            key = "PRESET_LIQUID_GLASS",
            title = "Жидкое стекло Pro",
            subtitle = "Хромированный лёд и чистое iOS-стекло",
            emoji = "💧",
            frameKey = "LIQUID_MERCURY",
            nickEffectKey = "LIQUID_CHROME",
            bannerThemeKey = "LIQUID_GLASS_PRO",
            statusBadgeKey = "LIQUID_PRO",
            avatarAuraKey = "LIQUID_DROP",
            minLevel = 1,
            minPrestige = 0,
            accentColor = Color(0xFF5AC8FA)
        ),
        ProfileStylePreset(
            key = "PRESET_CELESTIAL_STAR",
            title = "Звёздный Премиум",
            subtitle = "Премиальный небесный стиль со звёздным следом",
            emoji = "⭐",
            frameKey = "CELESTIAL_STAR",
            nickEffectKey = "CELESTIAL_AZURE",
            bannerThemeKey = "CELESTIAL_STARLIGHT",
            statusBadgeKey = "CELESTIAL_STAR_BADGE",
            avatarAuraKey = "CELESTIAL_STARDUST",
            minLevel = 2,
            minPrestige = 0,
            accentColor = Color(0xFF0A84FF)
        ),
        ProfileStylePreset(
            key = "PRESET_SAKURA_SILK",
            title = "Сакура Шёлк",
            subtitle = "Воздушные лепестки и сиреневое свечение",
            emoji = "🌸",
            frameKey = "SAKURA_SILK",
            nickEffectKey = "SAKURA_NEON",
            bannerThemeKey = "SAKURA_TWILIGHT",
            statusBadgeKey = "SAKURA_VIBE",
            avatarAuraKey = "SAKURA_BLOOM",
            minLevel = 4,
            minPrestige = 0,
            accentColor = Color(0xFFFF5C8A)
        ),
        ProfileStylePreset(
            key = "PRESET_WINTER_ICE",
            title = "Зимний кристалл",
            subtitle = "Морозное сияние и хрустальный купол",
            emoji = "❄️",
            frameKey = "FROST_DIAMOND",
            nickEffectKey = "WINTER_CRYSTAL",
            bannerThemeKey = "FROST_NORTHERN_ICE",
            statusBadgeKey = "WINTER_SOUL",
            avatarAuraKey = "WINTER_FROST_DOME",
            minLevel = 8,
            minPrestige = 0,
            accentColor = Color(0xFF80D8FF)
        ),
        ProfileStylePreset(
            key = "PRESET_BIOLUMINESCENT",
            title = "Глубокий океан",
            subtitle = "Биолюминесцентная бирюза и мягкие волны",
            emoji = "🫧",
            frameKey = "BIOLUMINESCENT_WAVE",
            nickEffectKey = "MINT_MATRIX",
            bannerThemeKey = "BIOLUMINESCENT_DEEP",
            statusBadgeKey = "APEX_INVESTOR",
            avatarAuraKey = "AURORA_PULSE",
            minLevel = 8,
            minPrestige = 0,
            accentColor = Color(0xFF00F5D4)
        ),
        ProfileStylePreset(
            key = "PRESET_OPAL_MIRAGE",
            title = "Опаловый мираж",
            subtitle = "Перламутровая пастель и голограмма",
            emoji = "🔮",
            frameKey = "OPAL_MIRAGE",
            nickEffectKey = "OPAL_SHIMMER",
            bannerThemeKey = "OPAL_SILK_MIST",
            statusBadgeKey = "CRYPTO_WHALE",
            avatarAuraKey = "OPAL_HALO",
            minLevel = 14,
            minPrestige = 0,
            accentColor = Color(0xFFC77DFF)
        ),
        ProfileStylePreset(
            key = "PRESET_CYBER_TOKYO",
            title = "Кибер-Токио",
            subtitle = "Неон ночного мегаполиса и матрица",
            emoji = "💠",
            frameKey = "CYBER_HOLOGRAM",
            nickEffectKey = "CYBER_PRISM",
            bannerThemeKey = "CYBER_TOKYO_RAIN",
            statusBadgeKey = "NEON_CYBER",
            avatarAuraKey = "CYBER_MATRIX",
            minLevel = 15,
            minPrestige = 0,
            accentColor = Color(0xFF00F0FF)
        ),
        ProfileStylePreset(
            key = "PRESET_PHOENIX_LUX",
            title = "Пламя Феникса",
            subtitle = "Рубиновая энергия и раскалённое золото",
            emoji = "🔥",
            frameKey = "PHOENIX_FLARE",
            nickEffectKey = "DRAGON_EMBER",
            bannerThemeKey = "MOLTEN_RUBY_LUX",
            statusBadgeKey = "PHOENIX_VIP",
            avatarAuraKey = "CRIMSON_PULSE",
            minLevel = 16,
            minPrestige = 0,
            accentColor = Color(0xFFFF5E3A)
        ),
        ProfileStylePreset(
            key = "PRESET_IMPERIAL_GOLD",
            title = "Золотой олигарх",
            subtitle = "Чистое золото и элитарный статус престижа",
            emoji = "👑",
            frameKey = "GOLDEN_CROWN",
            nickEffectKey = "ROYAL_GOLD",
            bannerThemeKey = "IMPERIAL_GOLD",
            statusBadgeKey = "DIAMOND_KING",
            avatarAuraKey = "SOLAR_CORONA",
            minLevel = 1,
            minPrestige = 1,
            accentColor = Color(0xFFFFD60A)
        ),
        ProfileStylePreset(
            key = "PRESET_ADMIN_CORE",
            title = "ADMIN: Квантовый стек",
            subtitle = "Полный секретный сет администратора",
            emoji = "🛡️",
            frameKey = "ADMIN_ARCHITECT",
            nickEffectKey = "ADMIN_SPECTRUM",
            bannerThemeKey = "ADMIN_NEXUS",
            statusBadgeKey = "ADMIN_ROOT",
            avatarAuraKey = "ADMIN_ORBIT",
            minLevel = 1,
            minPrestige = 0,
            accentColor = Color(0xFF00F5D4),
            adminOnly = true
        )
    )

    fun isUnlocked(minLevel: Int, minPrestige: Int, state: UserState, adminOnly: Boolean = false): Boolean {
        if (adminOnly && !state.isAdminUnlocked) return false
        return state.prestigeLevel >= minPrestige && state.level >= minLevel
    }

    fun visibleFrames(state: UserState): List<AvatarFrameCosmetic> =
        frames.filter { !it.adminOnly || state.isAdminUnlocked }

    fun visibleNickEffects(state: UserState): List<NickEffectCosmetic> =
        nickEffects.filter { !it.adminOnly || state.isAdminUnlocked }

    fun visibleBannerThemes(state: UserState): List<BannerThemeCosmetic> =
        bannerThemes.filter { !it.adminOnly || state.isAdminUnlocked }

    fun visibleStatusBadges(state: UserState): List<StatusBadgeCosmetic> =
        statusBadges.filter { !it.adminOnly || state.isAdminUnlocked }

    fun visibleAvatarAuras(state: UserState): List<AvatarAuraCosmetic> =
        avatarAuras.filter { !it.adminOnly || state.isAdminUnlocked }

    fun visiblePresets(state: UserState): List<ProfileStylePreset> =
        presets.filter { !it.adminOnly || state.isAdminUnlocked }

    fun findFrame(key: String?): AvatarFrameCosmetic? = frames.find { it.key == key }
    fun findNickEffect(key: String?): NickEffectCosmetic? = nickEffects.find { it.key == key }
    fun findBannerTheme(key: String?): BannerThemeCosmetic? = bannerThemes.find { it.key == key }
    fun findStatusBadge(key: String?): StatusBadgeCosmetic? = statusBadges.find { it.key == key }
    fun findAvatarAura(key: String?): AvatarAuraCosmetic? = avatarAuras.find { it.key == key }
    fun findPreset(key: String?): ProfileStylePreset? = presets.find { it.key == key }

    fun nftIconForKey(templateKey: String): String =
        CryptoEngine.getTemplateByKey(templateKey).iconEmoji

    fun parseHexColorSafe(hex: String, fallback: Color = Color(0xFF5AC8FA)): Color {
        return try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (_: Exception) {
            fallback
        }
    }

    fun buildFloatingCollectibles(
        ownedNfts: List<OwnedNft>,
        userState: UserState
    ): List<FloatingCollectibleItem> {
        val result = mutableListOf<FloatingCollectibleItem>()
        ownedNfts.take(6).forEach { nft ->
            val tpl = CryptoEngine.getTemplateByKey(nft.nftTemplateKey)
            result.add(
                FloatingCollectibleItem(
                    id = "nft_${nft.id}",
                    icon = tpl.iconEmoji,
                    label = tpl.name,
                    rarityColor = parseHexColorSafe(tpl.rarityColorHex, AppleAccentBlueLight),
                    isNft = true,
                    detailText = tpl.description,
                    rarityLabel = "${tpl.rarityName} NFT"
                )
            )
        }
        val wonAuctionKeys = userState.wonAuctionItems
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        wonAuctionKeys.take((6 - result.size).coerceAtLeast(0)).forEach { itemId ->
            val auctionItem = GameData.uniqueAuctionItems.find { it.id == itemId }
            if (auctionItem != null) {
                val itemIcon = when {
                    auctionItem.carKey != null || auctionItem.category.contains("Гиперкар", ignoreCase = true) -> "🏎️"
                    auctionItem.category.contains("Арт", ignoreCase = true) -> "🎨"
                    auctionItem.category.contains("Часы", ignoreCase = true) -> "⌚"
                    auctionItem.category.contains("Космос", ignoreCase = true) -> "🚀"
                    auctionItem.category.contains("Недвиж", ignoreCase = true) -> "🏝️"
                    else -> "🏺"
                }
                result.add(
                    FloatingCollectibleItem(
                        id = "auc_${auctionItem.id}",
                        icon = itemIcon,
                        label = auctionItem.name,
                        rarityColor = Color(0xFFFFD60A),
                        isNft = false,
                        detailText = auctionItem.description,
                        rarityLabel = auctionItem.category
                    )
                )
            }
        }
        return result.take(6)
    }
}

@Composable
fun ProfileStageAvatar(
    avatarPath: String?,
    frameKey: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    fallbackIconTint: Color = AppleAccentBlueLight,
    showBadgeIcon: Boolean = true,
    animate: Boolean = true,
    auraKey: String? = null
) {
    val frame = ProfileCosmeticsCatalog.findFrame(frameKey)
    val aura = ProfileCosmeticsCatalog.findAvatarAura(auraKey)
    val bitmap = rememberSavedAvatarBitmap(avatarPath)
    val shouldAnimate = animate && (frame?.animatedRotation == true || aura != null)

    val phase = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "avatar_frame_anim")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "frame_phase"
        ).value
    } else {
        0f
    }
    val angle = (phase * (180f / PI.toFloat()))
    val breathe = 1f + 0.045f * sin(phase * 2f)

    val ringStrokeWidth = (size.value * 0.055f).coerceIn(1.5f, 3.8f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (aura != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = this.size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            aura.glowColor.copy(alpha = 0.32f),
                            aura.glowColor.copy(alpha = 0.10f),
                            Color.Transparent
                        )
                    ),
                    radius = radius * (1.14f * breathe)
                )
                rotate(-angle) {
                    drawCircle(
                        brush = Brush.sweepGradient(aura.ringColors + aura.ringColors.first()),
                        radius = radius - 1f,
                        style = Stroke(width = ringStrokeWidth * 0.9f, cap = StrokeCap.Round),
                        alpha = 0.72f
                    )
                }
            }
        }

        if (frame != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = this.size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            frame.glowColor.copy(alpha = 0.28f),
                            Color.Transparent
                        )
                    ),
                    radius = radius * 1.04f
                )
                rotate(if (frame.animatedRotation) angle else 0f) {
                    drawCircle(
                        brush = Brush.sweepGradient(frame.colors),
                        radius = radius - ringStrokeWidth,
                        style = Stroke(width = ringStrokeWidth * 1.45f, cap = StrokeCap.Round)
                    )
                }
                if (frame.dualRing) {
                    rotate(if (frame.animatedRotation) -angle * 2f else 45f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.75f),
                                    frame.glowColor.copy(alpha = 0.45f),
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.75f)
                                )
                            ),
                            startAngle = 0f,
                            sweepAngle = 220f,
                            useCenter = false,
                            topLeft = Offset(ringStrokeWidth * 2.1f, ringStrokeWidth * 2.1f),
                            size = Size(
                                (this.size.width - ringStrokeWidth * 4.2f).coerceAtLeast(4f),
                                (this.size.height - ringStrokeWidth * 4.2f).coerceAtLeast(4f)
                            ),
                            style = Stroke(width = (ringStrokeWidth * 0.65f).coerceAtLeast(1f), cap = StrokeCap.Round)
                        )
                    }
                }
                // Top glass specular glint on outer rim
                drawArc(
                    color = Color.White.copy(alpha = 0.48f),
                    startAngle = -130f,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = Offset(ringStrokeWidth, ringStrokeWidth),
                    size = Size(
                        (this.size.width - ringStrokeWidth * 2f).coerceAtLeast(4f),
                        (this.size.height - ringStrokeWidth * 2f).coerceAtLeast(4f)
                    ),
                    style = Stroke(width = 1.2f, cap = StrokeCap.Round)
                )
            }
        }

        val innerPadding = when {
            frame != null && aura != null -> size * 0.115f
            frame != null -> size * 0.085f
            aura != null -> size * 0.065f
            else -> 0.dp
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            (frame?.glowColor ?: aura?.glowColor ?: AppleAccentBlue).copy(alpha = 0.34f),
                            AppleAccentBlue.copy(alpha = 0.08f)
                        )
                    )
                )
                .then(
                    if (frame == null) {
                        Modifier.border(
                            width = 1.4.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.80f),
                                    (aura?.glowColor ?: AppleAccentBlue).copy(alpha = 0.42f),
                                    Color.White.copy(alpha = 0.35f)
                                )
                            ),
                            shape = CircleShape
                        )
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.animation.Crossfade(
                targetState = bitmap,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                label = "avatar_bitmap_crossfade"
            ) { resolvedBitmap ->
                if (resolvedBitmap != null) {
                    Image(
                        bitmap = resolvedBitmap,
                        contentDescription = "Аватар профиля",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Аватар",
                            tint = fallbackIconTint,
                            modifier = Modifier.size(size * 0.52f)
                        )
                    }
                }
            }
        }

        if (showBadgeIcon && frame != null && size >= 56.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size((size * 0.28f).coerceIn(20.dp, 26.dp))
                    .clip(CircleShape)
                    .background(Color(0xF00B1220))
                    .border(1.2.dp, frame.glowColor.copy(alpha = 0.90f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = frame.badgeIcon,
                    fontSize = (size.value * 0.14f).coerceIn(10f, 13f).sp,
                    color = frame.glowColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ProfileStatusBadgePill(
    badgeKey: String?,
    compact: Boolean = false,
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val badge = ProfileCosmeticsCatalog.findStatusBadge(badgeKey) ?: return
    val shimmerShift = if (animate) {
        val transition = rememberInfiniteTransition(label = "status_badge_shimmer")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "status_shimmer_phase"
        ).value
    } else {
        0.5f
    }

    val shape = CircleShape
    Row(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        badge.colors.first().copy(alpha = 0.34f),
                        badge.colors.last().copy(alpha = 0.24f),
                        Color(0xB80E1629),
                        badge.colors.first().copy(alpha = 0.32f)
                    ),
                    start = Offset(shimmerShift * 80f - 40f, 0f),
                    end = Offset(100f + shimmerShift * 80f, 44f),
                    tileMode = TileMode.Mirror
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.65f),
                        badge.glowColor.copy(alpha = 0.80f)
                    )
                ),
                shape = shape
            )
            .drawBehind {
                drawLine(
                    color = Color.White.copy(alpha = 0.42f),
                    start = Offset(4f, 1f),
                    end = Offset(size.width - 4f, 1f),
                    strokeWidth = 1f
                )
            }
            .padding(
                horizontal = if (compact) 6.dp else 9.dp,
                vertical = if (compact) 2.dp else 3.5.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = badge.icon,
            fontSize = if (compact) 9.sp else 11.sp
        )
        Text(
            text = badge.badgeText,
            color = Color.White,
            fontSize = if (compact) 8.5.sp else 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.4.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun ProfileFactionBadgePill(
    faction: FactionModel,
    userState: UserState,
    compact: Boolean = false,
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val themeAccent = LocalThemeAccentColor.current
    val bannerTheme = ProfileCosmeticsCatalog.findBannerTheme(userState.activeBannerTheme)
    val nickGradient = ProfileCosmeticsCatalog.findNickEffect(userState.activeNickEffect)?.gradientColors
    val badgeInfo = ProfileCosmeticsCatalog.findStatusBadge(userState.activeStatusBadge)

    // Derive a rich, harmonious two-tone palette directly from the player's profile theme/cosmetics
    val primaryTarget = bannerTheme?.accentColor
        ?: badgeInfo?.glowColor
        ?: nickGradient?.firstOrNull()
        ?: themeAccent
    val secondaryTarget = nickGradient?.lastOrNull()
        ?: badgeInfo?.colors?.lastOrNull()
        ?: bannerTheme?.secondaryAccent
        ?: bannerTheme?.baseColors?.firstOrNull()?.blendWith(primaryTarget, 0.55f)
        ?: primaryTarget.blendWith(Color.White, 0.25f)

    val animatedPrimary by animateColorAsState(
        targetValue = primaryTarget,
        animationSpec = tween(480),
        label = "faction_badge_primary"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = secondaryTarget,
        animationSpec = tween(480),
        label = "faction_badge_secondary"
    )

    val shimmerShift = if (animate) {
        val transition = rememberInfiniteTransition(label = "faction_badge_shimmer")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "faction_shimmer_phase"
        ).value
    } else 0.5f

    val factionIcon = when (faction.key) {
        "street_racers" -> "🏎️"
        "elite_club" -> "💼"
        "custom_mechanics" -> "🔧"
        "yakuza_syndicate" -> "🐉"
        "it_monopolists" -> "💠"
        "crypto_cartel" -> "💎"
        "royal_builders" -> "🏛️"
        "apex_motorsport" -> "🏁"
        "shadow_bankers" -> "🏦"
        else -> "🛡️"
    }

    val shape = CircleShape
    Row(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        animatedPrimary.copy(alpha = 0.34f),
                        animatedSecondary.copy(alpha = 0.24f),
                        Color(0xB80E1629),
                        animatedPrimary.copy(alpha = 0.32f)
                    ),
                    start = Offset(shimmerShift * 70f - 35f, 0f),
                    end = Offset(92f + shimmerShift * 70f, 40f),
                    tileMode = TileMode.Mirror
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.62f),
                        animatedPrimary.copy(alpha = 0.85f),
                        animatedSecondary.copy(alpha = 0.65f)
                    )
                ),
                shape = shape
            )
            .drawBehind {
                drawLine(
                    color = Color.White.copy(alpha = 0.42f),
                    start = Offset(5f, 1f),
                    end = Offset(size.width - 5f, 1f),
                    strokeWidth = 1f
                )
            }
            .padding(
                horizontal = if (compact) 6.dp else 9.dp,
                vertical = if (compact) 2.dp else 3.5.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = factionIcon,
            fontSize = if (compact) 8.5.sp else 10.5.sp
        )
        Text(
            text = faction.tag,
            color = Color.White,
            fontSize = if (compact) 8.5.sp else 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun AdminAdaptiveBadgePill(
    userState: UserState,
    compact: Boolean = false,
    animate: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (!userState.isAdminUnlocked || !userState.showAdminBadge) return

    val themeAccent = LocalThemeAccentColor.current
    val bannerAccent = ProfileCosmeticsCatalog.findBannerTheme(userState.activeBannerTheme)?.accentColor
    val nickAccent = ProfileCosmeticsCatalog.findNickEffect(userState.activeNickEffect)?.gradientColors?.firstOrNull()
    val rawTargetAccent = (bannerAccent ?: nickAccent ?: themeAccent).blendWith(Color(0xFF94A3B8), 0.72f)

    val adaptiveAccent by animateColorAsState(
        targetValue = rawTargetAccent,
        animationSpec = tween(550),
        label = "admin_badge_accent"
    )

    val shimmerShift = if (animate) {
        val transition = rememberInfiniteTransition(label = "admin_badge_shimmer")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "admin_shimmer_phase"
        ).value
    } else 0.5f

    val dotColor = Color(0xFFCBD5E1).blendWith(adaptiveAccent, 0.35f)
    val rimColor = Color(0xFFE2E8F0)
    val shape = RoundedCornerShape(999.dp)

    Row(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xDE161D2B),
                        adaptiveAccent.copy(alpha = 0.16f),
                        Color(0xE60B101A),
                        Color(0xDE161D2B)
                    ),
                    start = Offset(shimmerShift * 80f - 40f, 0f),
                    end = Offset(100f + shimmerShift * 80f, 44f),
                    tileMode = TileMode.Mirror
                )
            )
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.42f),
                        rimColor.copy(alpha = 0.38f),
                        adaptiveAccent.copy(alpha = 0.30f)
                    )
                ),
                shape = shape
            )
            .drawBehind {
                drawLine(
                    color = Color.White.copy(alpha = 0.28f),
                    start = Offset(4f, 1f),
                    end = Offset(size.width - 4f, 1f),
                    strokeWidth = 0.8f
                )
            }
            .padding(
                horizontal = if (compact) 5.5.dp else 9.dp,
                vertical = if (compact) 2.dp else 3.5.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 4.5.dp else 5.5.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = "ADMIN",
            style = TextStyle(
                color = Color(0xFFF1F5F9),
                fontSize = if (compact) 7.5.sp else 9.5.sp,
                lineHeight = if (compact) 8.sp else 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = if (compact) 0.45.sp else 0.7.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun ProfileFloatingAvatarStage(
    avatarPath: String?,
    frameKey: String?,
    auraKey: String? = null,
    floatingItems: List<FloatingCollectibleItem>,
    onAvatarClick: (() -> Unit)? = null,
    onBubbleClick: ((FloatingCollectibleItem) -> Unit)? = null,
    animate: Boolean = true,
    stageSize: Dp = 200.dp,
    avatarSize: Dp = 90.dp
) {
    val aura = ProfileCosmeticsCatalog.findAvatarAura(auraKey)
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "floating_orbit_stage")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit_phase"
        ).value
    } else {
        0f
    }

    var dragTargetOffset by remember { mutableStateOf(Offset.Zero) }
    val bubbleAccent = aura?.bubbleAccent ?: AppleAccentBlueLight

    Box(
        modifier = Modifier
            .size(stageSize)
            .pointerInput(floatingItems.isNotEmpty()) {
                if (!floatingItems.isNotEmpty()) return@pointerInput
                val maxDragPx = stageSize.toPx() * 0.36f
                detectDragGestures(
                    onDragStart = { },
                    onDragEnd = { dragTargetOffset = Offset.Zero },
                    onDragCancel = { dragTargetOffset = Offset.Zero },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val nextX = (dragTargetOffset.x + dragAmount.x).coerceIn(-maxDragPx, maxDragPx)
                        val nextY = (dragTargetOffset.y + dragAmount.y).coerceIn(-maxDragPx, maxDragPx)
                        dragTargetOffset = Offset(nextX, nextY)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Subtle frosted orbit halo + dashed orbital glass track behind avatar
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        (aura?.glowColor ?: AppleAccentBlue).copy(alpha = 0.22f),
                        Color.Transparent
                    )
                ),
                radius = size.minDimension * 0.50f,
                center = center
            )
            if (floatingItems.isNotEmpty() || aura != null) {
                drawCircle(
                    color = bubbleAccent.copy(alpha = 0.16f),
                    radius = size.minDimension * 0.37f,
                    center = center,
                    style = Stroke(width = 1.1.dp.toPx())
                )
                rotate((phase * 180f / PI.toFloat()) * 0.5f) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.18f),
                        radius = size.minDimension * 0.42f,
                        center = center,
                        style = Stroke(
                            width = 0.9.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 14f), 0f)
                        )
                    )
                }
            }
        }

        // Smooth orbiting NFT & collectible bubbles with staggered spring parallax on drag
        val count = floatingItems.size
        floatingItems.forEachIndexed { idx, item ->
            val parallaxWeight = 0.68f + (idx % 3) * 0.16f
            val crossDrift = if (idx % 2 == 0) 0.08f else -0.08f
            val individualTarget = if (dragTargetOffset == Offset.Zero) {
                Offset.Zero
            } else {
                Offset(
                    x = dragTargetOffset.x * parallaxWeight + dragTargetOffset.y * crossDrift,
                    y = dragTargetOffset.y * parallaxWeight - dragTargetOffset.x * crossDrift
                )
            }
            val bubbleParallax by animateOffsetAsState(
                targetValue = individualTarget,
                animationSpec = spring(
                    dampingRatio = 0.58f + (idx % 3) * 0.06f,
                    stiffness = 270f - (idx % 4) * 28f
                ),
                label = "bubble_drag_parallax_$idx"
            )

            val baseAngle = (2.0 * PI * idx / count.coerceAtLeast(1)).toFloat()
            val liveAngle = baseAngle + phase
            val orbitRx = stageSize.value * 0.375f
            val orbitRy = stageSize.value * 0.335f
            val bobX = cos(liveAngle) * orbitRx + sin(phase * 2f + idx * 1.1f) * 3f
            val bobY = sin(liveAngle) * orbitRy + cos(phase * 2f + idx * 0.9f) * 4f
            val pulseScale = 0.94f + 0.08f * ((sin(phase * 2f + idx * 1.4f) + 1f) * 0.5f)
            val tint = item.rarityColor

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (bobX.dp.toPx() + bubbleParallax.x).roundToInt(),
                            y = (bobY.dp.toPx() + bubbleParallax.y).roundToInt()
                        )
                    }
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color.White.copy(alpha = 0.30f),
                                tint.copy(alpha = 0.34f),
                                Color(0xCC0D1528)
                            )
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.85f),
                                tint.copy(alpha = 0.70f)
                            )
                        ),
                        shape = CircleShape
                    )
                    .drawBehind {
                        // Top specular lens reflection inside each collectible orb
                        drawArc(
                            color = Color.White.copy(alpha = 0.55f),
                            startAngle = -140f,
                            sweepAngle = 100f,
                            useCenter = false,
                            topLeft = Offset(4f, 4f),
                            size = Size(size.width - 8f, size.height - 8f),
                            style = Stroke(width = 1.4f, cap = StrokeCap.Round)
                        )
                    }
                    .then(
                        if (onBubbleClick != null) {
                            Modifier.clickable { onBubbleClick(item) }
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.icon,
                    fontSize = 18.sp
                )
            }
        }

        // Central avatar (unclipped wrapper so top-right frame badge never gets clipped by CircleShape)
        Box(
            modifier = if (onAvatarClick != null) {
                Modifier.clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = onAvatarClick
                )
            } else Modifier,
            contentAlignment = Alignment.Center
        ) {
            ProfileStageAvatar(
                avatarPath = avatarPath,
                frameKey = frameKey,
                auraKey = auraKey,
                size = avatarSize,
                animate = animate
            )
        }
    }
}

@Composable
fun AnimatedNicknameText(
    nickname: String,
    effectKey: String?,
    fontSize: TextUnit = 20.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    animate: Boolean = true
) {
    val effect = ProfileCosmeticsCatalog.findNickEffect(effectKey)
    if (effect == null) {
        Text(
            text = nickname,
            style = TextStyle(
                color = Text100,
                fontSize = fontSize,
                fontWeight = fontWeight,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = maxLines,
            softWrap = maxLines > 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
    } else {
        val periodPx = 460f
        val shift = if (animate && effect.animatedShimmer) {
            val transition = rememberInfiniteTransition(label = "nick_shimmer")
            transition.animateFloat(
                initialValue = 0f,
                targetValue = periodPx,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3600, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "nick_shift"
            ).value
        } else {
            160f
        }
        val seamlessColors = remember(effect.key) {
            if (effect.gradientColors.size >= 2) {
                effect.gradientColors + effect.gradientColors.reversed().drop(1)
            } else {
                effect.gradientColors + effect.gradientColors
            }
        }
        val brush = Brush.linearGradient(
            colors = seamlessColors,
            start = Offset(shift, 0f),
            end = Offset(shift + periodPx, 80f),
            tileMode = TileMode.Repeated
        )
        Text(
            text = nickname,
            style = TextStyle(
                brush = brush,
                fontSize = fontSize,
                fontWeight = fontWeight,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = maxLines,
            softWrap = maxLines > 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
    }
}

@Composable
fun ProfileBannerBackground(
    bannerKey: String?,
    modifier: Modifier = Modifier,
    animate: Boolean = true
) {
    androidx.compose.animation.Crossfade(
        targetState = bannerKey,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        modifier = modifier,
        label = "profile_banner_crossfade"
    ) { resolvedKey ->
        val banner = ProfileCosmeticsCatalog.findBannerTheme(resolvedKey)
        if (banner != null) {
            val fxTier = LocalFxTier.current
            val phase = if (animate) {
                val transition = rememberInfiniteTransition(label = "profile_banner")
                transition.animateFloat(
                    initialValue = 0f,
                    targetValue = (PI * 2.0).toFloat(),
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 8400, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "banner_phase"
                ).value
            } else {
                0.9f
            }

            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .realBackdropBlur(26.dp, fxTier, allowOnLite = true)
                ) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas

                    // 1. Base rich vertical glass gradient
                    drawRect(
                        brush = Brush.verticalGradient(banner.baseColors)
                    )

                    // 2. Drifting blurred Liquid Glass ambient mesh orbs
                    val orb1Center = Offset(
                        x = w * (0.22f + 0.08f * cos(phase)),
                        y = h * (0.28f + 0.09f * sin(phase))
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                banner.accentColor.copy(alpha = 0.30f),
                                banner.accentColor.copy(alpha = 0.11f),
                                Color.Transparent
                            ),
                            center = orb1Center,
                            radius = (w * 0.46f).coerceAtLeast(36f)
                        ),
                        radius = (w * 0.46f).coerceAtLeast(36f),
                        center = orb1Center
                    )

                    val orb2Center = Offset(
                        x = w * (0.78f + 0.09f * sin(phase + 1.4f)),
                        y = h * (0.36f + 0.10f * cos(phase + 0.8f))
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                banner.secondaryAccent.copy(alpha = 0.28f),
                                banner.secondaryAccent.copy(alpha = 0.09f),
                                Color.Transparent
                            ),
                            center = orb2Center,
                            radius = (w * 0.44f).coerceAtLeast(36f)
                        ),
                        radius = (w * 0.44f).coerceAtLeast(36f),
                        center = orb2Center
                    )

                    val orb3Center = Offset(
                        x = w * (0.50f + 0.12f * cos(phase * 2f + 2.1f)),
                        y = h * (0.72f + 0.07f * sin(phase + 2.3f))
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.12f),
                                banner.accentColor.copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = orb3Center,
                            radius = (w * 0.38f).coerceAtLeast(28f)
                        ),
                        radius = (w * 0.38f).coerceAtLeast(28f),
                        center = orb3Center
                    )

                    // 3. Soft sweeping diagonal Liquid Glass specular highlight
                    val sheenProgress = 0.5f + 0.5f * sin(phase)
                    val sheenCenterX = w * (-0.15f + sheenProgress * 1.30f)
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.085f),
                                Color.Transparent
                            ),
                            start = Offset(sheenCenterX - w * 0.22f, 0f),
                            end = Offset(sheenCenterX + w * 0.22f, h)
                        )
                    )
                }

                // Crisp bokeh sparkles & top specular hairline rim over blurred backdrop
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas

                    val sparklePositions = listOf(
                        0.12f to 0.20f,
                        0.34f to 0.14f,
                        0.66f to 0.17f,
                        0.88f to 0.26f,
                        0.22f to 0.46f,
                        0.78f to 0.50f,
                        0.48f to 0.34f,
                        0.58f to 0.78f
                    )
                    sparklePositions.forEachIndexed { idx, (fx, fy) ->
                        val driftX = cos(phase + idx * 1.1f) * 7f
                        val driftY = sin(phase + idx * 1.3f) * 5f
                        val alpha = 0.24f + 0.26f * ((sin(phase * 2f + idx * 0.9f) + 1f) * 0.5f)
                        val center = Offset(w * fx + driftX, h * fy + driftY)
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(
                                    banner.accentColor.copy(alpha = alpha * 0.5f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = 15f
                            ),
                            radius = 15f,
                            center = center
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = alpha),
                            radius = if (idx % 2 == 0) 2.6f else 1.8f,
                            center = center
                        )
                    }

                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.36f),
                                banner.accentColor.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.36f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(0f, 1f),
                        end = Offset(w, 1f),
                        strokeWidth = 1.5f
                    )
                }
            }
        }
    }
}
