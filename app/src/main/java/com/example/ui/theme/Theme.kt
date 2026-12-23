package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val UltraChargeDarkScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = AmoledBlack,
    primaryContainer = DeepCobalt,
    onPrimaryContainer = ElectricCyan,
    secondary = ElectricBlue,
    onSecondary = AmoledBlack,
    secondaryContainer = ObsidianCardElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = ChargeEmerald,
    onTertiary = AmoledBlack,
    background = AmoledBlack,
    onBackground = TextPrimary,
    surface = ObsidianBase,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = ObsidianBase,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardElevated,
    surfaceContainerHighest = ColorElevatedHighest,
    outline = CardStroke,
    outlineVariant = DividerSubtle,
    error = AlertCrimson,
    onError = AmoledBlack,
    errorContainer = CrimsonSoft,
    onErrorContainer = AlertCrimson
)

private val ColorElevatedHighest get() = androidx.compose.ui.graphics.Color(0xFF182538)

val UltraChargeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun UltraChargeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = UltraChargeDarkScheme,
        typography = UltraChargeTypography,
        shapes = UltraChargeShapes,
        content = content
    )
}
