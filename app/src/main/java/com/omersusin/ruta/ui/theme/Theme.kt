package com.omersusin.ruta.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Locked D-direction tokens (see DESIGN.md in repo root).
// TODO(theme): bundle Instrument Sans + JetBrains Mono and build the real
// Typography here; skeleton uses the platform type scale on purpose.
val RutaInk = Color(0xFF17202A)
val RutaCoral = Color(0xFFE8502F)
val RutaPaceFast = Color(0xFF2FA84F)
val RutaPaceSlow = Color(0xFFE9A13B)
val RutaMuted = Color(0xFF7C8288)
val RutaHairline = Color(0xFFECECE6)

private val RutaLightColors = lightColorScheme(
    primary = RutaCoral,
    onPrimary = Color.White,
    secondary = RutaPaceSlow,
    tertiary = RutaPaceFast,
    background = Color.White,
    onBackground = RutaInk,
    surface = Color.White,
    onSurface = RutaInk,
    onSurfaceVariant = RutaMuted,
    outline = RutaHairline,
)

private val RutaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
)

@Composable
fun RutaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RutaLightColors,
        shapes = RutaShapes,
        content = content,
    )
}
