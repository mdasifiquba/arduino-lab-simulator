package com.example.mycompose.simulator.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AppColorScheme = darkColorScheme(
    primary = ArduinoTeal,
    onPrimary = Color.White,
    primaryContainer = ArduinoTealLight,
    onPrimaryContainer = NeonTeal,
    secondary = NeonCyan,
    onSecondary = Color(0xFF04111E),
    tertiary = NeonPurple,
    background = LabBgTop,
    onBackground = TextPrimary,
    surface = LabCardTop,
    onSurface = TextPrimary,
    surfaceVariant = LabBgMid,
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
