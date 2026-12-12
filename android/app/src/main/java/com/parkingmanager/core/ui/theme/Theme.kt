package com.parkingmanager.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object PmColors {
    val Bg = Color(0xFFF5F6FA)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceAlt = Color(0xFFF0F2F7)
    val Ink = Color(0xFF0B1220)
    val Mute = Color(0xFF667085)
    val Line = Color(0xFFE4E7EC)
    val Primary = Color(0xFF2447D8)
    val PrimaryBg = Color(0xFFE9EEFF)
    val Green = Color(0xFF067647)
    val GreenBg = Color(0xFFE3F6EC)
    val Amber = Color(0xFFB54708)
    val AmberBg = Color(0xFFFFF1DB)
    val Red = Color(0xFFB42318)
    val RedBg = Color(0xFFFDE8E6)
}

private val LightColors = lightColorScheme(
    primary = PmColors.Primary,
    onPrimary = Color.White,
    primaryContainer = PmColors.PrimaryBg,
    onPrimaryContainer = PmColors.Primary,
    secondary = PmColors.Green,
    onSecondary = Color.White,
    secondaryContainer = PmColors.GreenBg,
    onSecondaryContainer = PmColors.Green,
    error = PmColors.Red,
    onError = Color.White,
    background = PmColors.Bg,
    onBackground = PmColors.Ink,
    surface = PmColors.Surface,
    onSurface = PmColors.Ink,
    surfaceVariant = PmColors.SurfaceAlt,
    onSurfaceVariant = PmColors.Mute,
    outline = PmColors.Line,
    outlineVariant = PmColors.Line
)

private val AccessibleTypography = Typography(
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, color = PmColors.Ink),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = PmColors.Ink),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = PmColors.Ink),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, color = PmColors.Ink),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, color = PmColors.Mute),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
)

@Composable
fun ParkingManagerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = AccessibleTypography,
        content = content
    )
}
