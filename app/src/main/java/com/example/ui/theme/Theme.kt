package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DaylightColorScheme = lightColorScheme(
    primary = BlazeOrange,
    onPrimary = PureWhite,
    primaryContainer = WarmApricotWash,
    onPrimaryContainer = BurntRust,
    secondary = BurntRust,
    onSecondary = PureWhite,
    secondaryContainer = WarmApricotWash,
    onSecondaryContainer = BurntRust,
    tertiary = StatusPendingAmber,
    onTertiary = PureWhite,
    tertiaryContainer = StatusPendingBg,
    onTertiaryContainer = StatusPendingAmber,
    background = WarmAlabaster,
    onBackground = PrimarySlateInk,
    surface = PureWhite,
    onSurface = PrimarySlateInk,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = SecondaryCharcoalInk,
    outline = CardBorder,
    outlineVariant = SoftDivider,
    error = StatusCancelledCrimson,
    onError = PureWhite,
    errorContainer = StatusCancelledBg,
    onErrorContainer = StatusCancelledCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFB923C),
    onPrimary = ObsidianCanvas,
    primaryContainer = BurntRust,
    onPrimaryContainer = WarmApricotWash,
    secondary = AmberGold,
    onSecondary = ObsidianCanvas,
    secondaryContainer = ObsidianCardHigh,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = AmberGold,
    onTertiary = ObsidianCanvas,
    tertiaryContainer = Color(0xFF451A03),
    onTertiaryContainer = StatusPendingBg,
    background = ObsidianCanvas,
    onBackground = DarkTextPrimary,
    surface = ObsidianCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = ObsidianCardHigh,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkHairline,
    outlineVariant = ObsidianCardHigh,
    error = Color(0xFFF87171),
    onError = ObsidianCanvas,
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = StatusCancelledBg
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun OrderPulseTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else DaylightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
