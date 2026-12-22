package com.omersusin.ruta.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omersusin.ruta.R

// Design v5 tokens. Source of truth: DESIGN.md and design/tokens.json in the repo root.
// Screens consume these or MaterialTheme roles, never raw values.
//
// Roles: paper, surface, surface-2, line, line-strong, ink, muted, coral,
// coral-text, coral-soft, green, green-text, green-soft, amber, map-bg, heat1,
// heat2, glass. Coral is ONLY for the route, today marker and the primary
// start/finish action. Text on coral is onCoral; text coral is coralText.

val RutaInk = Color(0xFF151A21)
val RutaPaper = Color(0xFFF1EEE4)
val RutaSurface = Color(0xFFFAF8F1)
val RutaSurface2 = Color(0xFFE9E5D8)
val RutaLine = Color(0xFFDDD6C4)
val RutaLineStrong = Color(0xFFC6BEA9)
val RutaMuted = Color(0xFF5E645D)
val RutaCoral = Color(0xFFFF6E00)
val RutaCoralText = Color(0xFFB33518)
val RutaCoralSoft = Color(0x1AFF6E00)
val RutaOnCoral = Color(0xFF151A21)
val RutaDataFast = Color(0xFF2C7A4B)
val RutaGreen = RutaDataFast
val RutaGreenText = Color(0xFF1E6B3F)
val RutaGreenSoft = Color(0x1F2C7A4B)
val RutaDataSlow = Color(0xFF915D12)
val RutaAmber = RutaDataSlow
val RutaMapBg = Color(0xFFE7E2D5)
val RutaHeat1 = Color(0xFFDCD5C2)
val RutaHeat2 = Color(0xFFC4BBA4)
val RutaGlass = Color(0x85F1EEE4)

// Legacy names kept so unmigrated call sites compile.
val RutaCoralDeep = RutaCoralText
val RutaPaceFast = RutaDataFast
val RutaPaceSlow = RutaDataSlow
val RutaHairline = RutaLine
val RutaSheet = RutaSurface
val RutaFrost = RutaGlass

// Dark counterparts, used by RutaTheme(darkTheme = true).
val RutaInkDark = Color(0xFFEDEAE0)
val RutaPaperDark = Color(0xFF12161C)
val RutaSurfaceDark = Color(0xFF1A2028)
val RutaSurface2Dark = Color(0xFF232B34)
val RutaLineDark = Color(0xFF2B333D)
val RutaLineStrongDark = Color(0xFF3C4753)
val RutaMutedDark = Color(0xFF99A093)
val RutaCoralDark = Color(0xFFFF6E00)
val RutaCoralTextDark = Color(0xFFF07B5D)
val RutaCoralSoftDark = Color(0x24FF6E00)
val RutaDataFastDark = Color(0xFF6FC08A)
val RutaGreenDark = RutaDataFastDark
val RutaGreenTextDark = Color(0xFF6FC08A)
val RutaGreenSoftDark = Color(0x296FC08A)
val RutaDataSlowDark = Color(0xFFE0B05A)
val RutaAmberDark = RutaDataSlowDark
val RutaMapBgDark = Color(0xFF1A2027)
val RutaHeat1Dark = Color(0xFF232C35)
val RutaHeat2Dark = Color(0xFF36414D)
val RutaGlassDark = Color(0x8C12161C)

// AMOLED mode: same accents as dark, backgrounds at true black.
val RutaPaperAmoled = Color(0xFF000000)
val RutaSurfaceAmoled = Color(0xFF000000)
val RutaSurface2Amoled = Color(0xFF0E0E0E)
val RutaLineAmoled = Color(0xFF1C1C1C)
val RutaLineStrongAmoled = Color(0xFF303030)
val RutaMapBgAmoled = Color(0xFF000000)
val RutaHeat1Amoled = Color(0xFF0D0D0D)
val RutaHeat2Amoled = Color(0xFF1A1A1A)
val RutaGlassAmoled = Color(0xCC000000)

val InstrumentSans = FontFamily(
    Font(R.font.instrument_sans_regular, FontWeight.Normal),
    Font(R.font.instrument_sans_medium, FontWeight.Medium),
    Font(R.font.instrument_sans_semibold, FontWeight.SemiBold),
    Font(R.font.instrument_sans_bold, FontWeight.Bold),
)

val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_semibold, FontWeight.SemiBold),
)

/** The v5 type steps. Every text call names one of these. */
object RutaType {
    val hero = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Bold,
        fontSize = 64.sp,
        lineHeight = 58.sp,
        letterSpacing = (-2.6).sp,
        fontFeatureSettings = "tnum",
    )
    val heroSm = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1.6).sp,
        fontFeatureSettings = "tnum",
    )
    val title = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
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
        fontFeatureSettings = "tnum",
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
    val button = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.2).sp,
    )
    val suffix = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
    )
    val unit = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        fontFeatureSettings = "tnum",
    )
}

