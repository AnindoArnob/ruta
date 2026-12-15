package com.omersusin.ruta.ui.workout

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omersusin.ruta.R
import com.omersusin.ruta.data.Calibration
import com.omersusin.ruta.service.LiveWorkoutState
import com.omersusin.ruta.service.NowPlayingUiState
import com.omersusin.ruta.ui.components.RutaHaptic
import com.omersusin.ruta.ui.components.RutaIcon
import com.omersusin.ruta.ui.components.RutaIconKey
import com.omersusin.ruta.ui.components.rememberRutaHaptics
import com.omersusin.ruta.ui.home.MapAttributionChip
import com.omersusin.ruta.ui.home.MapScaleChip
import com.omersusin.ruta.ui.home.RutaMap
import com.omersusin.ruta.ui.theme.JetBrainsMono
import com.omersusin.ruta.ui.theme.RutaRadii
import com.omersusin.ruta.ui.theme.RutaThemeTokens
import com.omersusin.ruta.ui.theme.RutaType
import com.omersusin.ruta.ui.theme.rememberReducedMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.maplibre.android.geometry.LatLng
import java.text.NumberFormat
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Live, the cockpit. Map on top, one square panel below. The only coral
 * job on the panel is the finish control; the route and the live dot are
 * the pair allowed with it.
 */
