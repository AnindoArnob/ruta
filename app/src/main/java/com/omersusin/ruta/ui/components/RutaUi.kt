package com.omersusin.ruta.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.omersusin.ruta.ui.theme.RutaElevations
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

/** Container tone for [RutaCircleButton]. Frost is the historical default. */
enum class RutaCircleButtonTone {
    /** Translucent caller colour fill (RutaFrost by default) with shadow and hairline, for map overlays. */
    Frost,

    /** Opaque surfaceContainerLow fill with Level1 tonal elevation, for paper and sheet headers. */
    Tonal,

    /** Primary fill with no border, for the one focal action on a screen. */
    Filled,
}

/**
 * Circular icon button for map overlays and page headers, built on the
 * Material 3 [Surface] clickable overload. Surface owns the shape, the
 * clipped bounded ripple, and the Role.Button semantics, so the ripple
 * can never draw as a square over a circular face.
 *
 * Why not FilledTonalIconButton here: that component fixes its own
 * 40dp visual size and scheme container colours and exposes no shadow
 * elevation, while current call sites pass custom Canvas glyph lambdas
 * at caller chosen sizes on a translucent RutaFrost token over the map.
 * Pass 7 migration candidates are the paper header back buttons (Stats,
 * Settings, History) once their glyphs become real Icons: those can
 * move to FilledTonalIconButton directly. Map overlay buttons (home
 * settings, live back, marker, camera) should keep this Frost Surface
 * version because FilledTonalIconButton is opaque secondaryContainer.
 *
 * Touch target: minimumInteractiveComponentSize() comes before the
 * visual size modifier, so a request below 48dp still gets the 48dp
 * minimum interactive floor. Deliberately NO haptic: back/navigation
 * taps are frequent interactions (Apple HIG: haptics only for discrete
 * meaningful events).
 *
 * [color] is only honoured for [RutaCircleButtonTone.Frost]. Tonal and
 * Filled resolve their container colour from the colour scheme.
 */
@Composable
fun RutaCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    color: Color = RutaFrost,
    shadowElevation: Dp = RutaElevations.Level2,
    contentDescription: String? = null,
    tone: RutaCircleButtonTone = RutaCircleButtonTone.Frost,
    glyph: @Composable () -> Unit,
) {
    val resolvedColor = when (tone) {
        RutaCircleButtonTone.Frost -> color
        RutaCircleButtonTone.Tonal -> MaterialTheme.colorScheme.surfaceContainerLow
        RutaCircleButtonTone.Filled -> MaterialTheme.colorScheme.primary
    }
    val resolvedTonalElevation = if (tone == RutaCircleButtonTone.Tonal) {
        RutaElevations.Level1
    } else {
        RutaElevations.Level0
    }
    val resolvedBorder = if (tone == RutaCircleButtonTone.Filled) {
        null
    } else {
        BorderStroke(1.dp, RutaHairline)
    }
    val capturedDescription = contentDescription
    val descriptionModifier = if (capturedDescription != null) {
        Modifier.semantics(mergeDescendants = true) {
            this.contentDescription = capturedDescription
            role = Role.Button
        }
    } else {
        Modifier
    }
    Surface(
        onClick = onClick,
        modifier = modifier
            .then(descriptionModifier)
            .minimumInteractiveComponentSize()
            .size(size),
        shape = CircleShape,
        color = resolvedColor,
        tonalElevation = resolvedTonalElevation,
        shadowElevation = shadowElevation,
        border = resolvedBorder,
        // No indication argument: this BOM's clickable Surface takes none.
        // LocalIndication supplies the bounded ripple, clipped to CircleShape
        // by Surface itself, which is exactly the shape-clipped press we want.
    ) {
        Box(contentAlignment = Alignment.Center) { glyph() }
    }
}
