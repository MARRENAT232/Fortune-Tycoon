package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.utils.EpochTheme

private val DarkColorScheme = darkColorScheme(
    primary = AppleAccentBlue,
    secondary = AppleAccentBlueLight,
    tertiary = MoneyGreen,
    background = Color(0xFF060B16),
    surface = Color(0xFF10162A),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = TextLight,
    onSurface = TextLight,
    outline = Color(0x33FFFFFF)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force premium dark theme by default
    dynamicColor: Boolean = false, // Disable dynamic colors to preserve premium branding
    epochTheme: EpochTheme? = null,
    content: @Composable () -> Unit
) {
    val colorScheme = if (epochTheme != null) {
        val onPrim = if (epochTheme.primaryColor.luminance() > 0.55f) Color(0xFF080C14) else Color.White
        darkColorScheme(
            primary = epochTheme.primaryColor,
            secondary = epochTheme.accentColor,
            tertiary = MoneyGreen,
            background = Color(0xFF060B16),
            surface = Color(0xFF10162A),
            onPrimary = onPrim,
            onSecondary = Color.White,
            onBackground = TextLight,
            onSurface = TextLight,
            outline = Color(0x33FFFFFF)
        )
    } else {
        DarkColorScheme
    }

    val currentDensity = LocalDensity.current
    val configuration = LocalConfiguration.current
    val widthScale = if (configuration.screenWidthDp in 1..379) {
        (configuration.screenWidthDp.toFloat() / 380f).coerceIn(0.82f, 1.0f)
    } else {
        1.0f
    }
    val optimizedDensity = remember(currentDensity.density, currentDensity.fontScale, widthScale) {
        Density(
            density = currentDensity.density * widthScale,
            fontScale = currentDensity.fontScale.coerceIn(0.85f, 1.0f)
        )
    }

    CompositionLocalProvider(LocalDensity provides optimizedDensity) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
