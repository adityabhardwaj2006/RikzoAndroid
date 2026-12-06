package com.aditya.rikzo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ERickshawDarkColorScheme = darkColorScheme(
    primary = CoralPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3E1F18),
    onPrimaryContainer = Color(0xFFFFDBCF),
    secondary = GoldAccent,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF3A331E),
    onSecondaryContainer = Color(0xFFFFF0B3),
    tertiary = EmeraldGreen,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF123820),
    onTertiaryContainer = Color(0xFFB9F6CA),
    background = DarkBackground,
    onBackground = OnDarkText,
    surface = DarkSurface,
    onSurface = OnDarkText,
    surfaceVariant = DarkCardSurface,
    onSurfaceVariant = OnDarkMuted,
    outline = Color(0xFF484848)
)

@Composable
fun RikzoTheme(
    darkTheme: Boolean = true, // Default to sleek E-Rickshaw dark theme
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ERickshawDarkColorScheme,
        typography = Typography,
        content = content
    )
}
