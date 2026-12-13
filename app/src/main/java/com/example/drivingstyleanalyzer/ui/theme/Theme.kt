package com.example.drivingstyleanalyzer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealDeep,
    secondary = Blue,
    secondaryContainer = BlueContainer,
    onSecondaryContainer = Blue,
    tertiary = Orange,
    tertiaryContainer = OrangeContainer,
    onTertiaryContainer = Orange,
    error = Red,
    errorContainer = RedContainer,
    onErrorContainer = Red,
    background = Background,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = MutedContainer,
    onSurfaceVariant = InkSecondary,
    surfaceContainer = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainerHigh = MutedContainer,
    outline = Color(0xFFC5CDD8),
    outlineVariant = CardBorder,
    inverseSurface = Ink,
    inverseOnSurface = Color.White,
    inversePrimary = TealContainer
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

/** The design is light-only (a dashboard that must stay readable in daylight in the car). */
@Composable
fun DrivingStyleAnalyzerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, typography = AppTypography, shapes = AppShapes, content = content)
}
