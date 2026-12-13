package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeStyle
import com.example.model.UiLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor

val LocalFocusPalette = staticCompositionLocalOf { paletteFor(AppThemeStyle.MIDNIGHT_COMMANDER) }

val FocusCommanderShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun FocusCommanderTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.MIDNIGHT_COMMANDER,
    uiLanguage: UiLanguage = UiLanguage.ENGLISH,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(themeStyle)
    val strings = stringsFor(uiLanguage)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.tealPrimary,
            onPrimary = palette.onPrimaryAccent,
            primaryContainer = palette.tealContainer,
            onPrimaryContainer = palette.tealBright,
            secondary = palette.blueSecondary,
            onSecondary = Color.White,
            secondaryContainer = palette.blueContainer,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.emeraldSuccess,
            onTertiary = palette.onPrimaryAccent,
            tertiaryContainer = palette.emeraldContainer,
            onTertiaryContainer = palette.emeraldSuccess,
            background = palette.canvas,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.card,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerLowest = palette.canvas,
            surfaceContainerLow = palette.surface,
            surfaceContainer = palette.card,
            surfaceContainerHigh = palette.cardElevated,
            outline = palette.outline,
            outlineVariant = palette.outline,
            error = palette.crimsonError,
            onError = Color.White,
            errorContainer = palette.crimsonContainer,
            onErrorContainer = palette.crimsonError
        )
    } else {
        lightColorScheme(
            primary = palette.tealPrimary,
            onPrimary = palette.onPrimaryAccent,
            primaryContainer = palette.tealContainer,
            onPrimaryContainer = palette.tealBright,
            secondary = palette.blueSecondary,
            onSecondary = Color.White,
            secondaryContainer = palette.blueContainer,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.emeraldSuccess,
            onTertiary = Color.White,
            tertiaryContainer = palette.emeraldContainer,
            onTertiaryContainer = palette.emeraldSuccess,
            background = palette.canvas,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardElevated,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerLowest = palette.canvas,
            surfaceContainerLow = palette.surface,
            surfaceContainer = palette.card,
            surfaceContainerHigh = palette.cardElevated,
            outline = palette.outline,
            outlineVariant = palette.outline,
            error = palette.crimsonError,
            onError = Color.White,
            errorContainer = palette.crimsonContainer,
            onErrorContainer = palette.crimsonError
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FocusCommanderTypography,
        shapes = FocusCommanderShapes
    ) {
        CompositionLocalProvider(
            LocalFocusPalette provides palette,
            LocalAppStrings provides strings,
            LocalContentColor provides colorScheme.onBackground
        ) {
            content()
        }
    }
}
