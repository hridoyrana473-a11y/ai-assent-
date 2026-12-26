package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HridoyDarkColorScheme = darkColorScheme(
    primary = NeonGreen,
    onPrimary = OnNeonGreen,
    primaryContainer = PanelHighlight,
    onPrimaryContainer = NeonGreenSoft,
    secondary = NeonEmerald,
    onSecondary = OnNeonGreen,
    secondaryContainer = PanelElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = CyberTeal,
    onTertiary = OnNeonGreen,
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = PanelDark,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = PanelDark,
    surfaceContainerHigh = PanelElevated,
    surfaceContainerHighest = PanelHighlight,
    outline = BorderHairline,
    outlineVariant = BorderHairline.copy(alpha = 0.6f),
    error = ErrorNeon,
    onError = VoidBlack,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainer
)

private val HridoyShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HridoyAiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HridoyDarkColorScheme,
        typography = HridoyTypography,
        shapes = HridoyShapes,
        content = content
    )
}
