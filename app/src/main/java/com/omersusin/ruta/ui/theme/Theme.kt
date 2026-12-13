package com.omersusin.ruta.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omersusin.ruta.R

// Design D v3 tokens (see DESIGN.md in repo root — read it before UI work).
// Screens must consume these, never scatter hardcoded colors/sizes.
val InstrumentSans = FontFamily(
    Font(R.font.instrument_sans_regular, FontWeight.Normal),
    Font(R.font.instrument_sans_medium, FontWeight.Medium),
    Font(R.font.instrument_sans_semibold, FontWeight.SemiBold),
    Font(R.font.instrument_sans_bold, FontWeight.Bold),
)

val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
)

val RutaInk = Color(0xFF171D26)
val RutaCoral = Color(0xFFE8502F)
val RutaCoralDeep = Color(0xFFC73E22)
val RutaPaceFast = Color(0xFF2E9E5B)
val RutaPaceSlow = Color(0xFFE9A13B)
val RutaMuted = Color(0xFF6E7680)
val RutaHairline = Color(0xFFE3DDCE)
val RutaPaper = Color(0xFFF4F1EA)
val RutaSheet = Color(0xFFFFFEF9)
val RutaFrost = Color(0xF2FFFEF9) // sheet colour at ~95% for chips on the map

/** Tokens Material 3 roles don't cover (page paper, pace, chart inks). */
@Immutable
data class RutaExtendedColors(
    val paper: Color = RutaPaper,
    val sheet: Color = RutaSheet,
    val coralDeep: Color = RutaCoralDeep,
    val paceFast: Color = RutaPaceFast,
    val paceSlow: Color = RutaPaceSlow,
    val markerAmber: Color = RutaPaceSlow,
    val markerViolet: Color = Color(0xFF7C3AED),
)

val LocalRutaExtended = staticCompositionLocalOf { RutaExtendedColors() }

object RutaThemeTokens {
    val extended: RutaExtendedColors
        @Composable get() = LocalRutaExtended.current
}

// Real hierarchy: display ≫ headline ≫ title ≫ body; numbers tabular.
private val RutaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Bold,
        fontSize = 56.sp,
        lineHeight = 58.sp,
        letterSpacing = (-1).sp,
        fontFeatureSettings = "tnum",
    ),
    displayMedium = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineLarge = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineMedium = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontFeatureSettings = "tnum",
    ),
    bodyMedium = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
    ),
    bodySmall = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 1.4.sp,
    ),
)

private val RutaLightColors = lightColorScheme(
    primary = RutaCoral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFBE0D4),
    onPrimaryContainer = RutaInk,
    secondary = RutaPaceSlow,
    onSecondary = RutaInk,
    secondaryContainer = Color(0xFFFBEBCE),
    tertiary = RutaPaceFast,
    background = RutaPaper,
    onBackground = RutaInk,
    surface = RutaSheet,
    onSurface = RutaInk,
    surfaceVariant = Color(0xFFF1ECE0),
    onSurfaceVariant = RutaMuted,
    surfaceContainerLow = Color(0xFFFBF8F1),
    surfaceContainer = Color(0xFFF1ECE0),
    surfaceContainerHigh = Color(0xFFE7E0CE),
    outline = RutaHairline,
    outlineVariant = Color(0xFFECE6D8),
)

// Shape by role: crisp chips, soft heroes — never one radius everywhere.
private val RutaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun RutaTheme(content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalRutaExtended provides RutaExtendedColors(),
    ) {
        MaterialTheme(
            colorScheme = RutaLightColors,
            shapes = RutaShapes,
            typography = RutaTypography,
            content = content,
        )
    }
}
