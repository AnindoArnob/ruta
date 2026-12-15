package com.omersusin.ruta.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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

// Design v4 tokens. Source of truth: DESIGN.md in the repo root.
// Screens consume these or MaterialTheme roles, never raw values.
//
// Seven color roles, light and dark:
// ink, paper, surface, line, muted, coral, data.
// Bright coral is for fills and graphics. Text coral is coralText.

val RutaInk = Color(0xFF151A21)
val RutaPaper = Color(0xFFF1EEE4)
val RutaSurface = Color(0xFFFAF8F0)
val RutaLine = Color(0xFFD9D2C0)
val RutaMuted = Color(0xFF5E645D)
val RutaCoral = Color(0xFFD9482A)
val RutaCoralText = Color(0xFFB33518)
val RutaDataFast = Color(0xFF2C7A4B)
val RutaDataSlow = Color(0xFF9A6516)

// Legacy names kept so the current screens compile while they migrate.
// New code should read MaterialTheme.colorScheme or RutaThemeTokens.
val RutaCoralDeep = RutaCoralText
val RutaPaceFast = RutaDataFast
val RutaPaceSlow = RutaDataSlow
val RutaHairline = RutaLine
val RutaSheet = RutaSurface

/**
 * Translucent sheet fill for labels floating on the map. v4 keeps the
 * map label opaque paper; this token remains for the old map chrome
 * until its pass replaces it.
 */
val RutaFrost = Color(0xF2FAF8F0)

// Dark counterparts, used by RutaTheme(darkTheme = true).
val RutaInkDark = Color(0xFFEDEAE0)
val RutaPaperDark = Color(0xFF12161C)
val RutaSurfaceDark = Color(0xFF1A2028)
val RutaLineDark = Color(0xFF2D353F)
val RutaMutedDark = Color(0xFF99A093)
val RutaCoralDark = Color(0xFFE8603F)
val RutaCoralTextDark = Color(0xFFF07B5D)
val RutaDataFastDark = Color(0xFF6FC08A)
val RutaDataSlowDark = Color(0xFFE0B05A)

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

/** The eight type steps. Every text call names one of these. */
object RutaType {
    val hero = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Bold,
        fontSize = 56.sp,
        lineHeight = 52.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum",
    )
    val title = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
    )
    val heading = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 24.sp,
    )
    val body = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum",
    )
    val small = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    )
    val dataLg = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Medium,
        fontSize = 40.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1).sp,
        fontFeatureSettings = "tnum",
    )
    val data = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 21.sp,
        fontFeatureSettings = "tnum",
    )
    val label = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.9.sp,
        fontFeatureSettings = "tnum",
    )
}

/** Tokens Material 3 roles do not cover (paper, coral text, pace inks). */
@Immutable
data class RutaExtendedColors(
    val ink: Color = RutaInk,
    val paper: Color = RutaPaper,
    val surface: Color = RutaSurface,
    val line: Color = RutaLine,
    val muted: Color = RutaMuted,
    val coral: Color = RutaCoral,
    val coralText: Color = RutaCoralText,
    val paceFast: Color = RutaDataFast,
    val paceSlow: Color = RutaDataSlow,
    val markerAmber: Color = RutaDataSlow,
    val markerViolet: Color = Color(0xFF7C3AED),
) {
    val sheet: Color get() = surface
    val coralDeep: Color get() = coralText
}

val RutaLightExtended = RutaExtendedColors()

val RutaDarkExtended = RutaExtendedColors(
    ink = RutaInkDark,
    paper = RutaPaperDark,
    surface = RutaSurfaceDark,
    line = RutaLineDark,
    muted = RutaMutedDark,
    coral = RutaCoralDark,
    coralText = RutaCoralTextDark,
    paceFast = RutaDataFastDark,
    paceSlow = RutaDataSlowDark,
    markerAmber = RutaDataSlowDark,
    markerViolet = Color(0xFFB9A0FA),
)

val LocalRutaExtended = staticCompositionLocalOf { RutaLightExtended }

/** Five shape roles. Panels are square and draw their own corners. */
object RutaRadii {
    val none = 0.dp
    val xs = 3.dp
    val sm = 6.dp
    val md = 8.dp
    val dialog = 16.dp
}

/**
 * Elevation levels: flat, chip (1dp) and overlay (8dp). Resting UI is
 * flat. Shadows are the exception, lines do the separating.
 */
object RutaElevations {
    val Flat = 0.dp
    val Chip = 1.dp
    val Overlay = 8.dp
}