/** Tokens Material 3 roles do not cover. */
@Immutable
data class RutaExtendedColors(
    val ink: Color = RutaInk,
    val paper: Color = RutaPaper,
    val surface: Color = RutaSurface,
    val surface2: Color = RutaSurface2,
    val line: Color = RutaLine,
    val lineStrong: Color = RutaLineStrong,
    val muted: Color = RutaMuted,
    val coral: Color = RutaCoral,
    val coralText: Color = RutaCoralText,
    val coralSoft: Color = RutaCoralSoft,
    val onCoral: Color = RutaOnCoral,
    val green: Color = RutaGreen,
    val greenText: Color = RutaGreenText,
    val greenSoft: Color = RutaGreenSoft,
    val paceFast: Color = RutaDataFast,
    val paceSlow: Color = RutaDataSlow,
    val amber: Color = RutaAmber,
    val mapBg: Color = RutaMapBg,
    val heat1: Color = RutaHeat1,
    val heat2: Color = RutaHeat2,
    val glass: Color = RutaGlass,
    val markerAmber: Color = RutaDataSlow,
    val markerViolet: Color = Color(0xFF7C3AED),
    val mapRouteUnder: Color = RutaPaper,
    val isDark: Boolean = false,
    val isAmoled: Boolean = false,
) {
    val sheet: Color get() = surface
    val coralDeep: Color get() = coralText
}

val RutaLightExtended = RutaExtendedColors()

val RutaDarkExtended = RutaExtendedColors(
    ink = RutaInkDark,
    paper = RutaPaperDark,
    surface = RutaSurfaceDark,
    surface2 = RutaSurface2Dark,
    line = RutaLineDark,
    lineStrong = RutaLineStrongDark,
    muted = RutaMutedDark,
    coral = RutaCoralDark,
    coralText = RutaCoralTextDark,
    coralSoft = RutaCoralSoftDark,
    green = RutaGreenDark,
    greenText = RutaGreenTextDark,
    greenSoft = RutaGreenSoftDark,
    paceFast = RutaDataFastDark,
    paceSlow = RutaDataSlowDark,
    amber = RutaAmberDark,
    mapBg = RutaMapBgDark,
    heat1 = RutaHeat1Dark,
    heat2 = RutaHeat2Dark,
    glass = RutaGlassDark,
    markerAmber = RutaDataSlowDark,
    markerViolet = Color(0xFFB9A0FA),
    mapRouteUnder = Color(0xFF1A2027),
    isDark = true,
)

val RutaAmoledExtended = RutaDarkExtended.copy(
    paper = RutaPaperAmoled,
    surface = RutaSurfaceAmoled,
    surface2 = RutaSurface2Amoled,
    line = RutaLineAmoled,
    lineStrong = RutaLineStrongAmoled,
    mapBg = RutaMapBgAmoled,
    heat1 = RutaHeat1Amoled,
    heat2 = RutaHeat2Amoled,
    glass = RutaGlassAmoled,
    mapRouteUnder = RutaMapBgAmoled,
    isAmoled = true,
)

val LocalRutaExtended = staticCompositionLocalOf { RutaLightExtended }

/** v5 shape scale: 4 / 10 / 14 / 18 / 22 / 28. */
object RutaRadii {
    val none = 0.dp
    val xs = 4.dp
    val sm = 10.dp
    val calendar = 11.dp
    val md = 14.dp
    val lg = 18.dp
    val xl = 22.dp
    val sheet = 28.dp
    val dialog = 22.dp
}

/** Gallery shadows are drawn by RutaCard and RutaButton; keep the elevation tokens. */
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
    titleMedium = RutaType.body.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = RutaType.small.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = RutaType.body,
    bodyMedium = RutaType.small,
    bodySmall = RutaType.small,
    labelLarge = RutaType.body.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = RutaType.label,
    labelSmall = RutaType.label,
)

private val RutaShapes = Shapes(
    extraSmall = RoundedCornerShape(RutaRadii.xs),
    small = RoundedCornerShape(RutaRadii.sm),
    medium = RoundedCornerShape(RutaRadii.md),
    large = RoundedCornerShape(RutaRadii.lg),
    extraLarge = RoundedCornerShape(RutaRadii.xl),
)

private val RutaLightColors = lightColorScheme(
    primary = RutaCoral,
    onPrimary = RutaOnCoral,
    primaryContainer = RutaCoralSoft,
    onPrimaryContainer = RutaCoralText,
    secondary = RutaGreen,
    onSecondary = Color.White,
    secondaryContainer = RutaGreenSoft,
    onSecondaryContainer = RutaGreenText,
    tertiary = RutaAmber,
    onTertiary = Color.White,
    tertiaryContainer = RutaSurface2,
    onTertiaryContainer = RutaInk,
    background = RutaPaper,
    onBackground = RutaInk,
    surface = RutaSurface,
    onSurface = RutaInk,
    surfaceVariant = RutaSurface2,
    onSurfaceVariant = RutaMuted,
    surfaceContainerLowest = RutaSurface,
    surfaceContainerLow = RutaSurface,
    surfaceContainer = RutaSurface,
    surfaceContainerHigh = RutaSurface2,
    surfaceContainerHighest = RutaSurface2,
    outline = RutaLineStrong,
    outlineVariant = RutaLine,
    error = RutaCoralText,
    onError = Color.White,
    errorContainer = RutaCoralSoft,
    onErrorContainer = RutaCoralText,
    inverseSurface = RutaInk,
    inverseOnSurface = RutaPaper,
    inversePrimary = RutaCoralTextDark,
    scrim = Color.Black,
)