@Composable
fun LiveWorkoutContent(
    routePoints: List<LatLng>,
    nowPoint: LatLng?,
    state: LiveWorkoutState,
    splitsSeconds: List<Long>,
    onPauseResumeClick: () -> Unit,
    onFinishClick: () -> Unit,
    onBackClick: () -> Unit,
    weightKg: Float = 70f,
    strideMeters: Float = 0.74f,
    useKm: Boolean = true,
    breakPoints: List<LatLng> = emptyList(),
    markerPoints: List<LatLng> = emptyList(),
    showMarkerControls: Boolean = true,
    calibrating: Boolean = false,
    onMarkerClick: () -> Unit = {},
    onCameraClick: () -> Unit = {},
    onMusicClick: () -> Unit = {},
    nowPlaying: NowPlayingUiState = NowPlayingUiState(),
    showNowPlaying: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val tokens = RutaThemeTokens.extended
    val haptics = rememberRutaHaptics()
    val locale = LocalConfiguration.current.locales[0]
    val decimalFormat = remember(locale) {
        NumberFormat.getInstance(locale).apply {
            minimumFractionDigits = 1
            maximumFractionDigits = 1
        }
    }
    val integerFormat = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val fontScale = LocalDensity.current.fontScale
    val dataScale = fontScale.coerceAtMost(1.35f)
    val labelScale = min(11f * fontScale, 14f) / fontScale

    fun dataSize(base: Float): TextUnit = (base * dataScale / fontScale).sp
    fun capped(base: Float, max: Float): TextUnit = (min(base * fontScale, max) / fontScale).sp

    val labelStyle = RutaType.label.copy(
        fontSize = labelScale.sp,
        lineHeight = (labelScale + 3f).sp,
    )
    val dataStyle = RutaType.data.copy(
        fontSize = dataSize(18f),
        lineHeight = dataSize(21f),
    )
    val heroStyle = RutaType.dataLg.copy(
        fontSize = dataSize(44f),
        lineHeight = dataSize(42f),
    )

    // Indoor distance is stride times steps; GPS metres are fiction indoors.
    val effectiveDistanceMeters = if (state.mode == "indoor") {
        state.steps * strideMeters.toDouble()
    } else {
        state.distanceMeters
    }
    val displayDistance = if (useKm) {
        effectiveDistanceMeters / 1000.0
    } else {
        effectiveDistanceMeters / 1609.344
    }
    val distanceText = if (displayDistance >= 0.05) {
        decimalFormat.format(displayDistance)
    } else {
        "0"
    }
    val distanceUnit = if (useKm) "km" else "mi"
    val seconds = state.movingSeconds
    val paceSeconds = if (effectiveDistanceMeters >= 100.0 && seconds > 0L) {
        seconds / (effectiveDistanceMeters / 1000.0)
    } else {
        null
    }
    val paceText = paceSeconds?.let { formatPace(if (useKm) it else it * 1.609344) } ?: "0′00″"

    val waiting = nowPoint == null && state.distanceMeters < 1.0
    val tagLabel = when {
        waiting -> stringResource(R.string.live_waiting_location)
        state.isPaused -> stringResource(R.string.live_paused)
        else -> stringResource(R.string.live_recording)
    }
    val reduced = rememberReducedMotion()
    val pulseTransition = rememberInfiniteTransition(label = "liveDotPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "liveDotAlpha",
    )
    val live = !state.isPaused && !waiting
    val dotAlpha = if (reduced || !live) 1f else pulseAlpha

    var intervalOn by remember { mutableStateOf(false) }
    var recenterSignal by remember { mutableStateOf(0) }

    val hasMusicSession = showNowPlaying &&
        (nowPlaying.isPlaying || nowPlaying.title.isNotBlank() || nowPlaying.artwork != null)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val panelMaxHeight = maxHeight * 0.70f
        Column(modifier = Modifier.fillMaxSize().background(tokens.paper)) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                RutaMap(
                    nowPoint = nowPoint,
                    routePoints = routePoints,
                    breakPoints = breakPoints,
                    markerPoints = markerPoints,
                    followLocation = true,
                    recenterSignal = recenterSignal,
                    modifier = Modifier.fillMaxSize(),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Row(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(RutaRadii.sm))
                            .background(tokens.paper)
                            .border(1.dp, tokens.ink, RoundedCornerShape(RutaRadii.sm))
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (live) tokens.coral.copy(alpha = dotAlpha)
                                    else colors.onSurfaceVariant,
                                ),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = tagLabel.uppercase(locale),
                            style = labelStyle,
                            color = tokens.ink,
                            maxLines = 1,
                        )
                        if (!waiting) {
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = formatElapsed(seconds),
                                style = dataStyle,
                                color = tokens.ink,
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    val recenterLabel = stringResource(R.string.live_recenter)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(RoundedCornerShape(RutaRadii.sm))
                            .background(tokens.paper)
                            .border(1.dp, tokens.ink, RoundedCornerShape(RutaRadii.sm))
                            .semantics { contentDescription = recenterLabel }
                            .clickable(role = Role.Button) { recenterSignal += 1 },
                        contentAlignment = Alignment.Center,
                    ) {
                        RutaIcon(
                            key = RutaIconKey.Target,
                            contentDescription = null,
                            size = 20.dp,
                            tint = tokens.ink,
                        )
                    }
                }

                MapScaleChip(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 10.dp),
                )
                MapAttributionChip(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 10.dp),
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.ink))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = panelMaxHeight)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.live_today_walk).uppercase(locale),
                            style = labelStyle,
                            color = colors.onSurfaceVariant,
                        )
                        Spacer(Modifier.weight(1f))
                        val accuracy = state.accuracyMeters
                        if (accuracy != null && !waiting) {
                            Text(
                                text = stringResource(
                                    R.string.live_gps_accuracy,
                                    accuracy.roundToInt(),
                                ),
                                fontFamily = JetBrainsMono,
                                fontSize = labelStyle.fontSize,
                                lineHeight = labelStyle.lineHeight,
                                color = tokens.paceFast,
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = distanceText,
                                style = heroStyle,
                                color = colors.onBackground,
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = distanceUnit,
                                style = RutaType.body.copy(
                                    fontSize = capped(15f, 18f),
                                    lineHeight = capped(20f, 24f),
                                ),
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 7.dp),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        val lastSplit = splitsSeconds.lastOrNull()
                        if (lastSplit != null) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                modifier = Modifier.padding(bottom = 4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.live_last_km).uppercase(locale),
                                    style = labelStyle,
                                    color = colors.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = formatPace(lastSplit.toDouble()),
                                    style = dataStyle,
                                    color = colors.onBackground,
                                )
                            }
                        }
                    }
                    if (calibrating) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                R.string.live_calibration,
                                state.steps.coerceAtMost(Calibration.TARGET_STEPS),
                                Calibration.TARGET_STEPS,
                            ),
                            style = RutaType.small.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onBackground,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                val stroke = 1.dp.toPx()
                                drawLine(
                                    color = tokens.line,
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, 0f),
                                    strokeWidth = stroke,
                                )
                                drawLine(
                                    color = tokens.line,
                                    start = Offset(0f, size.height - stroke / 2f),
                                    end = Offset(size.width, size.height - stroke / 2f),
                                    strokeWidth = stroke,
                                )
                            }
                            .padding(vertical = 7.dp),
                    ) {
                        LiveMetric(
                            label = stringResource(R.string.live_steps),
                            value = integerFormat.format(state.steps),
                            labelStyle = labelStyle,
                            dataStyle = dataStyle,
                            modifier = Modifier.weight(1f),
                        )
                        LiveMetric(
                            label = stringResource(R.string.live_time),
                            value = formatElapsed(seconds),
                            labelStyle = labelStyle,
                            dataStyle = dataStyle,
                            modifier = Modifier.weight(1f),
                            startPadding = 12.dp,
                            divider = tokens.line,
                        )
                        LiveMetric(
                            label = stringResource(R.string.live_pace),
                            value = paceText,
                            labelStyle = labelStyle,
                            dataStyle = dataStyle,
                            modifier = Modifier.weight(1f),
                            startPadding = 12.dp,
                            divider = tokens.line,
                        )
                    }

                    if (useKm && splitsSeconds.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Splits(
                            splitsSeconds = splitsSeconds,
                            labelStyle = labelStyle,
                            ink = colors.onBackground,
                            muted = colors.onSurfaceVariant,
                            line = tokens.line,
                            fast = tokens.paceFast,
                        )
                    }

                    Spacer(Modifier.height(18.dp))
                    ToolsRow(
                        showMarker = showMarkerControls,
                        intervalOn = intervalOn,
                        onMarkerClick = onMarkerClick,
                        onCameraClick = onCameraClick,
                        onIntervalClick = {
                            haptics(RutaHaptic.Light)
                            intervalOn = !intervalOn
                        },
                        labelStyle = RutaType.body.copy(
                            fontSize = capped(12.5f, 15f),
                            lineHeight = capped(17f, 20f),
                        ),
                        ink = colors.onBackground,
                        muted = colors.onSurfaceVariant,
                        line = tokens.line,
                    )

                    if (hasMusicSession) {
                        MusicStrip(
                            nowPlaying = nowPlaying,
                            onMusicClick = onMusicClick,
                            titleStyle = RutaType.body.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = capped(13f, 16f),
                                lineHeight = capped(16f, 19f),
                            ),
                            artistStyle = RutaType.small.copy(
                                fontSize = capped(11f, 14f),
                                lineHeight = capped(14f, 17f),
                            ),
                            ink = colors.onBackground,
                            muted = colors.onSurfaceVariant,
                            line = tokens.line,
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Top,
                    ) {
                        ControlColumn(
                            label = stringResource(
                                if (state.isPaused) R.string.live_resume else R.string.live_pause,
                            ),
                            labelStyle = RutaType.label.copy(
                                fontSize = capped(11f, 20f),
                                lineHeight = capped(14f, 23f),
                            ),
                            muted = colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, tokens.ink, CircleShape)
                                    .clickable(role = Role.Button) {
                                        haptics(RutaHaptic.Light)
                                        onPauseResumeClick()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                RutaIcon(
                                    key = if (state.isPaused) RutaIconKey.Play else RutaIconKey.Pause,
                                    contentDescription = null,
                                    size = 22.dp,
                                    tint = tokens.ink,
                                )
                            }
                        }
                        ControlColumn(
                            label = stringResource(R.string.live_finish),
                            labelStyle = RutaType.label.copy(
                                fontSize = capped(11f, 20f),
                                lineHeight = capped(14f, 23f),
                            ),
                            muted = colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        ) {
                            FinishControl(
                                onFinishClick = onFinishClick,
                                haptics = haptics,
                                coral = tokens.coral,
                                line = tokens.line,
                                label = stringResource(R.string.live_finish),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveMetric(
    label: String,
    value: String,
    labelStyle: androidx.compose.ui.text.TextStyle,
    dataStyle: androidx.compose.ui.text.TextStyle,
    modifier: Modifier = Modifier,
    startPadding: androidx.compose.ui.unit.Dp = 0.dp,
    divider: Color = Color.Transparent,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .drawBehind {
                if (divider != Color.Transparent) {
                    drawLine(
                        color = divider,
                        start = Offset(0f, 0f),
                        end = Offset(0f, size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }
            .padding(start = startPadding, end = 8.dp),
    ) {
        Text(
            text = label.uppercase(LocalConfiguration.current.locales[0]),
            style = labelStyle,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = dataStyle,
            color = colors.onBackground,
            maxLines = 1,
        )
    }
}

@Composable
private fun Splits(
    splitsSeconds: List<Long>,
    labelStyle: androidx.compose.ui.text.TextStyle,
    ink: Color,
    muted: Color,
    line: Color,
    fast: Color,
) {
    val locale = LocalConfiguration.current.locales[0]
    val fontScale = LocalDensity.current.fontScale
    val shown = splitsSeconds.takeLast(4)
    val best = shown.minOrNull() ?: return
    val worst = shown.maxOrNull() ?: best
    val maxBar = 35.dp
    val splitLabelStyle = androidx.compose.ui.text.TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Medium,
        fontSize = (min(10.5f * fontScale, 13f) / fontScale).sp,
        lineHeight = (min(12.5f * fontScale, 16f) / fontScale).sp,
        fontFeatureSettings = "tnum",
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.live_km_splits).uppercase(locale),
                style = labelStyle,
                color = muted,
            )
            Text(
                text = stringResource(R.string.live_best, formatPace(best.toDouble()))
                    .uppercase(locale),
                style = labelStyle,
                color = fast,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(38.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            shown.forEach { seconds ->
                val ratio = seconds.toFloat() / worst.coerceAtLeast(1L)
                Box(
                    modifier = Modifier.weight(1f).height(38.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .width(9.dp)
                            .height(maxOf(maxBar * ratio, 4.dp))
                            .background(if (seconds == best) fast else ink.copy(alpha = 0.30f)),
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(line))
        Spacer(Modifier.height(5.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            shown.forEach { seconds ->
                Text(
                    text = formatPace(seconds.toDouble()),
                    style = splitLabelStyle,
                    color = if (seconds == best) fast else muted,
                    fontWeight = if (seconds == best) FontWeight.SemiBold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ToolsRow(
    showMarker: Boolean,
    intervalOn: Boolean,
    onMarkerClick: () -> Unit,
    onCameraClick: () -> Unit,
    onIntervalClick: () -> Unit,
    labelStyle: androidx.compose.ui.text.TextStyle,
    ink: Color,
    muted: Color,
    line: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val stroke = 1.dp.toPx()
                drawLine(
                    color = line,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = stroke,
                )
                drawLine(
                    color = line,
                    start = Offset(0f, size.height - stroke / 2f),
                    end = Offset(size.width, size.height - stroke / 2f),
                    strokeWidth = stroke,
                )
            },
    ) {
        val cells = buildList {
            if (showMarker) {
                add(
                    Triple(
                        RutaIconKey.Pin,
                        R.string.live_marker,
                        onMarkerClick,
                    ),
                )
            }
            add(Triple(RutaIconKey.Camera, R.string.live_photo, onCameraClick))
            add(Triple(RutaIconKey.Route, R.string.live_interval, onIntervalClick))
        }
        cells.forEachIndexed { index, (icon, labelRes, action) ->
            val isInterval = icon == RutaIconKey.Route
            val on = isInterval && intervalOn
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .clickable(role = Role.Button, onClick = action)
                    .drawBehind {
                        if (index > 0) {
                            drawLine(
                                color = line,
                                start = Offset(0f, 8.dp.toPx()),
                                end = Offset(0f, size.height - 8.dp.toPx()),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                        if (on) {
                            drawLine(
                                color = ink,
                                start = Offset(size.width * 0.2f, size.height - 2.dp.toPx()),
                                end = Offset(size.width * 0.8f, size.height - 2.dp.toPx()),
                                strokeWidth = 2.dp.toPx(),
                            )
                        }
                    }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                RutaIcon(
                    key = icon,
                    contentDescription = if (on) {
                        stringResource(R.string.live_interval_on)
                    } else {
                        null
                    },
                    size = 20.dp,
                    tint = if (on) ink else muted,
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = stringResource(labelRes),
                    style = labelStyle,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MusicStrip(
    nowPlaying: NowPlayingUiState,
    onMusicClick: () -> Unit,
    titleStyle: androidx.compose.ui.text.TextStyle,
    artistStyle: androidx.compose.ui.text.TextStyle,
    ink: Color,
    muted: Color,
    line: Color,
) {
    val coverSize = if (LocalDensity.current.fontScale >= 1.5f) 44.dp else 34.dp
    val shape = RoundedCornerShape(RutaRadii.md)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, line, shape)
            .clickable(role = Role.Button, onClick = onMusicClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val artwork = nowPlaying.artwork
        Box(
            modifier = Modifier
                .size(coverSize)
                .clip(RoundedCornerShape(RutaRadii.xs))
                .background(Color.Transparent)
                .border(1.dp, line, RoundedCornerShape(RutaRadii.xs)),
            contentAlignment = Alignment.Center,
        ) {
            if (artwork != null) {
                Image(
                    bitmap = artwork.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                RutaIcon(
                    key = RutaIconKey.Music,
                    contentDescription = null,
                    size = 22.dp,
                    tint = ink,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = nowPlaying.title,
                style = titleStyle,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (nowPlaying.artist.isNotBlank()) {
                Text(
                    text = nowPlaying.artist,
                    style = artistStyle,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        RutaIcon(
            key = if (nowPlaying.isPlaying) RutaIconKey.Pause else RutaIconKey.Play,
            contentDescription = null,
            size = 18.dp,
            tint = ink,
        )
        Spacer(Modifier.width(14.dp))
        RutaIcon(
            key = RutaIconKey.Next,
            contentDescription = null,
            size = 18.dp,
            tint = ink,
        )
    }
}

@Composable
private fun ControlColumn(
    label: String,
    labelStyle: androidx.compose.ui.text.TextStyle,
    muted: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.height(70.dp),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = labelStyle,
            color = muted,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun FinishControl(
    onFinishClick: () -> Unit,
    haptics: (RutaHaptic) -> Unit,
    coral: Color,
    line: Color,
    label: String,
) {
    val progress = remember { Animatable(0f) }
    var completed by remember { mutableStateOf(false) }
    // Animatable calls are ordinary suspend functions, but the pointer
    // scope is @RestrictsSuspension, so they run on the composition scope.
    var animationJob by remember { mutableStateOf<Job?>(null) }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    Box(
        modifier = Modifier
            .size(62.dp)
            .drawBehind {
                if (progress.value > 0f) {
                    drawArc(
                        color = coral,
                        startAngle = -90f,
                        sweepAngle = 360f * progress.value,
                        useCenter = false,
                        topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                        size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                        style = Stroke(
                            width = with(density) { 2.dp.toPx() },
                            cap = StrokeCap.Round,
                        ),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(coral)
                .semantics {
                    onClick(label = label) {
                        onFinishClick()
                        true
                    }
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        completed = false
                        animationJob?.cancel()
                        animationJob = scope.launch {
                            progress.snapTo(0f)
                            progress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(600, easing = LinearEasing),
                            )
                            if (progress.value >= 1f) {
                                completed = true
                                haptics(RutaHaptic.Heavy)
                                onFinishClick()
                            }
                        }
                        waitForUpOrCancellation()
                        if (!completed) {
                            animationJob?.cancel()
                            animationJob = scope.launch {
                                progress.animateTo(0f, tween(120))
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            RutaIcon(
                key = RutaIconKey.Stop,
                contentDescription = null,
                size = 22.dp,
                tint = Color.White,
            )
        }
    }
}

private fun formatElapsed(totalSeconds: Long): String {
    val seconds = totalSeconds.coerceAtLeast(0L)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainder = seconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, remainder)
    } else {
        "%d:%02d".format(minutes, remainder)
    }
}

private fun formatPace(secondsPerUnit: Double): String {
    if (secondsPerUnit <= 0.0 || !secondsPerUnit.isFinite()) return "0′00″"
    val total = secondsPerUnit.roundToInt()
    return "${total / 60}′${(total % 60).toString().padStart(2, '0')}″"
}
