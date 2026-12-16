package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TurboDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = MidnightBgTop,
    primaryContainer = GlassCardElevated,
    onPrimaryContainer = TextPrimary,
    secondary = GlowCyan,
    onSecondary = MidnightBgTop,
    secondaryContainer = GlassCardBg,
    onSecondaryContainer = TextPrimary,
    tertiary = UploadPurple,
    onTertiary = TextPrimary,
    background = MidnightBgTop,
    onBackground = TextPrimary,
    surface = GlassCardBg,
    onSurface = TextPrimary,
    surfaceVariant = GlassCardElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassCardBorder,
    outlineVariant = DividerNavy,
    error = ErrorCoral,
    onError = MidnightBgTop
)

val TurboShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TurboShieldTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TurboDarkColorScheme,
        typography = AppTypography,
        shapes = TurboShapes,
        content = content
    )
}
