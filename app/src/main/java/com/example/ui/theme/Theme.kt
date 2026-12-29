package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SonicDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = VoidBlack,
    primaryContainer = NeonCyanDim,
    onPrimaryContainer = NeonCyan,
    secondary = ElectricViolet,
    onSecondary = TextPrimary,
    secondaryContainer = ElectricVioletDim,
    onSecondaryContainer = TextPrimary,
    tertiary = SignalMint,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ElevatedSlate,
    surfaceContainerHigh = CardSlate,
    surfaceContainerHighest = BorderSubtle,
    outline = BorderGlass,
    outlineVariant = BorderSubtle,
    error = ClipRed,
    onError = TextPrimary
)

val SonicShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun Sonic31Theme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SonicDarkColorScheme,
        typography = SonicTypography,
        shapes = SonicShapes,
        content = content
    )
}
