package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.model.AppThemeStyle

data class FocusPalette(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val card: Color,
    val cardElevated: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val tealPrimary: Color,
    val tealContainer: Color,
    val tealBright: Color,
    val blueSecondary: Color,
    val blueContainer: Color,
    val crimsonError: Color,
    val crimsonContainer: Color,
    val emeraldSuccess: Color,
    val emeraldContainer: Color,
    val amberWarning: Color,
    val amberContainer: Color,
    val onPrimaryAccent: Color
)

fun paletteFor(style: AppThemeStyle): FocusPalette = when (style) {
    AppThemeStyle.MIDNIGHT_COMMANDER -> FocusPalette(
        isDark = true,
        canvas = Color(0xFF0D1B2A),
        surface = Color(0xFF112240),
        card = Color(0xFF1B2E4B),
        cardElevated = Color(0xFF22385A),
        outline = Color(0xFF2E476E),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFB6C6DB),
        textMuted = Color(0xFF7D93B0),
        tealPrimary = Color(0xFF14B8A6),
        tealContainer = Color(0xFF103E47),
        tealBright = Color(0xFF5EEAD4),
        blueSecondary = Color(0xFF3B82F6),
        blueContainer = Color(0xFF173561),
        crimsonError = Color(0xFFEF4444),
        crimsonContainer = Color(0xFF471822),
        emeraldSuccess = Color(0xFF10B981),
        emeraldContainer = Color(0xFF0D3D30),
        amberWarning = Color(0xFFF59E0B),
        amberContainer = Color(0xFF422C0A),
        onPrimaryAccent = Color.White
    )
    AppThemeStyle.OCEAN_SLATE -> FocusPalette(
        isDark = true,
        canvas = Color(0xFF0F172A),
        surface = Color(0xFF1E293B),
        card = Color(0xFF253349),
        cardElevated = Color(0xFF2D3E59),
        outline = Color(0xFF3B4E6E),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFCBD5E1),
        textMuted = Color(0xFF94A3B8),
        tealPrimary = Color(0xFF0EA5E9),
        tealContainer = Color(0xFF0C3654),
        tealBright = Color(0xFF7DD3FC),
        blueSecondary = Color(0xFF6366F1),
        blueContainer = Color(0xFF232559),
        crimsonError = Color(0xFFF87171),
        crimsonContainer = Color(0xFF451A1A),
        emeraldSuccess = Color(0xFF34D399),
        emeraldContainer = Color(0xFF0E3B2B),
        amberWarning = Color(0xFFFBBF24),
        amberContainer = Color(0xFF422E09),
        onPrimaryAccent = Color.White
    )
    AppThemeStyle.FOREST_NIGHT -> FocusPalette(
        isDark = true,
        canvas = Color(0xFF0B1914),
        surface = Color(0xFF11241D),
        card = Color(0xFF173026),
        cardElevated = Color(0xFF1E3C30),
        outline = Color(0xFF2A5242),
        textPrimary = Color(0xFFF3FAF6),
        textSecondary = Color(0xFFB7D1C4),
        textMuted = Color(0xFF7D9E8E),
        tealPrimary = Color(0xFF22C55E),
        tealContainer = Color(0xFF113F26),
        tealBright = Color(0xFF86EFAC),
        blueSecondary = Color(0xFF14B8A6),
        blueContainer = Color(0xFF0F3B3A),
        crimsonError = Color(0xFFF87171),
        crimsonContainer = Color(0xFF45191C),
        emeraldSuccess = Color(0xFF4ADE80),
        emeraldContainer = Color(0xFF134227),
        amberWarning = Color(0xFFFBBF24),
        amberContainer = Color(0xFF422F08),
        onPrimaryAccent = Color(0xFF062013)
    )
    AppThemeStyle.NATURAL_DAYLIGHT -> FocusPalette(
        isDark = false,
        canvas = Color(0xFFF3F6F4),
        surface = Color(0xFFFFFFFF),
        card = Color(0xFFFFFFFF),
        cardElevated = Color(0xFFF8FAF9),
        outline = Color(0xFFD5E0DA),
        textPrimary = Color(0xFF14241E),
        textSecondary = Color(0xFF475C54),
        textMuted = Color(0xFF6B7F77),
        tealPrimary = Color(0xFF0C7A61),
        tealContainer = Color(0xFFDDF3EC),
        tealBright = Color(0xFF064E3D),
        blueSecondary = Color(0xFF1D63D8),
        blueContainer = Color(0xFFDBEAFE),
        crimsonError = Color(0xFFDC2626),
        crimsonContainer = Color(0xFFFEE2E2),
        emeraldSuccess = Color(0xFF15803D),
        emeraldContainer = Color(0xFFDCFCE7),
        amberWarning = Color(0xFFD97706),
        amberContainer = Color(0xFFFEF3C7),
        onPrimaryAccent = Color.White
    )
    AppThemeStyle.WARM_SUNRISE -> FocusPalette(
        isDark = false,
        canvas = Color(0xFFFFFBF5),
        surface = Color(0xFFFFFFFF),
        card = Color(0xFFFFFFFF),
        cardElevated = Color(0xFFFEF6EA),
        outline = Color(0xFFE8DCCB),
        textPrimary = Color(0xFF291F14),
        textSecondary = Color(0xFF5C4B3B),
        textMuted = Color(0xFF85725F),
        tealPrimary = Color(0xFFD97706),
        tealContainer = Color(0xFFFEF3C7),
        tealBright = Color(0xFF92400E),
        blueSecondary = Color(0xFF0F766E),
        blueContainer = Color(0xFFCCFBF1),
        crimsonError = Color(0xFFDC2626),
        crimsonContainer = Color(0xFFFEE2E2),
        emeraldSuccess = Color(0xFF15803D),
        emeraldContainer = Color(0xFFDCFCE7),
        amberWarning = Color(0xFFB45309),
        amberContainer = Color(0xFFFEF3C7),
        onPrimaryAccent = Color.White
    )
}

// Default reference-palette aliases preserved for convenience
val NavyCanvas = Color(0xFF0D1B2A)
val NavySurface = Color(0xFF112240)
val NavyCard = Color(0xFF1B2E4B)
val NavyCardElevated = Color(0xFF22385A)
val NavyOutline = Color(0xFF2E476E)

val TextWhite = Color(0xFFF8FAFC)
val TextSlate = Color(0xFFB6C6DB)
val TextMuted = Color(0xFF7D93B0)

val TealPrimary = Color(0xFF14B8A6)
val TealContainer = Color(0xFF103E47)
val TealBright = Color(0xFF5EEAD4)

val BlueSecondary = Color(0xFF3B82F6)
val BlueContainer = Color(0xFF173561)

val CrimsonError = Color(0xFFEF4444)
val CrimsonContainer = Color(0xFF471822)

val EmeraldSuccess = Color(0xFF10B981)
val EmeraldContainer = Color(0xFF0D3D30)

val AmberWarning = Color(0xFFF59E0B)
val AmberContainer = Color(0xFF422C0A)
