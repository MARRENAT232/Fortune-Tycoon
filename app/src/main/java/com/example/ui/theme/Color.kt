package com.example.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Apple Liquid Glass & iOS Design System Tokens for FortuneTycoon.
 * 
 * Strict single-accent palette (Apple Gold), authentic iOS system semantics,
 * 100%/60%/35% text contrast hierarchy, and clean crystal-transparent liquid glass.
 */

// ==================== 1. BASE BACKGROUNDS (No pure #000/#FFF on large surfaces) ====================
val ObsidianBackground = Color(0xFF0C0D14) // Deep obsidian core
val ObsidianSurface    = Color(0xFF121422) // Elevated surface
val ObsidianCard       = Color(0xFF181B2B) // High-contrast container base
val ObsidianGlassBackdrop = Color(0x990C0D14) // 60% translucent glass backplane

// ==================== 2. PRIMARY ACCENTS & CORE SEMANTICS (STRICT USER SPEC) ====================
// Акцент интерфейса (навигация, активные состояния, аватар, «Текущая Эпоха», плитки иконок): голубой #0A84FF
val AppleAccentBlue      = Color(0xFF0A84FF)
val AppleAccentBlueLight = Color(0xFF64B5FF) // Светлый вариант для текста на тёмном фоне
val AppleAccentBlueTile  = Color(0x290A84FF) // 16% тонировка плиток иконок

// Деньги («Баланс», чип денег, монета): зелёный #30D158
val MoneyGreen           = Color(0xFF30D158)

// Имущество: основной белый #FFFFFF (не зелёный)
val PropertyWhite        = Color(0xFFFFFFFF)

// Кристаллы: бирюзовый #64D2FF
val CrystalTeal          = Color(0xFF64D2FF)
val AppleAccentTurquoise = CrystalTeal

// Энергия: белый градиент #8CC8FF -> #FFFFFF (как слайдер яркости в iOS), оранжевый при нехватке
val EnergyGradientStart   = Color(0xFF8CC8FF)
val EnergyGradientEnd     = Color(0xFFFFFFFF)
val EnergyLow             = Color(0xFFFF9F0A)
val EnergyYellow          = EnergyGradientStart
val EnergyYellowEnd       = EnergyGradientEnd

// Основная кнопка: linear-gradient(180deg, #2F95FF, #0A6FE8)
val PrimaryButtonGradientStart = Color(0xFF2F95FF)
val PrimaryButtonGradientEnd   = Color(0xFF0A6FE8)
val PrimaryButtonBrush = Brush.verticalGradient(
    listOf(PrimaryButtonGradientStart, PrimaryButtonGradientEnd)
)

// Ниша: rgba(3,8,20,.32), ободок 1px rgba(255,255,255,.06)
val GlassNicheBackground = Color(0x52030814)
val GlassNicheBorder     = Color(0x0FFFFFFF)

// Внимание (плашка SIM): оранжевый #FF9F0A (заливка ~12%, ободок ~28%)
val AttentionOrange      = Color(0xFFFF9F0A)
val AttentionOrangeFill  = Color(0x1FFF9F0A) // 12% заливка
val AttentionOrangeBorder= Color(0x47FF9F0A) // 28% ободок

// Ошибка: #FF453A, только по смыслу
val ErrorRed             = Color(0xFFFF453A)
val AppleSystemRed       = ErrorRed

// Системные вспомогательные iOS токены
val AppleSystemGreen     = MoneyGreen
val AppleSystemBlue      = AppleAccentBlue
val AppleSystemOrange    = AttentionOrange
val AppleSystemTeal      = CrystalTeal
val AccentGold           = AppleAccentBlue     // Default UI accent mapped to AppleAccentBlue
val AccentGoldLight      = AppleAccentBlueLight
val AccentGoldDark       = Color(0xFF0066CC)
val AccentGoldSubtle     = AppleAccentBlueTile
val AccentGoldGlow       = Color(0x4D0A84FF)

// ==================== 3. TEXT & OPACITY HIERARCHY (100% / 60% / 35% / 8%) ====================
val Text100              = Color(0xFFFFFFFF) // 100% основной белый (контраст >= 4.5:1)
val Text85               = Color(0xD9FFFFFF) // 85% белый
val Text60               = Color(0x99FFFFFF) // 60% вторичный текст, подписи
val Text35               = Color(0x59FFFFFF) // 35% неактивное, сноски, замки
val White35              = Color(0x59FFFFFF) // 35% разделители, рамки замков
val White08              = Color(0x14FFFFFF) // 8% трек энергии, подложки
val TextPrimary          = Text100
val TextSecondary        = Text60
val TextTertiary         = Text35
val TextOnAccent         = Color(0xFFFFFFFF)