private val RutaDarkColors = darkColorScheme(
    primary = RutaCoralDark,
    onPrimary = RutaOnCoral,
    primaryContainer = RutaCoralSoftDark,
    onPrimaryContainer = RutaCoralTextDark,
    secondary = RutaGreenDark,
    onSecondary = RutaPaperDark,
    secondaryContainer = RutaGreenSoftDark,
    onSecondaryContainer = RutaGreenTextDark,
    tertiary = RutaAmberDark,
    onTertiary = RutaPaperDark,
    tertiaryContainer = RutaSurface2Dark,
    onTertiaryContainer = RutaInkDark,
    background = RutaPaperDark,
    onBackground = RutaInkDark,
    surface = RutaSurfaceDark,
    onSurface = RutaInkDark,
    surfaceVariant = RutaSurface2Dark,
    onSurfaceVariant = RutaMutedDark,
    surfaceContainerLowest = RutaSurfaceDark,
    surfaceContainerLow = RutaSurfaceDark,
    surfaceContainer = RutaSurfaceDark,
    surfaceContainerHigh = RutaSurface2Dark,
    surfaceContainerHighest = RutaSurface2Dark,
    outline = RutaLineStrongDark,
    outlineVariant = RutaLineDark,
    error = RutaCoralTextDark,
    onError = RutaPaperDark,
    errorContainer = RutaCoralSoftDark,
    onErrorContainer = RutaCoralTextDark,
    inverseSurface = RutaInkDark,
    inverseOnSurface = RutaPaperDark,
    inversePrimary = RutaCoralText,
    scrim = Color.Black,
)

private val RutaAmoledColors = darkColorScheme(
    primary = RutaCoralDark,
    onPrimary = RutaOnCoral,
    primaryContainer = RutaCoralSoftDark,
    onPrimaryContainer = RutaCoralTextDark,
    secondary = RutaGreenDark,
    onSecondary = RutaPaperAmoled,
    secondaryContainer = RutaGreenSoftDark,
    onSecondaryContainer = RutaGreenTextDark,
    tertiary = RutaAmberDark,
    onTertiary = RutaPaperAmoled,
    tertiaryContainer = RutaSurface2Amoled,
    onTertiaryContainer = RutaInkDark,
    background = RutaPaperAmoled,
    onBackground = RutaInkDark,
    surface = RutaSurfaceAmoled,
    onSurface = RutaInkDark,
    surfaceVariant = RutaSurface2Amoled,
    onSurfaceVariant = RutaMutedDark,
    surfaceContainerLowest = RutaSurfaceAmoled,
    surfaceContainerLow = RutaSurfaceAmoled,
    surfaceContainer = RutaSurfaceAmoled,
    surfaceContainerHigh = RutaSurface2Amoled,
    surfaceContainerHighest = RutaSurface2Amoled,
    outline = RutaLineStrongAmoled,
    outlineVariant = RutaLineAmoled,
    error = RutaCoralTextDark,
    onError = RutaPaperAmoled,
    errorContainer = RutaCoralSoftDark,
    onErrorContainer = RutaCoralTextDark,
    inverseSurface = RutaInkDark,
    inverseOnSurface = RutaPaperAmoled,
    inversePrimary = RutaCoralText,
    scrim = Color.Black,
)

/**
 * v5 light and dark schemes. The kit remaps every surface and ink for dark;
 * the app follows the system theme by default. [amoled] swaps the dark
 * backgrounds for true black and leaves the accent colours untouched.
 */
@Composable
fun RutaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    amoled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val amoledActive = darkTheme && amoled
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
            val background = when {
                amoledActive -> RutaPaperAmoled
                darkTheme -> RutaPaperDark
                else -> RutaPaper
            }
            window.setBackgroundDrawable(ColorDrawable(background.toArgb()))
        }
    }
    CompositionLocalProvider(
        LocalRutaExtended provides when {
            amoledActive -> RutaAmoledExtended
            darkTheme -> RutaDarkExtended
            else -> RutaLightExtended
        },
    ) {
        MaterialTheme(
            colorScheme = when {
                amoledActive -> RutaAmoledColors
                darkTheme -> RutaDarkColors
                else -> RutaLightColors
            },
            shapes = RutaShapes,
            typography = RutaTypography,
            content = content,
        )
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
