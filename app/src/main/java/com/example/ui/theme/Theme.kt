package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = ArcadeEmerald,
    onPrimary = ArcadeOnEmerald,
    primaryContainer = Color(0xFF00391D),
    onPrimaryContainer = ArcadeEmerald,
    secondary = ArcadeBlue,
    onSecondary = ArcadeOnBlue,
    secondaryContainer = ArcadeBlueContainer,
    onSecondaryContainer = Color(0xFFD6E4FF),
    tertiary = ArcadeGold,
    onTertiary = Color(0xFF261E00),
    tertiaryContainer = ArcadeGoldContainer,
    onTertiaryContainer = ArcadeGold,
    error = ArcadeCrimson,
    onError = Color.White,
    errorContainer = ArcadeCrimsonContainer,
    onErrorContainer = Color(0xFFFFD9DF),
    background = ArcadeBgDark,
    onBackground = ArcadeTextPrimary,
    surface = ArcadeSurfaceDark,
    onSurface = ArcadeTextPrimary,
    surfaceVariant = ArcadeSurfaceVariantDark,
    onSurfaceVariant = ArcadeTextSecondary,
    surfaceContainerHigh = ArcadeSurfaceElevated,
    outline = ArcadeOutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = ArcadeEmeraldDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8FFE0),
    onPrimaryContainer = Color(0xFF00210E),
    secondary = ArcadeBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBE8FF),
    onSecondaryContainer = Color(0xFF001B4D),
    tertiary = Color(0xFFB28900),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF2B3),
    onTertiaryContainer = Color(0xFF261E00),
    error = ArcadeCrimson,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = ArcadeBgLight,
    onBackground = ArcadeTextPrimaryLight,
    surface = ArcadeSurfaceLight,
    onSurface = ArcadeTextPrimaryLight,
    surfaceVariant = ArcadeSurfaceVariantLight,
    onSurfaceVariant = ArcadeTextSecondaryLight,
    outline = ArcadeOutlineLight
)

@Composable
fun GameMakerHubTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
