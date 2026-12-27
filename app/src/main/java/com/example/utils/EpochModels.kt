package com.example.utils

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import android.graphics.Color as AndroidColor

data class EpochTheme(
    val key: String,                    // "yakutsk_90s", "dubai_2000s", "vegas", "neon_tokyo"
    val displayName: String,
    val primaryColor: Color,
    val accentColor: Color,
    val backgroundGradient: List<Color>,
    val winColor: Color,
    val lossColor: Color,
    val fontFamily: FontFamily = FontFamily.Default,
    val iconStyleKey: String
)

data class EpochItemSkin(
    val epochKey: String,
    val baseItemKey: String,
    val displayNameOverride: String?,
    val iconEmoji: String
)

val EPOCH_LIST = listOf(
    EpochTheme(
        key = "yakutsk_90s",
        displayName = "Якутск, 90-е",
        primaryColor = Color(0xFF90CAF9),       // Cold blue
        accentColor = Color(0xFFB0BEC5),        // Blue gray
        backgroundGradient = listOf(Color(0xFF0F1A24), Color(0xFF05080C)), // Dark slate navy
        winColor = Color(0xFF81C784),
        lossColor = Color(0xFFE57373),
        iconStyleKey = "retro_90s"
    ),
    EpochTheme(
        key = "dubai_2000s",
        displayName = "Дубай, 2000-е",
        primaryColor = Color(0xFF2575FC),       // Luxury Sapphire Blue (clean theme)
        accentColor = Color(0xFF64B5FF),        // Ice blue
        backgroundGradient = listOf(Color(0xFF0F1E36), Color(0xFF070B14)), // Deep luxury navy
        winColor = Color(0xFF4CAF50),
        lossColor = Color(0xFFF44336),
        iconStyleKey = "luxury_gold"
    ),
    EpochTheme(
        key = "vegas",
        displayName = "Vegas",
        primaryColor = Color(0xFFE040FB),       // Vibrant magenta
        accentColor = Color(0xFF00E5FF),        // Casino cyan
        backgroundGradient = listOf(Color(0xFF2C0B40), Color(0xFF0E0216)), // Electric purple-black
        winColor = Color(0xFF00E676),
        lossColor = Color(0xFFFF1744),
        iconStyleKey = "casino_neon"
    ),
    EpochTheme(
        key = "neon_tokyo",
        displayName = "Неоновый Токио",
        primaryColor = Color(0xFF00E5FF),       // Cyberpunk Cyan
        accentColor = Color(0xFFFF4081),        // Cyberpunk Hot Pink
        backgroundGradient = listOf(Color(0xFF06141D), Color(0xFF02060A)), // Hologram blue-black
        winColor = Color(0xFF00FF87),
        lossColor = Color(0xFFFF0055),
        iconStyleKey = "cyberpunk"
    )
)

// Helper to shift color hue deterministically based on seed
fun shiftHue(color: Color, degrees: Float): Color {
    val hsv = FloatArray(3)
    AndroidColor.RGBToHSV(
        (color.red * 255).toInt(),
        (color.green * 255).toInt(),
        (color.blue * 255).toInt(),
        hsv
    )
    hsv[0] = (hsv[0] + degrees) % 360f
    if (hsv[0] < 0f) hsv[0] += 360f
    val argb = AndroidColor.HSVToColor((color.alpha * 255).toInt(), hsv)
    return Color(argb)
}

// Procedural variation logic: shifts colors based on variantSeed (if any)
fun applyVariantShift(baseEpoch: EpochTheme, seed: Long): EpochTheme {
    if (seed == 0L) return baseEpoch
    val degrees = (seed % 360L).toFloat()
    if (degrees == 0f) return baseEpoch

    val newPrimary = shiftHue(baseEpoch.primaryColor, degrees)
    val newAccent = shiftHue(baseEpoch.accentColor, degrees)
    val newGradient = baseEpoch.backgroundGradient.map { shiftHue(it, degrees / 2f) }

    return baseEpoch.copy(
        primaryColor = newPrimary,
        accentColor = newAccent,
        backgroundGradient = newGradient
    )
}

// Global mapping function for dynamic items display
object EpochSkinMapper {
    private val skinMap: Map<Pair<String, String>, EpochItemSkin> by lazy {
        EPOCH_ITEM_SKINS.associateBy { it.epochKey to it.baseItemKey }
    }

    /**
     * Get customized name and emoji for an item in a specific epoch.
     * Safely falls back to default if no custom skin exists.
     */
    fun getItemDisplay(epochKey: String, baseItemKey: String, defaultName: String, defaultEmoji: String): Pair<String, String> {
        if (GameData.cars.any { it.key == baseItemKey }) {
            return defaultName to defaultEmoji
        }
        val skin = skinMap[epochKey to baseItemKey] ?: return defaultName to defaultEmoji
        return (skin.displayNameOverride ?: defaultName) to skin.iconEmoji
    }
}

