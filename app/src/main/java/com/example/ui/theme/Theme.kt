package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FocusCommanderDarkColorScheme = darkColorScheme(
    primary = TealPrimary,
    onPrimary = NavyCanvas,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealBright,
    secondary = BlueSecondary,
    onSecondary = NavyCanvas,
    secondaryContainer = BlueContainer,
    onSecondaryContainer = TextWhite,
    tertiary = EmeraldSuccess,
    onTertiary = NavyCanvas,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldSuccess,
    background = NavyCanvas,
    onBackground = TextWhite,
    surface = NavySurface,
    onSurface = TextWhite,
    surfaceVariant = NavyCard,
    onSurfaceVariant = TextSlate,
    surfaceContainerLowest = NavyCanvas,
    surfaceContainerLow = NavySurface,
    surfaceContainer = NavyCard,
    surfaceContainerHigh = NavyCardElevated,
    outline = NavyOutline,
    outlineVariant = NavyOutline,
    error = CrimsonError,
    onError = TextWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonError
)

val FocusCommanderShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun FocusCommanderTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FocusCommanderDarkColorScheme,
        typography = FocusCommanderTypography,
        shapes = FocusCommanderShapes,
        content = content
    )
}
