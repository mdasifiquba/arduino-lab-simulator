package com.example.mycompose.simulator.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AppColorScheme = lightColorScheme(
    primary = ArduinoTeal,
    onPrimary = Color.White,
    primaryContainer = ArduinoTealLight,
    onPrimaryContainer = ArduinoTealDark,
    secondary = ActionBlue,
    onSecondary = Color.White,
    tertiary = SimPurple,
    background = SurfaceLight,
    onBackground = TextPrimary,
    surface = Color.White,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = TextSecondary,
    outline = CardBorder
)

@Composable
fun ComposeEmptyActivityTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography = Typography,
        content = content
    )
}
