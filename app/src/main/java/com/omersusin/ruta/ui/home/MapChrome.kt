package com.omersusin.ruta.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omersusin.ruta.R
import com.omersusin.ruta.ui.components.RutaGlassLayer
import com.omersusin.ruta.ui.theme.JetBrainsMono
import com.omersusin.ruta.ui.theme.RutaRadii
import com.omersusin.ruta.ui.theme.RutaThemeTokens
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * The two square credits the app draws at the bottom of a map. They sit
 * above the anchored panel, never under it, and stay identical on every
 * screen so attribution never drifts.
 */
@Composable
fun MapScaleChip(metersPerPixel: Double?, modifier: Modifier = Modifier) {
    if (metersPerPixel == null || metersPerPixel <= 0.0) return
    val tokens = RutaThemeTokens.extended
    val shape = RoundedCornerShape(RutaRadii.xs)
    val density = LocalDensity.current
    val maxBarWidth = 33.dp
    val maxBarWidthPx = with(density) { maxBarWidth.toPx() }
    val scaleMeters = remember(metersPerPixel, maxBarWidthPx) {
        niceScaleMeters(metersPerPixel, maxBarWidthPx)
    }
    val barWidth = with(density) {
        (scaleMeters / metersPerPixel).toFloat().toDp().coerceIn(2.dp, maxBarWidth)
    }
    RutaGlassLayer(
        shape = shape,
        border = BorderStroke(1.dp, tokens.lineStrong),
        elevation = 0.dp,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)) {
            Text(
                text = formatScaleDistance(scaleMeters),
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                lineHeight = 11.sp,
                color = tokens.muted,
            )
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .width(barWidth)
                    .height(5.dp)
                    .drawBehind {
                        val stroke = 1.dp.toPx()
                        drawLine(
                            color = tokens.muted,
                            start = Offset(0f, 0f),
                            end = Offset(0f, size.height),
                            strokeWidth = stroke,
                        )
                        drawLine(
                            color = tokens.muted,
                            start = Offset(size.width, 0f),
                            end = Offset(size.width, size.height),
                            strokeWidth = stroke,
                        )
                        drawLine(
                            color = tokens.muted,
                            start = Offset(0f, size.height - stroke / 2f),
                            end = Offset(size.width, size.height - stroke / 2f),
                            strokeWidth = stroke,
                        )
                    },
            )
        }
    }
}

/** Largest 1/2/5 x 10^n distance that fits the chip's bar at this zoom. */
internal fun niceScaleMeters(metersPerPixel: Double, barWidthPx: Float): Double {
    if (metersPerPixel <= 0.0 || barWidthPx <= 0f) return 0.0
    val maxMeters = metersPerPixel * barWidthPx
    val exponent = floor(log10(maxMeters))
    val unit = 10.0.pow(exponent)
    val base = maxMeters / unit
    val nice = when {
        base >= 5.0 -> 5.0
        base >= 2.0 -> 2.0
        else -> 1.0
    }
    return nice * unit
}

internal fun formatScaleDistance(meters: Double): String = when {
    meters >= 1000.0 -> "${(meters / 1000.0).roundToInt()} km"
    meters >= 1.0 -> "${meters.roundToInt()} m"
    else -> "${(meters * 100.0).roundToInt()} cm"
}

@Composable
fun MapAttributionChip(modifier: Modifier = Modifier) {
    val tokens = RutaThemeTokens.extended
    val uriHandler = LocalUriHandler.current
    val shape = RoundedCornerShape(RutaRadii.xs)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
            ) {
                runCatching {
                    uriHandler.openUri("https://www.openstreetmap.org/copyright")
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        RutaGlassLayer(
            shape = shape,
            border = BorderStroke(1.dp, tokens.lineStrong),
            elevation = 0.dp,
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.map_attribution),
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                lineHeight = 11.sp,
                color = tokens.muted,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            )
        }
    }
}