object RutaThemeTokens {
    val extended: RutaExtendedColors
        @Composable get() = LocalRutaExtended.current
}

private val RutaTypography = Typography(
    displayLarge = RutaType.hero,
    displayMedium = RutaType.dataLg,
    displaySmall = RutaType.title,
    headlineLarge = RutaType.title,
    headlineMedium = RutaType.heading,
    headlineSmall = RutaType.heading,
    titleLarge = RutaType.heading,
    titleMedium = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    bodyLarge = RutaType.body,
    bodyMedium = RutaType.small,
    bodySmall = RutaType.small,
    labelLarge = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = RutaType.label,
    labelSmall = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 1.4.sp,
    ),
)

private val RutaShapes = Shapes(
    extraSmall = RoundedCornerShape(RutaRadii.xs),
    small = RoundedCornerShape(RutaRadii.sm),
    medium = RoundedCornerShape(RutaRadii.md),
    large = RoundedCornerShape(RutaRadii.dialog),
    extraLarge = RoundedCornerShape(RutaRadii.dialog),
)

private val RutaLightColors = lightColorScheme(
    primary = RutaCoral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF7D9CF),
    onPrimaryContainer = RutaInk,
    secondary = RutaDataSlow,
    onSecondary = RutaInk,
    secondaryContainer = Color(0xFFF3E4C8),
    onSecondaryContainer = RutaInk,
    tertiary = RutaDataFast,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD7EBDD),
    onTertiaryContainer = RutaInk,
    background = RutaPaper,
    onBackground = RutaInk,
    surface = RutaSurface,
    onSurface = RutaInk,
    surfaceVariant = Color(0xFFEDE7D9),
    onSurfaceVariant = RutaMuted,
    surfaceContainerLowest = Color(0xFFF7F4EB),
    surfaceContainerLow = Color(0xFFF7F4EB),
    surfaceContainer = Color(0xFFEDE8DC),
    surfaceContainerHigh = Color(0xFFE5DFD0),
    surfaceContainerHighest = Color(0xFFDDD6C5),
    outline = RutaLine,
    outlineVariant = Color(0xFFE6E0D2),
    error = RutaCoralText,
    onError = Color.White,
    errorContainer = Color(0xFFF7D9CF),
    onErrorContainer = RutaCoralText,
    inverseSurface = RutaInk,
    inverseOnSurface = RutaPaper,
    inversePrimary = RutaCoralTextDark,
    scrim = Color.Black,
)

private val RutaDarkColors = darkColorScheme(
    primary = RutaCoralDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A2118),
    onPrimaryContainer = Color(0xFFF7B7A5),
    secondary = RutaDataSlowDark,
    onSecondary = Color(0xFF1A100C),
    secondaryContainer = Color(0xFF3A2E18),
    onSecondaryContainer = Color(0xFFF0D9AE),
    tertiary = RutaDataFastDark,
    onTertiary = Color(0xFF08130C),
    tertiaryContainer = Color(0xFF163323),
    onTertiaryContainer = Color(0xFFBFE6CD),
    background = RutaPaperDark,
    onBackground = RutaInkDark,
    surface = RutaSurfaceDark,
    onSurface = RutaInkDark,
    surfaceVariant = RutaLineDark,
    onSurfaceVariant = RutaMutedDark,
    surfaceContainerLowest = Color(0xFF0E1116),
    surfaceContainerLow = Color(0xFF161B22),
    surfaceContainer = Color(0xFF1E242C),
    surfaceContainerHigh = Color(0xFF262E37),
    surfaceContainerHighest = Color(0xFF303945),
    outline = RutaLineDark,
    outlineVariant = Color(0xFF232C35),
    error = RutaCoralTextDark,
    onError = Color(0xFF1A100C),
    errorContainer = Color(0xFF4A2118),
    onErrorContainer = Color(0xFFF7B7A5),
    inverseSurface = RutaInkDark,
    inverseOnSurface = RutaSurfaceDark,
    inversePrimary = RutaCoralText,
    scrim = Color.Black,
)

/**
 * v4 light and dark schemes. The app stays on the approved light page
 * until the six surfaces are migrated to theme reads; previews and the
 * screenshot harness pass darkTheme = true. Flip the default when the
 * shell migration lands.
 */
@Composable
fun RutaTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalRutaExtended provides if (darkTheme) RutaDarkExtended else RutaLightExtended,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) RutaDarkColors else RutaLightColors,
            shapes = RutaShapes,
            typography = RutaTypography,
            content = content,
        )
    }
}
