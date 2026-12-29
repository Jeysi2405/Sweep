package com.jeysi.sweep.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object SweepColors {
  val Background = Color(0xFF0B0B0D)
  val Surface = Color(0xFF141418)
  val SurfaceElevated = Color(0xFF1E1E24)
  val SurfacePressed = Color(0xFF282832)
  val Border = Color(0x14FFFFFF)
  val BorderStrong = Color(0x28FFFFFF)
  val Ink = Color(0xFFF4F4F8)
  val InkMuted = Color(0xFF90909A)
  val Keep = Color(0xFF22C55E)
  val KeepWash = Color(0x2622C55E)
  val KeepBorder = Color(0x6622C55E)
  val Delete = Color(0xFFEF4444)
  val DeleteWash = Color(0x26EF4444)
  val DeleteBorder = Color(0x66EF4444)
  val Accent = Color(0xFF38BDF8)
  val AccentWash = Color(0x2438BDF8)
  val PillDark = Color(0xCC0B0B0D)
}

private val SweepDarkColorScheme = darkColorScheme(
  primary = SweepColors.Ink,
  onPrimary = SweepColors.Background,
  secondary = SweepColors.Keep,
  onSecondary = SweepColors.Background,
  tertiary = SweepColors.Accent,
  onTertiary = SweepColors.Background,
  background = SweepColors.Background,
  onBackground = SweepColors.Ink,
  surface = SweepColors.Surface,
  onSurface = SweepColors.Ink,
  surfaceVariant = SweepColors.SurfaceElevated,
  onSurfaceVariant = SweepColors.InkMuted,
  error = SweepColors.Delete,
  onError = SweepColors.Background,
  outline = SweepColors.BorderStrong,
  outlineVariant = SweepColors.Border,
)

private val SweepTypography = Typography(
  headlineMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Bold,
    fontSize = 24.sp,
    letterSpacing = (-0.5).sp,
    color = SweepColors.Ink,
  ),
  titleLarge = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Bold,
    fontSize = 20.sp,
    letterSpacing = (-0.3).sp,
    color = SweepColors.Ink,
  ),
  titleMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 16.sp,
    color = SweepColors.Ink,
  ),
  bodyMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    color = SweepColors.Ink,
  ),
  bodySmall = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    color = SweepColors.InkMuted,
  ),
  labelLarge = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    color = SweepColors.Ink,
  ),
  labelMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    color = SweepColors.InkMuted,
  ),
  labelSmall = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.sp,
    letterSpacing = 0.2.sp,
    color = SweepColors.Ink,
  ),
)

@Composable
fun SweepTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = SweepDarkColorScheme,
    typography = SweepTypography,
    content = content,
  )
}