// ==================== 5. PURE LIQUID GLASS TOKENS (Clean & Transparent) ====================
val GlassLensTint      = Color(0x1AFFFFFF) // 10% pure white tint (crystal clear)
val GlassLensSpecular  = Color(0x8CFFFFFF) // 55% white top-left highlight glare
val GlassLensRefract   = Color(0x40FFFFFF) // 25% white bottom refraction
val GlassEdgeBright    = Color(0x66FFFFFF) // 40% crisp 1px border rim
val GlassEdgeSubtle    = Color(0x14FFFFFF) // 8% lateral edge fade
val GlassDropShadow    = Color(0x38000000) // Soft diffuse ambient shadow

// Glass Gradient Fills
val AppleLiquidGlassFill = Brush.verticalGradient(
    listOf(
        Color(0x28FFFFFF), // 16% at apex
        Color(0x0AFFFFFF)  // 4% at base
    )
)

val AppleLiquidGlassStrongFill = Brush.verticalGradient(
    listOf(
        Color(0x3DFFFFFF), // 24% at apex
        Color(0x14FFFFFF)  // 8% at base
    )
)

val AppleLiquidGlassTintedFill = Brush.verticalGradient(
    listOf(
        Color(0x33FFD60A), // 20% gold tint apex
        Color(0x0DFFD60A)  // 5% gold tint base
    )
)

// 1px Refraction Border Gradients (Stronger top-left, subtle sides)
val AppleLiquidGlassBorder = Brush.linearGradient(
    colors = listOf(
        Color(0x80FFFFFF), // Bright top-left specular reflection
        Color(0x18FFFFFF), // Soft lateral transparent falloff
        Color(0x44FFFFFF)  // Gentle bottom-right counter-glare
    ),
    start = Offset(0f, 0f),
    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
)

val AppleLiquidGlassBorderSubtle = Brush.linearGradient(
    colors = listOf(
        Color(0x4DFFFFFF),
        Color(0x0FFFFFFF),
        Color(0x28FFFFFF)
    )
)

val AppleLiquidGlassHighlightBorder = AppleLiquidGlassBorder

// Dynamic Ambient Radial Glows (Under-glass luminous waves like Reference 3)
val AppleAmbientWaveIndigo = Brush.radialGradient(
    colors = listOf(Color(0x2E5E5CE6), Color.Transparent),
    radius = 500f
)

val AppleAmbientWaveGold = Brush.radialGradient(
    colors = listOf(Color(0x26FFD60A), Color.Transparent),
    radius = 450f
)

// Button & Accent Gradients
val AppleGoldGradient = Brush.verticalGradient(
    listOf(AccentGoldLight, AccentGoldDark)
)

val AppleBlueGradient = Brush.verticalGradient(
    listOf(Color(0xFF2997FF), AppleSystemBlue)
)

val AppleEmeraldGradient = Brush.verticalGradient(
    listOf(Color(0xFF34C759), Color(0xFF248A3D))
)

val AppleDestructiveGradient = Brush.verticalGradient(
    listOf(Color(0xFFFF453A), Color(0xFFD70015))
)

val AppleLiquidGlassCardGradient = AppleLiquidGlassFill

// ==================== 6. BACKWARD COMPATIBILITY ALIASES ====================
val CarbonDark   = Color(0x300C0D18)
val SlateCard    = Color(0x38141C30)
val GoldAccent   = AccentGold
val DarkGold     = AccentGoldDark
val LightGold    = AccentGoldLight
val NeonGreen    = AppleSystemGreen
val AlertRed     = AppleSystemRed
val SteelGray    = Color(0x28FFFFFF)
val TextLight    = TextPrimary
val TextMuted    = TextSecondary
val SkyBlue      = AppleSystemBlue
val EmeraldMint  = AppleSystemGreen
val ForestGreen  = Color(0xFF248A3D)
val CrimsonRed   = AppleSystemRed
val AppleGlassUltraDark = Color(0xD90C0D14)
val AppleGlassDark      = Color(0xB3121422)
val AppleGlassCard      = Color(0x33FFFFFF)
val AppleGlassHighlight = GlassLensSpecular
val AppleGlassBorder    = GlassEdgeBright
val AppleGlassBorderSubtle = GlassEdgeSubtle
val AppleGlassInnerPill = Color(0x26FFFFFF)
val AppleDynamicIslandGradient = Brush.verticalGradient(
    listOf(
        Color(0xE6141624),
        Color(0xF00C0D14)
    )
)
val AppleSystemYellow = AccentGold
