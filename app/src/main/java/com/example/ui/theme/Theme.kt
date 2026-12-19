package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = CasbahCobalt,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD2ECF7),
    onPrimaryContainer = CasbahDeepNavy,
    secondary = HeritageGold,
    onSecondary = Color(0xFF2A1B00),
    secondaryContainer = Color(0xFFFDF0CC),
    onSecondaryContainer = HeritageGoldDark,
    tertiary = AtlasEmerald,
    onTertiary = Color.White,
    tertiaryContainer = AtlasEmeraldContainer,
    onTertiaryContainer = Color(0xFF063D27),
    error = EnemyCoralRed,
    onError = Color.White,
    background = CasbahCream,
    onBackground = TextDarkInk,
    surface = Color(0xFFF9FCFE),
    onSurface = TextDarkInk,
    surfaceVariant = CasbahWarmSurface,
    onSurfaceVariant = TextMutedInk,
    outline = Color(0xFFBBD0DE),
)

private val DarkColorScheme = darkColorScheme(
    primary = CasbahSky,
    onPrimary = CasbahDeepNavy,
    primaryContainer = Color(0xFF16425E),
    onPrimaryContainer = Color(0xFFD7F1FF),
    secondary = HeritageGoldLight,
    onSecondary = Color(0xFF2B1C00),
    secondaryContainer = Color(0xFF4F380A),
    onSecondaryContainer = Color(0xFFFFEAB0),
    tertiary = AtlasEmeraldLight,
    onTertiary = Color(0xFF002D1C),
    tertiaryContainer = Color(0xFF0F4E36),
    onTertiaryContainer = Color(0xFFC5F7E0),
    error = Color(0xFFFF7F75),
    onError = Color(0xFF3E0805),
    background = DarkSurface,
    onBackground = Color(0xFFEAF1F6),
    surface = Color(0xFF17293B),
    onSurface = Color(0xFFEAF1F6),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB3C8DA),
    outline = Color(0xFF39526B)
)

@Composable
fun ClashOfDzTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
