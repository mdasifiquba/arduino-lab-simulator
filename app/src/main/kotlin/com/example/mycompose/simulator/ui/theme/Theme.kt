package com.example.mycompose.simulator.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = ArduinoTeal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF134E4A),
    onPrimaryContainer = Color(0xFF2DD4BF),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF04111E),
    tertiary = Color(0xFFA855F7),
    background = Color(0xFF070D19),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF192946),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF0E192E),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF263B5E)
)

private val LightColorScheme = lightColorScheme(
    primary = ArduinoTeal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF0F766E),
    secondary = ActionBlue,
    onSecondary = Color.White,
    tertiary = SimPurple,
    background = Color(0xFFEAF1FB),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2ECF8),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFC8D7EA)
)

@Composable
fun ComposeEmptyActivityTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkLabPalette else LightLabPalette
    CompositionLocalProvider(LocalLabPalette provides palette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = Typography,
            content = content
        )
    }
}
