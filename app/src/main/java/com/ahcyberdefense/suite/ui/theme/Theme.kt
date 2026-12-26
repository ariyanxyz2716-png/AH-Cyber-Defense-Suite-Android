package com.ahcyberdefense.suite.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object CyberColors {
    val ObsidianBg = Color(0xFF080D14)
    val SurfaceDark = Color(0xFF101826)
    val SurfaceElevated = Color(0xFF162235)
    val BorderSubtle = Color(0xFF22324A)

    val SecurityGreen = Color(0xFF00E676)
    val SecurityGreenMuted = Color(0xFF0E3323)
    val CyberBlue = Color(0xFF29B6F6)
    val CyberBlueMuted = Color(0xFF0D2B3E)

    val TextPrimary = Color(0xFFEDF2F7)
    val TextSecondary = Color(0xFF9FB0C7)

    val SeverityCritical = Color(0xFFFF5252)
    val SeverityHigh = Color(0xFFFF9100)
    val SeverityMedium = Color(0xFFFFD740)
    val SeverityLow = Color(0xFF40C4FF)
    val SeverityInfo = Color(0xFF90A4AE)
}

private val CyberDarkColorScheme = darkColorScheme(
    primary = CyberColors.SecurityGreen,
    onPrimary = Color(0xFF04140B),
    secondary = CyberColors.CyberBlue,
    onSecondary = Color(0xFF041521),
    background = CyberColors.ObsidianBg,
    onBackground = CyberColors.TextPrimary,
    surface = CyberColors.SurfaceDark,
    onSurface = CyberColors.TextPrimary,
    surfaceVariant = CyberColors.SurfaceElevated,
    onSurfaceVariant = CyberColors.TextSecondary,
    outline = CyberColors.BorderSubtle,
    error = CyberColors.SeverityCritical
)

private val CyberTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        letterSpacing = (-0.3).sp,
        color = CyberColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        color = CyberColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = CyberColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun AHCyberDefenseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CyberDarkColorScheme,
        typography = CyberTypography,
        content = content
    )
}
