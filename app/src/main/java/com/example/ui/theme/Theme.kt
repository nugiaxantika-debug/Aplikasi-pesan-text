package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class LasakExtraColors(
    val success: Color,
    val liveBadge: Color,
    val goldAccent: Color,
    val surfaceGlass: Color,
    val isDark: Boolean
)

val LocalLasakColors = staticCompositionLocalOf {
    LasakExtraColors(
        success = LasakEmerald,
        liveBadge = LasakCrimson,
        goldAccent = LasakGold,
        surfaceGlass = DarkSurfaceVariant,
        isDark = true
    )
}

private val LasakDarkColorScheme = darkColorScheme(
    primary = LasakCyan,
    onPrimary = Color(0xFF001F25),
    primaryContainer = LasakCyanContainerDark,
    onPrimaryContainer = LasakCyanOnContainerDark,
    secondary = LasakViolet,
    onSecondary = Color.White,
    secondaryContainer = LasakVioletContainerDark,
    onSecondaryContainer = LasakVioletOnContainerDark,
    tertiary = LasakGold,
    onTertiary = Color(0xFF281D00),
    tertiaryContainer = LasakGoldContainerDark,
    onTertiaryContainer = LasakGoldOnContainerDark,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = Color(0xFF111A2E),
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFF223254),
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = LasakCrimson,
    onError = Color.White,
    errorContainer = Color(0xFF4B1222),
    onErrorContainer = Color(0xFFFFD9E0)
)

private val LasakLightColorScheme = lightColorScheme(
    primary = LasakCyanDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFF6FC),
    onPrimaryContainer = Color(0xFF002026),
    secondary = LasakVioletDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE7FF),
    onSecondaryContainer = Color(0xFF23005C),
    tertiary = LasakGoldDeep,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF0C2),
    onTertiaryContainer = Color(0xFF2C1D00),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFE),
    surfaceContainer = Color(0xFFF0F4FC),
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFFD0DCED),
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LasakCrimsonDeep,
    onError = Color.White,
    errorContainer = Color(0xFFFFDADE),
    onErrorContainer = Color(0xFF410011)
)

val LasakShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LasakChatTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) LasakDarkColorScheme else LasakLightColorScheme
    val extras = LasakExtraColors(
        success = if (darkTheme) LasakEmerald else LasakEmeraldDeep,
        liveBadge = if (darkTheme) LasakCrimson else LasakCrimsonDeep,
        goldAccent = if (darkTheme) LasakGold else LasakGoldDeep,
        surfaceGlass = if (darkTheme) Color(0xCC111A2E) else Color(0xEEFFFFFF),
        isDark = darkTheme
    )

    CompositionLocalProvider(LocalLasakColors provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = LasakShapes,
            content = content
        )
    }
}
