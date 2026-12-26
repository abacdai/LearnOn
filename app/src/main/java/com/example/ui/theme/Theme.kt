package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

val AppCornerRadius = 24.dp
val AppCornerShape = RoundedCornerShape(AppCornerRadius)

private val OliveGlassColorScheme = darkColorScheme(
    primary = PeachChampagne,
    onPrimary = PureBlack,
    primaryContainer = SurfaceElevatedHigh,
    onPrimaryContainer = PureWhite,
    secondary = PeachChampagne,
    onSecondary = PureBlack,
    secondaryContainer = SurfaceFillMedium,
    onSecondaryContainer = PureWhite,
    tertiary = PeachChampagne,
    onTertiary = PureBlack,
    tertiaryContainer = PeachSoft,
    onTertiaryContainer = PeachChampagne,
    background = OliveUmberDark,
    onBackground = PureWhite,
    surface = SurfaceElevated,
    onSurface = PureWhite,
    surfaceVariant = SurfaceElevatedHigh,
    onSurfaceVariant = TextOnOliveSecondary,
    outline = SurfaceDivider,
    outlineVariant = SurfaceDivider,
    error = BucketRed,
    onError = PureBlack,
    errorContainer = BucketRedSoft,
    onErrorContainer = PureWhite
)

val AppShapes = Shapes(
    small = RoundedCornerShape(AppCornerRadius),
    medium = RoundedCornerShape(AppCornerRadius),
    large = RoundedCornerShape(AppCornerRadius),
    extraLarge = RoundedCornerShape(AppCornerRadius)
)

@Composable
fun AnchorMathTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OliveGlassColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
