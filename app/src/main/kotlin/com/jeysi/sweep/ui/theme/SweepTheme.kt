package com.jeysi.sweep.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.sweep.R

val GoogleSansFamily = FontFamily(
  Font(R.font.google_sans_regular, FontWeight.Normal),
  Font(R.font.google_sans_medium, FontWeight.Medium),
  Font(R.font.google_sans_semibold, FontWeight.SemiBold),
  Font(R.font.google_sans_bold, FontWeight.Bold),
)

/**
 * 4dp micro / 8dp macro spacing rhythm (Fluent 2, Atlassian, Carbon).
 */
object SweepSpacing {
  val xs = 4.dp
  val sm = 8.dp
  val md = 12.dp
  val lg = 16.dp
  val xl = 24.dp
  val xxl = 32.dp
}

/**
 * Unified corner radius scale across cards, controls, dialogs, and pills.
 */
object SweepRadius {
  val sm = 8.dp
  val md = 12.dp
  val lg = 16.dp
  val xl = 24.dp
  val pill = 999.dp
}

/**
 * Accessible touch targets (Apple HIG / Material 3) & floating nav clearance.
 */
object SweepSize {
  val touchMin = 48.dp
  val compactButton = 40.dp
  val primaryButton = 52.dp
  val iconSm = 16.dp
  val iconMd = 20.dp
  val iconLg = 24.dp
  val topBarContentHeight = 56.dp
  val floatingNavBarHeight = 72.dp
  val floatingNavClearance = 100.dp
}

object SweepColors {
  val Background = Color(0xFF0B0B0D)
  val PhotoFrameBg = Color(0xFF0F0F13)
  val Surface = Color(0xFF141418)
  val SurfaceFloating = Color(0xFF181820)
  val SurfaceFloatingActive = Color(0xFF282834)
  val FrostedTopStrong = Color(0xDB121218)
  val FrostedTopMid = Color(0xB814141C)
  val FrostedChipBg = Color(0x99242430)
  val FrostedBorder = Color(0x2EFFFFFF)
  val SurfaceElevated = Color(0xFF1E1E24)
  val SurfacePressed = Color(0xFF282832)
  val Border = Color(0x14FFFFFF)
  val BorderStrong = Color(0x2BFFFFFF)
  val Ink = Color(0xFFF4F4F8)
  val InkMuted = Color(0xFF90909A)
  val Keep = Color(0xFF22C55E)
  val KeepWash = Color(0x2622C55E)
  val KeepSolidBg = Color(0xFF162B20)
  val KeepBorder = Color(0x6622C55E)
  val Delete = Color(0xFFEF4444)
  val DeleteWash = Color(0x26EF4444)
  val DeleteSolidBg = Color(0xFF2E181C)
  val DeleteBorder = Color(0x66EF4444)
  val NeutralSolidBg = Color(0xFF262630)
  val Accent = Color(0xFF38BDF8)
  val AccentWash = Color(0x2438BDF8)
  val PillDark = Color(0xCC0B0B0D)
}

object SweepText {
  fun tabular(
    size: TextUnit,
    weight: FontWeight = FontWeight.Medium,
    color: Color = SweepColors.Ink,
  ): TextStyle = TextStyle(
    fontFamily = GoogleSansFamily,
    fontWeight = weight,
    fontSize = size,
    color = color,
    fontFeatureSettings = "tnum",
  )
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
    fontFamily = GoogleSansFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 24.sp,
    letterSpacing = (-0.4).sp,
    color = SweepColors.Ink,
  ),
  titleLarge = TextStyle(
    fontFamily = GoogleSansFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 20.sp,
    letterSpacing = (-0.3).sp,
    color = SweepColors.Ink,
  ),
  titleMedium = TextStyle(
    fontFamily = GoogleSansFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 16.sp,
    color = SweepColors.Ink,
  ),
  bodyLarge = TextStyle(
    fontFamily = GoogleSansFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    color = SweepColors.Ink,
  ),
  bodyMedium = TextStyle(
    fontFamily = GoogleSansFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    color = SweepColors.Ink,
  ),
  bodySmall = TextStyle(
    fontFamily = GoogleSansFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    color = SweepColors.InkMuted,
  ),
  labelLarge = TextStyle(
    fontFamily = GoogleSansFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    color = SweepColors.Ink,
  ),
  labelMedium = TextStyle(
    fontFamily = GoogleSansFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    color = SweepColors.InkMuted,
  ),
  labelSmall = TextStyle(
    fontFamily = GoogleSansFamily,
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
