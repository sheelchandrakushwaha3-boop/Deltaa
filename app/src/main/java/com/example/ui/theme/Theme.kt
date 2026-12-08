package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DeltaaDarkColorScheme = darkColorScheme(
    primary = DeltaMint,
    onPrimary = OnDeltaMint,
    primaryContainer = DeltaMintContainer,
    onPrimaryContainer = DeltaMint,
    secondary = DeltaCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = DeltaCyanContainer,
    onSecondaryContainer = DeltaCyan,
    tertiary = DeltaAmber,
    onTertiary = ObsidianBg,
    tertiaryContainer = DeltaAmberContainer,
    onTertiaryContainer = DeltaAmber,
    error = DeltaCrimson,
    onError = OnDeltaCrimson,
    errorContainer = DeltaCrimsonContainer,
    onErrorContainer = DeltaCrimson,
    background = ObsidianBg,
    onBackground = InkPrimary,
    surface = TerminalSurface,
    onSurface = InkPrimary,
    surfaceVariant = TerminalCard,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = TerminalSurface,
    surfaceContainer = TerminalCard,
    surfaceContainerHigh = TerminalElevated,
    surfaceContainerHighest = ColorTokens.HighestSurface,
    outline = TerminalBorder,
    outlineVariant = ColorTokens.SubtleBorder
)

private object ColorTokens {
    val HighestSurface = androidx.compose.ui.graphics.Color(0xFF223049)
    val SubtleBorder = androidx.compose.ui.graphics.Color(0xFF1A2538)
}

val DeltaaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun DeltaaExchangeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DeltaaDarkColorScheme,
        typography = DeltaaTypography,
        shapes = DeltaaShapes,
        content = content
    )
}
