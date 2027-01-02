package com.homegoods.tracker.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.homegoods.tracker.domain.LocationCodes

/**
 * Semantic business tokens (location colors & profit/loss/warning tints)
 * paired with Material 3 Light (default) and Dark color schemes.
 */
@Immutable
data class AppExtendedColors(
    val isDark: Boolean,
    val shop2: Color,
    val shop1: Color,
    val storage: Color,
    val profit: Color,
    val profitContainer: Color,
    val loss: Color,
    val lossContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val border: Color
) {
    fun colorForLocation(locationCode: String): Color = when (locationCode) {
        LocationCodes.SHOP_2 -> shop2
        LocationCodes.SHOP_1 -> shop1
        LocationCodes.STORAGE -> storage
        else -> shop2
    }
}

private val LightExtendedColors = AppExtendedColors(
    isDark = false,
    shop2 = Color(0xFF1F4394),
    shop1 = Color(0xFF0B6E69),
    storage = Color(0xFF52606D),
    profit = Color(0xFF11703F),
    profitContainer = Color(0xFFE3F4EA),
    loss = Color(0xFFB3261E),
    lossContainer = Color(0xFFFDE7E5),
    warning = Color(0xFF855400),
    warningContainer = Color(0xFFFFF1CC),
    border = Color(0xFFD8DEE6)
)

private val DarkExtendedColors = AppExtendedColors(
    isDark = true,
    shop2 = Color(0xFF9DB6FF),
    shop1 = Color(0xFF5FD3CB),
    storage = Color(0xFFA9B4C2),
    profit = Color(0xFF63D69B),
    profitContainer = Color(0xFF122C1F),
    loss = Color(0xFFFF8D84),
    lossContainer = Color(0xFF3A1A18),
    warning = Color(0xFFF2C14E),
    warningContainer = Color(0xFF33280F),
    border = Color(0xFF283140)
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

/** Light theme (default) matching Section 7 spec tokens. */
private val AppLightColorScheme = lightColorScheme(
    primary = Color(0xFF1F4394),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDE5FA),
    onPrimaryContainer = Color(0xFF0E255C),
    secondary = Color(0xFF0B6E69),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD2F0EE),
    onSecondaryContainer = Color(0xFF043835),
    tertiary = Color(0xFF52606D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE4E9EE),
    onTertiaryContainer = Color(0xFF25303A),
    background = Color(0xFFF4F6F8),
    onBackground = Color(0xFF16202E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF16202E),
    surfaceVariant = Color(0xFFEBEEF2),
    onSurfaceVariant = Color(0xFF4F5B6B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFB),
    surfaceContainer = Color(0xFFF4F6F8),
    surfaceContainerHigh = Color(0xFFEBEEF2),
    surfaceContainerHighest = Color(0xFFE1E6EC),
    outline = Color(0xFFBFC8D4),
    outlineVariant = Color(0xFFD8DEE6),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDE7E5),
    onErrorContainer = Color(0xFF6B120D)
)

/** Dark theme (optional) matching Section 7 spec tokens. */
private val AppDarkColorScheme = darkColorScheme(
    primary = Color(0xFF9DB6FF),
    onPrimary = Color(0xFF0A1A45),
    primaryContainer = Color(0xFF1D3268),
    onPrimaryContainer = Color(0xFFDCE5FF),
    secondary = Color(0xFF5FD3CB),
    onSecondary = Color(0xFF042D2B),
    secondaryContainer = Color(0xFF114744),
    onSecondaryContainer = Color(0xFFC5F4F0),
    tertiary = Color(0xFFA9B4C2),
    onTertiary = Color(0xFF1B2430),
    tertiaryContainer = Color(0xFF333F4F),
    onTertiaryContainer = Color(0xFFE0E6EE),
    background = Color(0xFF0F131A),
    onBackground = Color(0xFFEEF1F6),
    surface = Color(0xFF181E28),
    onSurface = Color(0xFFEEF1F6),
    surfaceVariant = Color(0xFF222A37),
    onSurfaceVariant = Color(0xFFAAB4C3),
    surfaceContainerLowest = Color(0xFF0B0E14),
    surfaceContainerLow = Color(0xFF141922),
    surfaceContainer = Color(0xFF181E28),
    surfaceContainerHigh = Color(0xFF202835),
    surfaceContainerHighest = Color(0xFF293242),
    outline = Color(0xFF3D4859),
    outlineVariant = Color(0xFF283140),
    error = Color(0xFFFF8D84),
    onError = Color(0xFF4A0C08),
    errorContainer = Color(0xFF3A1A18),
    onErrorContainer = Color(0xFFFFDAD6)
)

/**
 * Legacy token holder updated to the new indigo/teal/slate palette so existing
 * screens remain legible and compile cleanly before Phase 5 screen redesigns.
 */
object BrandColors {
    val TealPrimary = Color(0xFF1F4394)
    val TealDark = Color(0xFF16202E)
    val TealContainer = Color(0xFFDDE5FA)
    val Terracotta = Color(0xFF0B6E69)
    val TerracottaContainer = Color(0xFFD2F0EE)
    val LinenBg = Color(0xFFF4F6F8)
    val SurfaceCard = Color(0xFFFFFFFF)
    val SurfaceSubtle = Color(0xFFEBEEF2)
    val Hairline = Color(0xFFD8DEE6)
    val Ink = Color(0xFF16202E)
    val InkMuted = Color(0xFF4F5B6B)

    val ProfitGreen = Color(0xFF11703F)
    val ProfitGreenBg = Color(0xFFE3F4EA)
    val WarnAmber = Color(0xFF855400)
    val WarnAmberBg = Color(0xFFFFF1CC)
    val AlertRed = Color(0xFFB3261E)
    val AlertRedBg = Color(0xFFFDE7E5)
}

/**
 * Section 7 Typography: system font, tabular figures for numbers,
 * main figure 34sp bold, screen title 22sp, card title 17sp, body 16sp, smallest 13sp.
 */
private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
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
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 16.sp
    )
)

/** 8dp spacing grid, 16dp card corners. */
private val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(16.dp)
)

object HomeGoodsThemeTokens {
    val colors: AppExtendedColors
        @Composable
        get() = LocalExtendedColors.current
}

@Composable
fun HomeGoodsTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AppDarkColorScheme else AppLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
