package com.stocklens.pro.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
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
import com.stocklens.pro.core.model.ThemeMode

@Immutable
data class StockLensColors(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceMuted: Color,
    val border: Color,
    val primary: Color,
    val primaryMuted: Color,
    val positive: Color,
    val positiveBg: Color,
    val negative: Color,
    val negativeBg: Color,
    val warning: Color,
    val warningBg: Color,
    val info: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val isDark: Boolean
)

val DarkStockLensColors = StockLensColors(
    background = Color(0xFF090E17),
    surface = Color(0xFF111827),
    surfaceElevated = Color(0xFF192233),
    surfaceMuted = Color(0xFF1F2937),
    border = Color(0xFF263244),
    primary = Color(0xFF38D9A9),
    primaryMuted = Color(0x1F38D9A9),
    positive = Color(0xFF22C55E),
    positiveBg = Color(0x1F22C55E),
    negative = Color(0xFFF87171),
    negativeBg = Color(0x1FF87171),
    warning = Color(0xFFFBBF24),
    warningBg = Color(0x1FFBBF24),
    info = Color(0xFF38BDF8),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    textMuted = Color(0xFF64748B),
    isDark = true
)

val AmoledStockLensColors = DarkStockLensColors.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF080C12),
    surfaceElevated = Color(0xFF111722),
    border = Color(0xFF1E293B)
)

val LightStockLensColors = StockLensColors(
    background = Color(0xFFF6F8FB),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF1F5F9),
    surfaceMuted = Color(0xFFE2E8F0),
    border = Color(0xFFD5DEE9),
    primary = Color(0xFF059669),
    primaryMuted = Color(0x1A059669),
    positive = Color(0xFF16A34A),
    positiveBg = Color(0x1A16A34A),
    negative = Color(0xFFDC2626),
    negativeBg = Color(0x1ADC2626),
    warning = Color(0xFFD97706),
    warningBg = Color(0x1AD97706),
    info = Color(0xFF0284C7),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF64748B),
    isDark = false
)

val LocalStockLensColors = staticCompositionLocalOf { DarkStockLensColors }

val StockLensTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp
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
        fontSize = 14.sp,
        lineHeight = 20.sp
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
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.2.sp
    )
)

val StockLensShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp)
)

val TabularNumberStyle = TextStyle(
    fontFeatureSettings = "tnum"
)

object StockLensTokens {
    val SpacingXs = 4.dp
    val SpacingSm = 8.dp
    val SpacingMd = 12.dp
    val SpacingLg = 16.dp
    val SpacingXl = 20.dp
    val CardCorner = 12.dp
}

@Composable
fun StockLensTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val palette = when (themeMode) {
        ThemeMode.SYSTEM -> if (systemDark) DarkStockLensColors else LightStockLensColors
        ThemeMode.DARK -> DarkStockLensColors
        ThemeMode.AMOLED -> AmoledStockLensColors
        ThemeMode.LIGHT -> LightStockLensColors
    }

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = Color(0xFF04261B),
            secondary = palette.info,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.negative
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            secondary = palette.info,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.negative
        )
    }

    CompositionLocalProvider(LocalStockLensColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StockLensTypography,
            shapes = StockLensShapes,
            content = content
        )
    }
}

object StockLensUi {
    val colors: StockLensColors
        @Composable get() = LocalStockLensColors.current
}
