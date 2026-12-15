package com.omersusin.ruta.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omersusin.ruta.R
import com.omersusin.ruta.data.Calibration
import com.omersusin.ruta.data.DistanceUnits
import com.omersusin.ruta.ui.components.RutaButton
import com.omersusin.ruta.ui.components.RutaDestination
import com.omersusin.ruta.ui.components.RutaHaptic
import com.omersusin.ruta.ui.components.RutaIcon
import com.omersusin.ruta.ui.components.RutaIconKey
import com.omersusin.ruta.ui.components.RutaNavBar
import com.omersusin.ruta.ui.components.rememberRutaHaptics
import com.omersusin.ruta.ui.theme.RutaRadii
import com.omersusin.ruta.ui.theme.RutaThemeTokens
import com.omersusin.ruta.ui.theme.RutaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.maplibre.android.geometry.LatLng
import java.net.URL
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Steps per minute used for the estimated active time on Home. The number
 * is a calm walking cadence, not a health claim: it turns the day's steps
 * into the two fields the ledger shows beside distance.
 */
private const val STEPS_PER_MINUTE = 117.0

private val ModeKeys = listOf(
    "walk" to R.string.mode_walk,
    "dog" to R.string.mode_dog,
    "indoor" to R.string.mode_indoor,
    "wheelchair" to R.string.mode_wheelchair,
)

/**
 * Home, the ledger. Map on top, one square panel below, three destinations
 * in the nav. One coral job: the start button, plus today in the week strip
 * and the route on the map, which the rules allow as a pair.
 */
