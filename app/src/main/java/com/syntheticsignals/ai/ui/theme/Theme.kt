package com.syntheticsignals.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object TradingColors {
    val Canvas = Color(0xFF0A0D12)
    val Surface = Color(0xFF11161F)
    val SurfaceElevated = Color(0xFF161D28)
    val BorderHairline = Color(0x14FFFFFF)
    val TextPrimary = Color(0xFFE6ECF5)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
    val BuyGreen = Color(0xFF10B981)
    val SellRed = Color(0xFFEF4444)
    val WaitAmber = Color(0xFFF59E0B)
    val AccentSky = Color(0xFF38BDF8)
    val Ema21Violet = Color(0xFFA78BFA)
}

private val DarkScheme = darkColorScheme(
    primary = TradingColors.AccentSky,
    secondary = TradingColors.BuyGreen,
    tertiary = TradingColors.WaitAmber,
    background = TradingColors.Canvas,
    surface = TradingColors.Surface,
    surfaceVariant = TradingColors.SurfaceElevated,
    onPrimary = TradingColors.Canvas,
    onBackground = TradingColors.TextPrimary,
    onSurface = TradingColors.TextPrimary,
    onSurfaceVariant = TradingColors.TextSecondary,
    error = TradingColors.SellRed
)

private val AppTypography = Typography(
    titleLarge = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        color = TradingColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = TradingColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        color = TradingColors.TextPrimary
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        color = TradingColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.Monospace,
        color = TradingColors.TextSecondary
    )
)

@Composable
fun SyntheticSignalsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        typography = AppTypography,
        content = content
    )
}
