package com.omersusin.ruta.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.omersusin.ruta.ui.theme.RutaFrost
import com.omersusin.ruta.ui.theme.RutaHairline
import com.omersusin.ruta.ui.theme.RutaMuted

/** Small tracked mono eyebrow label (section headers, stat captions). */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = RutaMuted) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = modifier,
    )
}

/**
 * Count-up number: animates between values instead of snapping, so live
 * step/distance readouts feel instrumented rather than redrawn.
 */
@Composable
fun AnimatedCountText(
    value: Long,
    format: (Long) -> String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    // Reduced motion (system animator scale 0): jump straight to the value.
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
    val animated by animateFloatAsState(
        targetValue = value.toFloat(),
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 500,
            easing = FastOutSlowInEasing,
        ),
        label = "animatedCount",
    )
    Text(
        text = format(animated.toLong()),
        style = style,
        color = color,
        modifier = modifier,
    )
}

/**
 * Frosted circular icon button for map overlays and page headers.
 * Always ≥44dp — the old 36dp circles were under the touch minimum.
 * Deliberately NO haptic: back/navigation taps are frequent interactions
 * (Apple HIG: haptics only for discrete meaningful events).
 */
@Composable
fun RutaCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    color: Color = RutaFrost,
    shadowElevation: Dp = 4.dp,
    glyph: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier
            .size(size)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = color,
        shadowElevation = shadowElevation,
        border = BorderStroke(1.dp, RutaHairline),
    ) {
        Box(contentAlignment = Alignment.Center) { glyph() }
    }
}
