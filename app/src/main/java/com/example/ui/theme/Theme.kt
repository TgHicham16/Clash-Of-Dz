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
    primaryContainer = Color(0xFFD2ECF9),
    onPrimaryContainer = CasbahDeepNavy,
    secondary = HeritageGold,
    onSecondary = Color(0xFF2B1C00),
    secondaryContainer = Color(0xFFFFEDC2),
    onSecondaryContainer = HeritageGoldDark,
    tertiary = AtlasEmerald,
    onTertiary = Color.White,
    tertiaryContainer = AtlasEmeraldContainer,
    onTertiaryContainer = Color(0xFF043B24),
    error = EnemyCoralRed,
    onError = Color.White,
    background = CasbahCream,
    onBackground = TextDarkInk,
    surface = Color(0xFFFFFDF8),
    onSurface = TextDarkInk,
    surfaceVariant = CasbahWarmSurface,
    onSurfaceVariant = TextMutedInk,
    outline = Color(0xFFCBBBA1)
)

private val DarkColorScheme = darkColorScheme(
    primary = CasbahSky,
    onPrimary = CasbahDeepNavy,
    primaryContainer = Color(0xFF144363),
    onPrimaryContainer = Color(0xFFD5F0FF),
    secondary = HeritageGoldLight,
    onSecondary = Color(0xFF2E1E00),
    secondaryContainer = Color(0xFF5A3C00),
    onSecondaryContainer = Color(0xFFFFE7A3),
    tertiary = AtlasEmeraldLight,
    onTertiary = Color(0xFF002E1C),
    tertiaryContainer = Color(0xFF0C5236),
    onTertiaryContainer = Color(0xFFC0F7DC),
    error = Color(0xFFFF7A6E),
    onError = Color(0xFF3F0603),
    background = DarkSurface,
    onBackground = Color(0xFFF3EFE6),
    surface = Color(0xFF15283B),
    onSurface = Color(0xFFF3EFE6),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB5C7D8),
    outline = Color(0xFF3B556E)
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
