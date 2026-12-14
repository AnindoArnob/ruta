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

// Design D v3 tokens (see DESIGN.md in repo root: read it before UI work).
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

/**
 * Translucent sheet fill for chips floating on the map: RutaSheet at
 * about 95 percent alpha, paired with a hairline border by call sites.
 * This token is a plain translucent fill only. No backdrop blur is
 * applied and nothing behind the chip is frosted. Modifier.blur blurs
 * the composable itself (surface blur), not the content behind it, so
 * it must not be used to promise a frosted glass backdrop for this fill.
 */
val RutaFrost = Color(0xF2FFFEF9)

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

/**
 * Material 3 elevation levels 0 to 5: 0, 1, 3, 6, 8, 12 dp.
 * Resting UI uses Levels 0 to 3 only. Separation at rest comes from
 * the tonal surfaceContainer colour roles, shadows are the exception.
 * Surface tonalElevation and shadowElevation are separate parameters:
 * tonal elevation tints the surface colour, shadow elevation draws
 * the shadow. Never substitute one for the other.
 */
object RutaElevations {
    val Level0 = 0.dp
    val Level1 = 1.dp
    val Level2 = 3.dp
    val Level3 = 6.dp
    val Level4 = 8.dp
    val Level5 = 12.dp
}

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

// Shape by role (DESIGN.md): small is chips at 12dp, medium is cards
// at 20dp, large is panels at 28dp, extraLarge matches the 32dp sheet
// token for stock Material 3 sheets and dialogs. Never one radius
// everywhere. Screens still draw the floating sheet and live panel
// with explicit shapes, these tokens serve stock components and any
// surface that asks MaterialTheme.shapes for its role.
private val RutaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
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