@Composable
fun HomeContent(
    stepsToday: Long,
    goalSteps: Int,
    weekSteps: Map<Long, Long>,
    todayEpochDay: Long,
    streakDays: Int,
    nowPoint: LatLng?,
    routePoints: List<LatLng>,
    breakPoints: List<LatLng>,
    markerPoints: List<LatLng>,
    isRecording: Boolean,
    selectedWalkMode: String,
    onWalkModeSelected: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onStartWalkClick: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenStats: () -> Unit,
    showActivityPermissionBanner: Boolean,
    onGrantActivityClick: () -> Unit,
    showCalibrationBanner: Boolean,
    onCalibrateClick: () -> Unit,
    onCalibrateDismiss: () -> Unit,
    useKm: Boolean,
    strideMeters: Float,
) {
    val colors = MaterialTheme.colorScheme
    val tokens = RutaThemeTokens.extended
    val haptics = rememberRutaHaptics()
    val locale = remember { Locale.getDefault() }
    val integerFormat = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val decimalFormat = remember(locale) {
        NumberFormat.getInstance(locale).apply {
            minimumFractionDigits = 1
            maximumFractionDigits = 1
        }
    }
    val dayFormat = remember(locale) { DateTimeFormatter.ofPattern("EEE", locale) }
    val dateFormat = remember(locale) { DateTimeFormatter.ofPattern("d MMMM EEEE", locale) }

    val fontScale = LocalDensity.current.fontScale
    // Data type grows to 1.35x like the approved font scale 2 sheet, then
    // stops. Labels stop at 14. Body text keeps scaling with the system.
    val dataScale = fontScale.coerceAtMost(1.35f)
    val metricsScale = min(11f * fontScale, 14f) / fontScale

    fun dataSize(base: Float): TextUnit = (base * dataScale / fontScale).sp
    val labelStyle = RutaType.label.copy(
        fontSize = metricsScale.sp,
        lineHeight = (metricsScale + 3f).sp,
    )
    val dataStyle = RutaType.data.copy(
        fontSize = dataSize(18f),
        lineHeight = dataSize(21f),
    )
    val heroStyle = RutaType.hero.copy(
        fontSize = dataSize(56f),
        lineHeight = dataSize(52f),
    )

    val distanceMeters = DistanceUnits.estimatedMeters(stepsToday, strideMeters)
    val distanceValue = if (useKm) {
        DistanceUnits.metersToKm(distanceMeters)
    } else {
        DistanceUnits.metersToMiles(distanceMeters)
    }
    val distanceUnit = if (useKm) "km" else "mi"
    val minutes = (stepsToday / STEPS_PER_MINUTE).roundToInt()
    val paceSeconds = if (distanceValue > 0.05 && minutes > 0) {
        (minutes * 60.0 / distanceValue).roundToInt()
    } else {
        0
    }
    val paceText = if (paceSeconds > 0) {
        "${paceSeconds / 60}′${(paceSeconds % 60).toString().padStart(2, '0')}″"
    } else {
        "—"
    }
    val fraction = if (goalSteps > 0) {
        (stepsToday.toFloat() / goalSteps).coerceIn(0f, 1f)
    } else {
        0f
    }
    val remainingSteps = (goalSteps - stepsToday).coerceAtLeast(0L)
    val goalPercent = if (goalSteps > 0) {
        (stepsToday * 100.0 / goalSteps).roundToInt().coerceAtLeast(0)
    } else {
        0
    }

    var weatherC by remember { mutableStateOf<Int?>(null) }
    val weatherLat = nowPoint?.let { (it.latitude * 100).roundToInt() / 100.0 }
    val weatherLon = nowPoint?.let { (it.longitude * 100).roundToInt() / 100.0 }
    LaunchedEffect(weatherLat, weatherLon) {
        val lat = weatherLat ?: return@LaunchedEffect
        val lon = weatherLon ?: return@LaunchedEffect
        weatherC = fetchTemperatureC(lat, lon) ?: weatherC
    }

    var modeDialogOpen by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val panelMaxHeight = maxHeight * 0.62f
        Column(modifier = Modifier.fillMaxSize().background(tokens.paper)) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                RutaMap(
                    nowPoint = nowPoint,
                    routePoints = routePoints,
                    breakPoints = breakPoints,
                    markerPoints = markerPoints,
                    followLocation = false,
                    modifier = Modifier.fillMaxSize(),
                )
                HomeMapLabels(
                    dateText = dateFormat.format(LocalDate.ofEpochDay(todayEpochDay)),
                    weatherC = weatherC,
                    onSettingsClick = onSettingsClick,
                    labelStyle = labelStyle,
                    dataStyle = dataStyle,
                )
                AnimatedMessage(
                    visible = showActivityPermissionBanner,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 76.dp),
                ) {
                    MessageCard(
                        title = stringResource(R.string.home_permission_title),
                        body = stringResource(R.string.home_permission_body),
                        actionLabel = stringResource(R.string.home_allow),
                        onAction = onGrantActivityClick,
                    )
                }
                AnimatedMessage(
                    visible = showCalibrationBanner && !showActivityPermissionBanner,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 76.dp),
                ) {
                    MessageCard(
                        title = stringResource(R.string.home_calibration_title),
                        body = stringResource(
                            R.string.home_calibration_body,
                            Calibration.TARGET_STEPS,
                        ),
                        actionLabel = stringResource(R.string.home_calibration_start),
                        onAction = onCalibrateClick,
                        secondaryLabel = stringResource(R.string.home_calibration_skip),
                        onSecondary = onCalibrateDismiss,
                    )
                }
            }

            Column(modifier = Modifier.fillMaxWidth().background(tokens.paper)) {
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
                            text = stringResource(R.string.home_today).uppercase(locale),
                            style = labelStyle,
                            color = colors.onSurfaceVariant,
                        )
                        Spacer(Modifier.weight(1f))
                        if (streakDays > 0) {
                            Text(
                                text = stringResource(R.string.home_streak, streakDays)
                                    .uppercase(locale),
                                style = labelStyle,
                                color = colors.onBackground,
                                textAlign = TextAlign.End,
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = integerFormat.format(stepsToday),
                            style = heroStyle,
                            color = colors.onBackground,
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = stringResource(R.string.home_steps_unit),
                            style = RutaType.body,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 9.dp),
                        )
                        Spacer(Modifier.weight(1f))
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.padding(bottom = 5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.home_goal).uppercase(locale),
                                style = labelStyle,
                                color = colors.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = integerFormat.format(goalSteps.toLong()),
                                style = dataStyle,
                                color = colors.onBackground,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    StepRuler(
                        fraction = fraction,
                        track = tokens.line,
                        ink = colors.onBackground,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (remainingSteps == 0L) {
                                stringResource(R.string.home_goal_reached)
                            } else {
                                stringResource(
                                    R.string.home_steps_left,
                                    integerFormat.format(remainingSteps),
                                )
                            },
                            style = labelStyle.copy(letterSpacing = 0.sp),
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = stringResource(R.string.home_percent, goalPercent),
                            style = labelStyle.copy(letterSpacing = 0.sp),
                            color = colors.onBackground,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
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
                        Metric(
                            label = stringResource(R.string.home_distance),
                            value = decimalFormat.format(distanceValue),
                            unit = distanceUnit,
                            labelStyle = labelStyle,
                            dataStyle = dataStyle,
                            modifier = Modifier.weight(1f),
                        )
                        Metric(
                            label = stringResource(R.string.home_duration),
                            value = minutes.toString(),
                            unit = stringResource(R.string.home_minutes_unit),
                            labelStyle = labelStyle,
                            dataStyle = dataStyle,
                            modifier = Modifier.weight(1f),
                            startPadding = 12.dp,
                            divider = tokens.line,
                        )
                        Metric(
                            label = stringResource(R.string.home_pace),
                            value = paceText,
                            unit = null,
                            labelStyle = labelStyle,
                            dataStyle = dataStyle,
                            modifier = Modifier.weight(1f),
                            startPadding = 12.dp,
                            divider = tokens.line,
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = stringResource(R.string.home_last_seven_days).uppercase(locale),
                        style = labelStyle,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    WeekStrip(
                        weekSteps = weekSteps,
                        todayEpochDay = todayEpochDay,
                        goalSteps = goalSteps,
                        dayFormat = dayFormat,
                        labelStyle = labelStyle.copy(
                            fontSize = (min(10.5f * fontScale, 13f) / fontScale).sp,
                            letterSpacing = 0.sp,
                        ),
                        ink = colors.onBackground,
                        muted = colors.onSurfaceVariant,
                        coral = tokens.coral,
                        coralText = tokens.coralText,
                        line = tokens.line,
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.line))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) { modeDialogOpen = true },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.home_mode).uppercase(locale),
                            style = labelStyle,
                            color = colors.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(
                                ModeKeys.firstOrNull { it.first == selectedWalkMode }?.second
                                    ?: R.string.mode_walk,
                            ),
                            style = RutaType.body.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        RutaIcon(
                            key = RutaIconKey.Next,
                            contentDescription = null,
                            size = 16.dp,
                            tint = colors.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    RutaButton(
                        text = stringResource(
                            if (isRecording) R.string.home_recording else R.string.home_start_walk,
                        ),
                        onClick = {
                            haptics(if (isRecording) RutaHaptic.Light else RutaHaptic.Double)
                            onStartWalkClick()
                        },
                        leading = {
                            RutaIcon(
                                key = RutaIconKey.Play,
                                contentDescription = null,
                                size = 18.dp,
                                tint = colors.onPrimary,
                            )
                        },
                    )
                }
            }

            RutaNavBar(
                selected = RutaDestination.Home,
                onSelect = { destination ->
                    when (destination) {
                        RutaDestination.Home -> Unit
                        RutaDestination.History -> onOpenHistory()
                        RutaDestination.Stats -> onOpenStats()
                    }
                },
            )
        }
    }

    if (modeDialogOpen) {
        AlertDialog(
            onDismissRequest = { modeDialogOpen = false },
            shape = RoundedCornerShape(RutaRadii.dialog),
            containerColor = tokens.paper,
            titleContentColor = colors.onBackground,
            textContentColor = colors.onBackground,
            title = {
                Text(
                    text = stringResource(R.string.home_mode_title),
                    style = RutaType.heading,
                )
            },
            text = {
                Column {
                    ModeKeys.forEach { (key, labelRes) ->
                        val selected = key == selectedWalkMode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        haptics(RutaHaptic.Light)
                                        onWalkModeSelected(key)
                                        modeDialogOpen = false
                                    },
                                )
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = RutaType.body,
                                color = colors.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                RutaIcon(
                                    key = RutaIconKey.Check,
                                    contentDescription = stringResource(R.string.home_mode_selected),
                                    size = 20.dp,
                                    tint = colors.onBackground,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { modeDialogOpen = false }) {
                    Text(
                        text = stringResource(R.string.common_close),
                        color = colors.onBackground,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
        )
    }
}

@Composable
private fun HomeMapLabels(
    dateText: String,
    weatherC: Int?,
    onSettingsClick: () -> Unit,
    labelStyle: androidx.compose.ui.text.TextStyle,
    dataStyle: androidx.compose.ui.text.TextStyle,
) {
    val colors = MaterialTheme.colorScheme
    val tokens = RutaThemeTokens.extended
    val locale = LocalConfiguration.current.locales[0]
    Box(modifier = Modifier.fillMaxSize()) {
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
                    .drawBehind {
                        val stroke = 1.dp.toPx()
                        drawRect(
                            color = tokens.ink,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
                            size = androidx.compose.ui.geometry.Size(
                                size.width - stroke,
                                size.height - stroke,
                            ),
                            topLeft = Offset(stroke / 2f, stroke / 2f),
                        )
                    }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = dateText.uppercase(locale),
                    style = labelStyle,
                    color = tokens.ink,
                    maxLines = 1,
                )
                if (weatherC != null) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(12.dp)
                            .background(tokens.line),
                    )
                    Spacer(Modifier.width(8.dp))
                    RutaIcon(
                        key = RutaIconKey.WeatherClear,
                        contentDescription = null,
                        size = 16.dp,
                        tint = tokens.ink,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$weatherC°",
                        style = dataStyle,
                        color = tokens.ink,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            val settings = stringResource(R.string.home_settings_description)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(RoundedCornerShape(RutaRadii.sm))
                    .background(tokens.paper)
                    .drawBehind {
                        val stroke = 1.dp.toPx()
                        drawRect(
                            color = tokens.ink,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
                            size = androidx.compose.ui.geometry.Size(
                                size.width - stroke,
                                size.height - stroke,
                            ),
                            topLeft = Offset(stroke / 2f, stroke / 2f),
                        )
                    }
                    .semantics { contentDescription = settings }
                    .clickable(role = Role.Button, onClick = onSettingsClick),
                contentAlignment = Alignment.Center,
            ) {
                RutaIcon(
                    key = RutaIconKey.Sliders,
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
}

/**
 * Goal progress as a 60 tick ruler. Ticks fill from left to right, major
 * marks every five ticks read as a measuring scale, and the goal tick is
 * full height. The fill animates so a step landing feels like the needle
 * moving, not a bar jumping.
 */
@Composable
private fun StepRuler(fraction: Float, track: Color, ink: Color) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "stepRulerFill",
    )
    Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
        val tickCount = 60
        val barWidth = 1.5.dp.toPx()
        val step = (size.width - barWidth) / (tickCount - 1)
        val fillTick = animated * (tickCount - 1)
        for (index in 0 until tickCount) {
            val x = index * step + barWidth / 2f
            val heightFraction = when {
                index == tickCount - 1 -> 1f
                index % 5 == 0 -> 0.62f
                else -> 0.38f
            }
            val barHeight = size.height * heightFraction
            val filled = index <= fillTick + 0.001f
            drawLine(
                color = if (filled) ink else track,
                start = Offset(x, size.height),
                end = Offset(x, size.height - barHeight),
                strokeWidth = barWidth,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun Metric(
    label: String,
    value: String,
    unit: String?,
    labelStyle: androidx.compose.ui.text.TextStyle,
    dataStyle: androidx.compose.ui.text.TextStyle,
    modifier: Modifier = Modifier,
    startPadding: Dp = 0.dp,
    divider: Color = Color.Transparent,
) {
    val colors = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0]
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
            text = label.uppercase(locale),
            style = labelStyle,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = dataStyle,
                color = colors.onBackground,
                maxLines = 1,
            )
            if (unit != null) {
                Spacer(Modifier.width(3.dp))
                Text(
                    text = unit,
                    fontFamily = com.omersusin.ruta.ui.theme.JetBrainsMono,
                    fontSize = dataStyle.fontSize * 0.62f,
                    lineHeight = dataStyle.lineHeight,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun WeekStrip(
    weekSteps: Map<Long, Long>,
    todayEpochDay: Long,
    goalSteps: Int,
    dayFormat: DateTimeFormatter,
    labelStyle: androidx.compose.ui.text.TextStyle,
    ink: Color,
    muted: Color,
    coral: Color,
    coralText: Color,
    line: Color,
) {
    val goal = goalSteps.coerceAtLeast(1)
    val days = remember(todayEpochDay) { (0 until 7).map { todayEpochDay - 6 + it } }
    val maxBar = 28.dp
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            days.forEach { epochDay ->
                val steps = weekSteps[epochDay] ?: 0L
                val proportional = maxBar * (steps.toFloat() / goal).coerceIn(0f, 1f)
                // A day with real steps always shows at least 3dp; without
                // the floor a quiet week reads as an empty strip.
                val barHeight = if (steps > 0) maxOf(proportional, 3.dp) else 0.dp
                Box(
                    modifier = Modifier.weight(1f).height(maxBar),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    if (barHeight > 0.dp) {
                        Box(
                            modifier = Modifier
                                .width(12.dp)
                                .height(barHeight)
                                .background(
                                    if (epochDay == todayEpochDay) coral else ink.copy(alpha = 0.28f),
                                ),
                        )
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(line))
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            days.forEach { epochDay ->
                val today = epochDay == todayEpochDay
                Text(
                    text = LocalDate.ofEpochDay(epochDay).format(dayFormat),
                    style = labelStyle,
                    color = if (today) coralText else muted,
                    fontWeight = if (today) FontWeight.SemiBold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MessageCard(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val tokens = RutaThemeTokens.extended
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RutaRadii.sm),
        color = tokens.paper,
        border = BorderStroke(1.dp, tokens.ink),
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = RutaType.small.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onBackground,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = body,
                    style = RutaType.small,
                    color = colors.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = actionLabel,
                    style = RutaType.small.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onBackground,
                    modifier = Modifier
                        .clip(RoundedCornerShape(RutaRadii.xs))
                        .clickable(role = Role.Button, onClick = onAction)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                )
                if (secondaryLabel != null && onSecondary != null) {
                    Text(
                        text = secondaryLabel,
                        style = RutaType.small,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier
                            .clickable(role = Role.Button, onClick = onSecondary)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedMessage(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = androidx.compose.animation.fadeIn() +
            androidx.compose.animation.expandVertically(),
        exit = androidx.compose.animation.fadeOut() +
            androidx.compose.animation.shrinkVertically(),
    ) {
        content()
    }
}

/**
 * One-shot Open-Meteo temperature. Coordinates stay rounded to two decimals
 * (about 1 km) before they leave the device; the effect keys on that cell,
 * so GPS jitter never refetches per fix.
 */
private suspend fun fetchTemperatureC(latitude: Double, longitude: Double): Int? =
    runCatching {
        withContext(Dispatchers.IO) {
            val roundedLat = String.format(Locale.US, "%.2f", latitude)
            val roundedLon = String.format(Locale.US, "%.2f", longitude)
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$roundedLat" +
                "&longitude=$roundedLon&current=temperature_2m"
            val text = URL(url).openStream().bufferedReader().use { it.readText() }
            JSONObject(text).getJSONObject("current").getDouble("temperature_2m").roundToInt()
        }
    }.getOrNull()