val EPOCH_ITEM_SKINS = listOf(
    // === Yakutsk 90s ===
    EpochItemSkin("yakutsk_90s", "zhiguli", "Классика 90-х", "🚗"),
    EpochItemSkin("yakutsk_90s", "kia_rio", "Городской седан", "🚗"),
    EpochItemSkin("yakutsk_90s", "toyora_mark", "Toyota Mark II '90", "🏎️"),
    EpochItemSkin("yakutsk_90s", "subaru_wrx", "Зимний ралли-кар", "🚙"),
    EpochItemSkin("yakutsk_90s", "toyota_camry", "Бизнес-седан 3.5", "🚘"),
    EpochItemSkin("yakutsk_90s", "ford_mustang", "Классический Mustang", "🏎️"),
    EpochItemSkin("yakutsk_90s", "mercedas_e", "Mercedes S-Class (W140)", "🕶️"),
    EpochItemSkin("yakutsk_90s", "bavaria_m5", "BMW M5 (E34)", "⬛"),
    EpochItemSkin("yakutsk_90s", "bmw_m3", "BMW M3 Классика", "⚡"),
    EpochItemSkin("yakutsk_90s", "aura_rs6", "Audi Спортивный", "🐺"),
    EpochItemSkin("yakutsk_90s", "shawarma", "Уличное кафе", "☕"),
    EpochItemSkin("yakutsk_90s", "carwash", "Городская Мойка", "🧼"),
    EpochItemSkin("yakutsk_90s", "trailer", "Уютный домик", "⛺"),
    EpochItemSkin("yakutsk_90s", "studio", "Квартира в центре", "🏢"),

    // === Dubai 2000s ===
    EpochItemSkin("dubai_2000s", "zhiguli", "Desert Beetle", "🦂"),
    EpochItemSkin("dubai_2000s", "kia_rio", "Al-Karak Sedan", "🐫"),
    EpochItemSkin("dubai_2000s", "toyora_mark", "JDM Desert Drifter", "🏜️"),
    EpochItemSkin("dubai_2000s", "subaru_wrx", "Dune WRX", "🌀"),
    EpochItemSkin("dubai_2000s", "toyota_camry", "Sheikh's Cruiser", "👑"),
    EpochItemSkin("dubai_2000s", "mercedas_e", "Executive Oasis", "💼"),
    EpochItemSkin("dubai_2000s", "bavaria_m5", "Gold Bavaria Cruiser", "🔥"),
    EpochItemSkin("dubai_2000s", "shawarma", "Habibi Shawarma", "🌯"),
    EpochItemSkin("dubai_2000s", "carwash", "Oasis Auto Spa", "✨"),
    EpochItemSkin("dubai_2000s", "trailer", "Dune Tent", "⛺"),
    EpochItemSkin("dubai_2000s", "studio", "Marina Studio", "🏙️"),

    // === Vegas ===
    EpochItemSkin("vegas", "zhiguli", "Neon Gambler", "🎲"),
    EpochItemSkin("vegas", "kia_rio", "Vegas Yellow Cab", "🚕"),
    EpochItemSkin("vegas", "toyora_mark", "Drift Roulette", "🎰"),
    EpochItemSkin("vegas", "toyota_camry", "Jackpot Camry", "💰"),
    EpochItemSkin("vegas", "mercedas_e", "High Roller E-Class", "💵"),
    EpochItemSkin("vegas", "bavaria_m5", "Sin City Bavaria", "😈"),
    EpochItemSkin("vegas", "shawarma", "Casino Diner", "🍔"),
    EpochItemSkin("vegas", "carwash", "Jackpot Wash", "🚿"),
    EpochItemSkin("vegas", "trailer", "Vegas Motel Room", "🏨"),
    EpochItemSkin("vegas", "studio", "Downtown Condo", "🏢"),

    // === Neon Tokyo ===
    EpochItemSkin("neon_tokyo", "zhiguli", "Retro-Retro Retrofit", "🤖"),
    EpochItemSkin("neon_tokyo", "kia_rio", "Neo-Rio Cyber", "🖲️"),
    EpochItemSkin("neon_tokyo", "toyora_mark", "Kyoto Drift Monster", "🏮"),
    EpochItemSkin("neon_tokyo", "toyota_camry", "Shinjuku Camry", "⚡"),
    EpochItemSkin("neon_tokyo", "mercedas_e", "Neo-Tokyo Exec", "🕴️"),
    EpochItemSkin("neon_tokyo", "bavaria_m5", "Bavaria Cyber-M5", "🧬"),
    EpochItemSkin("neon_tokyo", "shawarma", "Synthesized Ramen", "🍜"),
    EpochItemSkin("neon_tokyo", "carwash", "Cyber Sonic Clean", "🌀"),
    EpochItemSkin("neon_tokyo", "trailer", "Capsule Pod", "🛌"),
    EpochItemSkin("neon_tokyo", "studio", "Akihabara Studio", "🗼")
)
