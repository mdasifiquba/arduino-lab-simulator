package com.example.mycompose.simulator.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val ArduinoTeal = Color(0xFF0D9488)
val ArduinoTealDark = Color(0xFF0F766E)
val ArduinoTealLight = Color(0xFFCCFBF1)
val ArduinoCyan = Color(0xFF0284C7)
val ActionBlue = Color(0xFF2563EB)
val ActionBlueDark = Color(0xFF1D4ED8)
val SimPurple = Color(0xFF7C3AED)
val SimPlayGreen = Color(0xFF10B981)
val SimAddBlue = Color(0xFF0284C7)

val SurfaceLight = Color(0xFFEAF1FA)
val CardBorder = Color(0xFFCBD8EA)
val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF475569)
val CodeBg = Color(0xFFF8FAFC)
val CanvasBgLight = Color(0xFFE8ECEF)
val CanvasBgDark = Color(0xFF0F1726)
val SerialBg = Color(0xFFF1F5F9)

// Accent tokens
val NeonCyan = Color(0xFF0EA5E9)
val NeonTeal = Color(0xFF14B8A6)
val NeonPurple = Color(0xFF8B5CF6)
val NeonAmber = Color(0xFFF59E0B)
val NeonEmerald = Color(0xFF10B981)

@Immutable
data class LabPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val headerTop: Color,
    val headerBottom: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardSocket: Color,
    val lipShadow: Color,
    val dockBg: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val codeBg: Color,
    val serialBg: Color,
    val accentTeal: Color,
    val accentCyan: Color,
    val accentPurple: Color,
    val chipFillActive: Color
)

val LightLabPalette = LabPalette(
    isDark = false,
    bgTop = Color(0xFFEAF1FB),
    bgMid = Color(0xFFF5F9FF),
    bgBottom = Color(0xFFE1EBF8),
    headerTop = Color(0xFFFFFFFF),
    headerBottom = Color(0xFFECF3FC),
    cardTop = Color(0xFFFFFFFF),
    cardBottom = Color(0xFFF1F6FD),
    cardSocket = Color(0xFFE2ECF8),
    lipShadow = Color(0xFFB9CAE0),
    dockBg = Color(0xFFFFFFFF),
    border = Color(0xFFC8D7EA),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    codeBg = Color(0xFFF8FAFC),
    serialBg = Color(0xFFF1F5F9),
    accentTeal = Color(0xFF0D9488),
    accentCyan = Color(0xFF0284C7),
    accentPurple = Color(0xFF7C3AED),
    chipFillActive = Color(0xFFCCFBF1)
)

val DarkLabPalette = LabPalette(
    isDark = true,
    bgTop = Color(0xFF070D19),
    bgMid = Color(0xFF0E192E),
    bgBottom = Color(0xFF070E1C),
    headerTop = Color(0xFF142442),
    headerBottom = Color(0xFF0C162A),
    cardTop = Color(0xFF192946),
    cardBottom = Color(0xFF101B30),
    cardSocket = Color(0xFF091120),
    lipShadow = Color(0xFF040811),
    dockBg = Color(0xFF0B1426),
    border = Color(0xFF263B5E),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    codeBg = Color(0xFF0A1220),
    serialBg = Color(0xFF09111E),
    accentTeal = Color(0xFF2DD4BF),
    accentCyan = Color(0xFF38BDF8),
    accentPurple = Color(0xFFA855F7),
    chipFillActive = Color(0xFF134E4A)
)

val LocalLabPalette = staticCompositionLocalOf { LightLabPalette }

// Compatibility aliases used by any callers referencing legacy dark constants
val LabBgTop = Color(0xFF070D19)
val LabBgMid = Color(0xFF0E192E)
val LabBgBottom = Color(0xFF070E1C)
val LabHeaderTop = Color(0xFF142442)
val LabHeaderBottom = Color(0xFF0C162A)
val LabCardTop = Color(0xFF192946)
val LabCardBottom = Color(0xFF101B30)
val LabCardSocket = Color(0xFF091120)
val LabLipShadow = Color(0xFF040811)
val LabDockBg = Color(0xFF0B1426)
