package com.homegoods.tracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object BrandColors {
    val TealPrimary = Color(0xFF165B5B)
    val TealDark = Color(0xFF0E3E3E)
    val TealContainer = Color(0xFFD5E9E8)
    val Terracotta = Color(0xFFC6703B)
    val TerracottaContainer = Color(0xFFF6E0D2)
    val LinenBg = Color(0xFFF8F6F2)
    val SurfaceCard = Color(0xFFFFFFFF)
    val SurfaceSubtle = Color(0xFFF2EFE9)
    val Hairline = Color(0xFFE5DFD5)
    val Ink = Color(0xFF1D2424)
    val InkMuted = Color(0xFF5E6A6A)

    val ProfitGreen = Color(0xFF1B7A4A)
    val ProfitGreenBg = Color(0xFFE6F4EC)
    val WarnAmber = Color(0xFFB46900)
    val WarnAmberBg = Color(0xFFFFF4DC)
    val AlertRed = Color(0xFFB42318)
    val AlertRedBg = Color(0xFFFDECEC)
}

private val LightColorScheme = lightColorScheme(
    primary = BrandColors.TealPrimary,
    onPrimary = Color.White,
    primaryContainer = BrandColors.TealContainer,
    onPrimaryContainer = BrandColors.TealDark,
    secondary = BrandColors.Terracotta,
    onSecondary = Color.White,
    secondaryContainer = BrandColors.TerracottaContainer,
    onSecondaryContainer = Color(0xFF5A2A0E),
    background = BrandColors.LinenBg,
    onBackground = BrandColors.Ink,
    surface = BrandColors.SurfaceCard,
    onSurface = BrandColors.Ink,
    surfaceVariant = BrandColors.SurfaceSubtle,
    onSurfaceVariant = BrandColors.InkMuted,
    outline = BrandColors.Hairline,
    error = BrandColors.AlertRed,
    onError = Color.White,
    errorContainer = BrandColors.AlertRedBg,
    onErrorContainer = BrandColors.AlertRed
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF69B5B4),
    onPrimary = Color(0xFF003737),
    primaryContainer = Color(0xFF0E4444),
    onPrimaryContainer = Color(0xFFC5ECEB),
    secondary = Color(0xFFE59D6D),
    onSecondary = Color(0xFF472108),
    secondaryContainer = Color(0xFF633213),
    onSecondaryContainer = Color(0xFFFFDCC7),
    background = Color(0xFF111616),
    onBackground = Color(0xFFE8ECEB),
    surface = Color(0xFF1A2121),
    onSurface = Color(0xFFE8ECEB),
    surfaceVariant = Color(0xFF232B2B),
    onSurfaceVariant = Color(0xFFAAB4B4),
    outline = Color(0xFF333D3D),
    error = Color(0xFFF97066),
    onError = Color(0xFF55110C),
    errorContainer = Color(0xFF5C1E1A),
    onErrorContainer = Color(0xFFFECACA)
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
fun HomeGoodsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
