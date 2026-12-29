package com.homegoods.tracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object BrandColors {
    val TealPrimary = Color(0xFFE3C27A)
    val TealDark = Color(0xFFF6E3B4)
    val TealContainer = Color(0xFF3A301A)
    val Terracotta = Color(0xFFF0996A)
    val TerracottaContainer = Color(0xFF3D2418)
    val LinenBg = Color(0xFF0B0C10)
    val SurfaceCard = Color(0xFF15171E)
    val SurfaceSubtle = Color(0xFF1F222B)
    val Hairline = Color(0xFF2C303B)
    val Ink = Color(0xFFF3F1EA)
    val InkMuted = Color(0xFFA2A6B3)

    val ProfitGreen = Color(0xFF5FD39A)
    val ProfitGreenBg = Color(0xFF12291F)
    val WarnAmber = Color(0xFFF2B84B)
    val WarnAmberBg = Color(0xFF30250F)
    val AlertRed = Color(0xFFFF7A70)
    val AlertRedBg = Color(0xFF331715)
}

private val PremiumDark = darkColorScheme(
    primary = Color(0xFFE3C27A),
    onPrimary = Color(0xFF1D1605),
    primaryContainer = Color(0xFF3A301A),
    onPrimaryContainer = Color(0xFFF6E3B4),
    secondary = Color(0xFFF0996A),
    onSecondary = Color(0xFF2B1206),
    secondaryContainer = Color(0xFF3A301A),
    onSecondaryContainer = Color(0xFFF6E3B4),
    tertiary = Color(0xFF5FD39A),
    background = Color(0xFF0B0C10),
    onBackground = Color(0xFFF3F1EA),
    surface = Color(0xFF15171E),
    onSurface = Color(0xFFF3F1EA),
    surfaceVariant = Color(0xFF1F222B),
    onSurfaceVariant = Color(0xFFA2A6B3),
    surfaceContainerLowest = Color(0xFF0B0C10),
    surfaceContainerLow = Color(0xFF15171E),
    surfaceContainer = Color(0xFF15171E),
    surfaceContainerHigh = Color(0xFF1C1F28),
    surfaceContainerHighest = Color(0xFF252934),
    outline = Color(0xFF3A3F4C),
    outlineVariant = Color(0xFF2C303B),
    error = Color(0xFFFF7A70),
    onError = Color(0xFF330A07),
    errorContainer = Color(0xFF331715),
    onErrorContainer = Color(0xFFFFC9C4)
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun HomeGoodsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = PremiumDark, typography = AppTypography, content = content)
}
