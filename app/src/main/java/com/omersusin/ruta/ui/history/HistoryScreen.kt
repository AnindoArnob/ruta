package com.omersusin.ruta.ui.history

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.provider.Settings
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omersusin.ruta.R
import com.omersusin.ruta.data.CalorieEstimator
import com.omersusin.ruta.data.GeoMath
import com.omersusin.ruta.data.db.BreakMarkerEntity
import com.omersusin.ruta.data.db.RoutePointEntity
import com.omersusin.ruta.data.db.WorkoutEntity
import com.omersusin.ruta.ui.home.RutaMap
import com.omersusin.ruta.ui.components.RutaButton
import com.omersusin.ruta.ui.components.RutaButtonVariant
import com.omersusin.ruta.ui.components.RutaCircleButton
import com.omersusin.ruta.ui.components.RutaHaptic
import com.omersusin.ruta.ui.components.RutaIcon
import com.omersusin.ruta.ui.components.RutaIconKey
import com.omersusin.ruta.ui.components.rememberRutaHaptics
import com.omersusin.ruta.ui.theme.JetBrainsMono
import com.omersusin.ruta.ui.theme.RutaCoral
import com.omersusin.ruta.ui.theme.RutaHairline
import com.omersusin.ruta.ui.theme.RutaInk
import com.omersusin.ruta.ui.theme.RutaMuted
import com.omersusin.ruta.ui.theme.RutaPaper
import com.omersusin.ruta.ui.theme.RutaRadii
import com.omersusin.ruta.ui.theme.RutaSheet
import com.omersusin.ruta.ui.theme.RutaTheme
import com.omersusin.ruta.ui.theme.RutaThemeTokens
import com.omersusin.ruta.ui.theme.RutaType
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.min
import kotlinx.coroutines.launch
import org.maplibre.android.geometry.LatLng

/**
 * Walks shorter than this are false starts from auto-record or a pocket
 * tap, not trips. One policy constant, applied by the archive only; the
 * stored workout is never deleted.
 */
private const val MIN_ARCHIVE_METERS = 100.0

private fun fmtDateTime(millis: Long): String =
    DateTimeFormatter.ofPattern("d MMMM EEEE · HH:mm", Locale.forLanguageTag("tr-TR"))
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
        .replaceFirstChar { it.uppercase() }

private fun fmtTime(millis: Long): String =
    DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("tr-TR"))
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

private fun fmtDistance(
    meters: Double,
    useKm: Boolean,
    locale: Locale = Locale.getDefault(),
): String = if (useKm) {
    String.format(locale, "%.1f km", meters / 1000.0)
} else {
    String.format(locale, "%.1f mi", meters / 1609.344)
}

private fun fmtDurationClock(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

private data class HistoryStyles(
    val label: TextStyle,
    val small: TextStyle,
    val body: TextStyle,
    val name: TextStyle,
    val meta: TextStyle,
    val steps: TextStyle,
    val total: TextStyle,
    val cell: TextStyle,
)

@Composable
private fun rememberHistoryStyles(): HistoryStyles {
    val fontScale = LocalDensity.current.fontScale
    fun capped(base: Float, max: Float) = (min(base * fontScale, max) / fontScale).sp
    return remember(fontScale) {
        HistoryStyles(
            label = RutaType.label.copy(
                fontSize = capped(11f, 14f),
                lineHeight = capped(14f, 18f),
            ),
            small = RutaType.small.copy(
                fontSize = capped(13f, 17f),
                lineHeight = capped(18f, 23f),
            ),
            body = RutaType.body.copy(
                fontSize = capped(15f, 19.5f),
                lineHeight = capped(22f, 28f),
            ),
            name = RutaType.body.copy(
                fontSize = capped(14.5f, 19f),
                lineHeight = capped(19f, 25f),
                fontWeight = FontWeight.SemiBold,
            ),
            meta = RutaType.small.copy(
                fontSize = capped(11f, 14.5f),
                lineHeight = capped(15f, 20f),
            ),
            steps = RutaType.data.copy(
                fontSize = capped(13f, 17f),
                lineHeight = capped(16f, 21f),
            ),
            total = RutaType.data.copy(
                fontSize = capped(26f, 34f),
                lineHeight = capped(28f, 36f),
                letterSpacing = (-1).sp,
            ),
            cell = RutaType.label.copy(
                fontSize = capped(10f, 13f),
                lineHeight = capped(12f, 16f),
                letterSpacing = 0.sp,
            ),
        )
    }
}

/**
 * History, the archive. Month summary, step density calendar, then walks
 * grouped by day. The nav is shared chrome outside this page.
 */
@Composable
fun HistoryContent(
    month: YearMonth,
    stepsByDay: Map<Long, Long>,
    workouts: List<WorkoutEntity>,
    routePoints: List<RoutePointEntity> = emptyList(),
    goalSteps: Int,
    todayEpochDay: Long,
    useKm: Boolean,
    onPrevMonthClick: () -> Unit,
    onNextMonthClick: () -> Unit,
    onOpenMapClick: () -> Unit,
    onWorkoutClick: (Long) -> Unit,
    onStartWalkClick: () -> Unit,
    modifier: Modifier = Modifier,
    navBar: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val tokens = RutaThemeTokens.extended
    val locale = LocalConfiguration.current.locales[0]
    val numberFormat = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val decimalFormat = remember(locale) {
        NumberFormat.getInstance(locale).apply {
            minimumFractionDigits = 1
            maximumFractionDigits = 1
        }
    }
    val styles = rememberHistoryStyles()
    val today = remember(todayEpochDay) { LocalDate.ofEpochDay(todayEpochDay) }
    val currentMonth = remember(today) { YearMonth.from(today) }
    val stacked = LocalDensity.current.fontScale >= 1.7f

    val monthWorkouts = remember(workouts, month) {
        workouts
            .filter { workout ->
                val date = Instant.ofEpochMilli(workout.startedAtMillis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                YearMonth.from(date) == month && workout.distanceMeters >= MIN_ARCHIVE_METERS
            }
            .sortedByDescending { it.startedAtMillis }
    }
    val summary = remember(month, stepsByDay, monthWorkouts, goalSteps, todayEpochDay) {
        summarizeHistoryMonth(
            month = month,
            stepsByDay = stepsByDay,
            workoutMeters = monthWorkouts.map { it.distanceMeters },
            goalSteps = goalSteps,
            todayEpochDay = todayEpochDay,
        )
    }
    val groups = remember(monthWorkouts) {
        monthWorkouts
            .groupBy {
                Instant.ofEpochMilli(it.startedAtMillis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
            }
            .toSortedMap(compareByDescending { it })
    }
    val routePointsByWorkout = remember(monthWorkouts, routePoints) {
        val monthIds = monthWorkouts.mapTo(HashSet()) { it.id }
        routePoints
            .asSequence()
            .filter { it.workoutId in monthIds }
            .groupBy { it.workoutId }
            .mapValues { (_, points) ->
                GeoMath.simplified(points, 20.0)
                    .map { LatLng(it.latitude, it.longitude) }
            }
    }
    val monthLabel = remember(month, locale) {
        month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)).uppercase(locale)
    }
    val unit = if (useKm) "km" else "mi"
    val totalText = decimalFormat.format(
        if (useKm) summary.totalMeters / 1000.0 else summary.totalMeters / 1609.344,
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(bottom = 24.dp),
        ) {
        if (stacked) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
                Text(
                    text = stringResource(R.string.nav_history),
                    style = RutaType.title,
                    color = colors.onBackground,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    MonthNav(
                        monthLabel = monthLabel,
                        canGoNext = month < currentMonth,
                        onPrevClick = onPrevMonthClick,
                        onNextClick = onNextMonthClick,
                        styles = styles,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.nav_history),
                    style = RutaType.title,
                    color = colors.onBackground,
                    modifier = Modifier.weight(1f),
                )
                MonthNav(
                    monthLabel = monthLabel,
                    canGoNext = month < currentMonth,
                    onPrevClick = onPrevMonthClick,
                    onNextClick = onNextMonthClick,
                    styles = styles,
                )
            }
        }

        MonthSummaryRow(
            summary = summary,
            totalText = totalText,
            unit = unit,
            numberFormat = numberFormat,
            onOpenMapClick = onOpenMapClick,
            styles = styles,
        )

        DensityCalendar(
            month = month,
            stepsByDay = stepsByDay,
            goalSteps = goalSteps,
            todayEpochDay = todayEpochDay,
            numberFormat = numberFormat,
            locale = locale,
            styles = styles,
        )

        Spacer(Modifier.height(20.dp))
        if (groups.isEmpty()) {
            EmptyMonth(onStartWalkClick = onStartWalkClick, styles = styles)
        } else {
            groups.forEach { (date, dayWorkouts) ->
                DayGroup(
                    date = date,
                    workouts = dayWorkouts,
                    routePointsByWorkout = routePointsByWorkout,
                    today = today,
                    useKm = useKm,
                    locale = locale,
                    numberFormat = numberFormat,
                    onWorkoutClick = onWorkoutClick,
                    styles = styles,
                )
            }
        }
        }
        navBar?.invoke()
    }
}

@Composable
private fun MonthNav(
    monthLabel: String,
    canGoNext: Boolean,
    onPrevClick: () -> Unit,
    onNextClick: () -> Unit,
    styles: HistoryStyles,
) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        MonthChevron(
            key = RutaIconKey.Back,
            description = stringResource(R.string.history_prev_month),
            enabled = true,
            onClick = onPrevClick,
        )
        Text(
            text = monthLabel,
            style = styles.label,
            color = colors.onBackground,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        MonthChevron(
            key = RutaIconKey.Next,
            description = stringResource(R.string.history_next_month),
            enabled = canGoNext,
            onClick = onNextClick,
        )
    }
}

@Composable
private fun MonthChevron(
    key: RutaIconKey,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = rememberRutaHaptics()
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button) {
                haptics(RutaHaptic.Light)
                onClick()
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        RutaIcon(
            key = key,
            contentDescription = null,
            size = 18.dp,
            tint = if (enabled) {
                colors.onBackground
            } else {
                colors.onSurfaceVariant.copy(alpha = 0.35f)
            },
        )
    }
}

@Composable
private fun MonthSummaryRow(
    summary: HistoryMonthSummary,
    totalText: String,
    unit: String,
    numberFormat: NumberFormat,
    onOpenMapClick: () -> Unit,
    styles: HistoryStyles,
) {
    val colors = MaterialTheme.colorScheme
    val tokens = RutaThemeTokens.extended
    val locale = LocalConfiguration.current.locales[0]
    val walksLabel = stringResource(R.string.history_summary_walks).uppercase(locale)
    val goalLabel = stringResource(R.string.home_goal).uppercase(locale)
    val goalValue = stringResource(
        R.string.history_goal_days,
        summary.goalDays,
        summary.elapsedDays,
    )
    val stacked = LocalDensity.current.fontScale >= 1.7f

    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.onBackground))
        if (stacked) {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DistanceTotal(totalText = totalText, unit = unit, styles = styles)
                    Spacer(Modifier.weight(1f))
                    MapButton(onClick = onOpenMapClick)
                }
                Spacer(Modifier.height(10.dp))
                Row {
                    SummaryStat(
                        label = walksLabel,
                        value = numberFormat.format(summary.walkCount.toLong()),
                        startRule = true,
                        styles = styles,
                    )
                    SummaryStat(
                        label = goalLabel,
                        value = goalValue,
                        startRule = true,
                        styles = styles,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DistanceTotal(totalText = totalText, unit = unit, styles = styles)
                Spacer(Modifier.width(18.dp))
                SummaryStat(
                    label = walksLabel,
                    value = numberFormat.format(summary.walkCount.toLong()),
                    startRule = true,
                    styles = styles,
                )
                Spacer(Modifier.width(14.dp))
                SummaryStat(
                    label = goalLabel,
                    value = goalValue,
                    startRule = true,
                    styles = styles,
                )
                Spacer(Modifier.weight(1f))
                MapButton(onClick = onOpenMapClick)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.line))
    }
}

@Composable
private fun DistanceTotal(totalText: String, unit: String, styles: HistoryStyles) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.Bottom) {
        Text(text = totalText, style = styles.total, color = colors.onBackground)
        Spacer(Modifier.width(3.dp))
        Text(
            text = unit,
            style = styles.small,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 3.dp),
        )
    }
}

@Composable
private fun SummaryStat(
    label: String,
    value: String,
    startRule: Boolean,
    styles: HistoryStyles,
) {
    val colors = MaterialTheme.colorScheme
    Row {
        if (startRule) {
            Box(
                Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(colors.outline),
            )
            Spacer(Modifier.width(14.dp))
        }
        Column {
            Text(text = label, style = styles.label, color = colors.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(text = value, style = styles.steps, color = colors.onBackground)
        }
    }
}

@Composable
private fun MapButton(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(RutaRadii.sm)
    val description = stringResource(R.string.history_open_map)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(shape)
            .border(1.dp, colors.onBackground, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        RutaIcon(
            key = RutaIconKey.Map,
            contentDescription = null,
            size = 20.dp,
            tint = colors.onBackground,
        )
    }
}

@Composable
private fun DensityCalendar(
    month: YearMonth,
    stepsByDay: Map<Long, Long>,
    goalSteps: Int,
    todayEpochDay: Long,
    numberFormat: NumberFormat,
    locale: Locale,
    styles: HistoryStyles,
) {
    val colors = MaterialTheme.colorScheme
    val tokens = RutaThemeTokens.extended
    val first = month.atDay(1)
    val leading = first.dayOfWeek.value - 1
    val length = month.lengthOfMonth()
    val weeks = (leading + length + 6) / 7
    val dayFormat = remember(locale) { DateTimeFormatter.ofPattern("d MMMM", locale) }
    val weekdays = remember(locale) {
        DayOfWeek.values().map { it.getDisplayName(JavaTextStyle.NARROW, locale) }
    }
    val densityLabel = stringResource(R.string.history_density).uppercase(locale)

    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().padding(bottom = 5.dp)) {
            weekdays.forEach { day ->
                Text(
                    text = day.uppercase(locale),
                    style = styles.cell,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        repeat(weeks) { week ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                repeat(7) { slot ->
                    val day = week * 7 + slot - leading + 1
                    if (day in 1..length) {
                        val date = month.atDay(day)
                        CalendarCell(
                            date = date,
                            steps = stepsByDay[date.toEpochDay()] ?: 0L,
                            goalSteps = goalSteps,
                            todayEpochDay = todayEpochDay,
                            numberFormat = numberFormat,
                            dayFormat = dayFormat,
                            styles = styles,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = densityLabel, style = styles.label, color = colors.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            LegendSwatches(styles = styles)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.line))
    }
}

@Composable
private fun CalendarCell(
    date: LocalDate,
    steps: Long,
    goalSteps: Int,
    todayEpochDay: Long,
    numberFormat: NumberFormat,
    dayFormat: DateTimeFormatter,
    styles: HistoryStyles,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val tokens = RutaThemeTokens.extended
    val epochDay = date.toEpochDay()
    val level = stepHeat(steps, goalSteps)
    val future = epochDay > todayEpochDay
    val isToday = epochDay == todayEpochDay
    val fill = when (level) {
        StepHeat.Goal -> colors.onBackground
        StepHeat.Mid -> colors.onBackground.copy(alpha = 0.24f)
        StepHeat.Low -> colors.onBackground.copy(alpha = 0.10f)
        StepHeat.None -> Color.Transparent
    }
    val textColor = when {
        level == StepHeat.Goal -> colors.background
        future -> colors.onSurfaceVariant.copy(alpha = 0.45f)
        else -> colors.onBackground
    }
    val shape = RoundedCornerShape(RutaRadii.xs)
    val description = stringResource(
        R.string.history_calendar_day,
        dayFormat.format(date),
        numberFormat.format(steps),
    )
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(fill)
            .drawBehind {
                val hairline = 1.dp.toPx()
                val radius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                if (future) {
                    drawRoundRect(
                        color = tokens.line.copy(alpha = 0.55f),
                        topLeft = Offset(hairline / 2f, hairline / 2f),
                        size = Size(size.width - hairline, size.height - hairline),
                        cornerRadius = radius,
                        style = Stroke(
                            width = hairline,
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(3.dp.toPx(), 2.dp.toPx()),
                            ),
                        ),
                    )
                } else if (level != StepHeat.Goal) {
                    drawRoundRect(
                        color = tokens.line,
                        topLeft = Offset(hairline / 2f, hairline / 2f),
                        size = Size(size.width - hairline, size.height - hairline),
                        cornerRadius = radius,
                        style = Stroke(width = hairline),
                    )
                }
                if (isToday) {
                    val inset = 1.dp.toPx()
                    drawRoundRect(
                        color = tokens.coral,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = radius,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }
            .semantics { contentDescription = description }
            .padding(start = 5.dp, top = 4.dp),
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = styles.cell,
            color = textColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun LegendSwatches(styles: HistoryStyles) {
    val colors = MaterialTheme.colorScheme
    val tokens = RutaThemeTokens.extended
    val fills = listOf(
        Color.Transparent,
        colors.onBackground.copy(alpha = 0.10f),
        colors.onBackground.copy(alpha = 0.24f),
        colors.onBackground,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        fills.forEach { fill ->
            Box(
                Modifier
                    .size(9.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(fill)
                    .border(1.dp, tokens.line, RoundedCornerShape(2.dp)),
            )
        }
    }
}

@Composable
private fun DayGroup(
    date: LocalDate,
    workouts: List<WorkoutEntity>,
    routePointsByWorkout: Map<Long, List<LatLng>>,
    today: LocalDate,
    useKm: Boolean,
    locale: Locale,
    numberFormat: NumberFormat,
    onWorkoutClick: (Long) -> Unit,
    styles: HistoryStyles,
) {
    val colors = MaterialTheme.colorScheme
    val tokens = RutaThemeTokens.extended
    val isToday = date == today
    val label = when {
        isToday -> stringResource(R.string.home_today)
        date == today.minusDays(1) -> stringResource(R.string.history_yesterday)
        else -> date.dayOfWeek.getDisplayName(JavaTextStyle.FULL, locale)
    }.uppercase(locale)
    val dateText = remember(date, locale) {
        date.format(DateTimeFormatter.ofPattern("d MMMM", locale)).uppercase(locale)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = 24.dp),
    ) {
        Box(
            Modifier
                .width(2.dp)
                .fillMaxHeight()
                .background(if (isToday) tokens.coral else Color.Transparent),
        )
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 36.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = label, style = styles.label, color = colors.onBackground)
                Spacer(Modifier.weight(1f))
                Text(text = dateText, style = styles.label, color = colors.onSurfaceVariant)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.line))
            workouts.forEach { workout ->
                WalkRow(
                    workout = workout,
                    routePoints = routePointsByWorkout[workout.id].orEmpty(),
                    useKm = useKm,
                    locale = locale,
                    numberFormat = numberFormat,
                    onClick = { onWorkoutClick(workout.id) },
                    styles = styles,
                )
                Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.line))
            }
        }
    }
}

@Composable
private fun WalkRow(
    workout: WorkoutEntity,
    routePoints: List<LatLng>,
    useKm: Boolean,
    locale: Locale,
    numberFormat: NumberFormat,
    onClick: () -> Unit,
    styles: HistoryStyles,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = rememberRutaHaptics()
    val fontScale = LocalDensity.current.fontScale
    val timeText = remember(workout.startedAtMillis, locale) {
        DateTimeFormatter.ofPattern("HH:mm", locale)
            .format(Instant.ofEpochMilli(workout.startedAtMillis).atZone(ZoneId.systemDefault()))
    }
    val durationMin = (workout.durationSeconds / 60).coerceAtLeast(1)
    val durationText = stringResource(R.string.history_duration_min, durationMin)
    val metaText = "${fmtDistance(workout.distanceMeters, useKm, locale)} · $durationText"
    val title = workout.title?.takeIf { it.isNotBlank() }
        ?: stringResource(autoTitleRes(workout))
    val stepLabel = stringResource(R.string.home_steps_unit).uppercase(locale)
    val thumbSize = if (fontScale >= 1.6f) 40.dp else 44.dp
    val rowMeta = "$timeText · $metaText"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .clickable(role = Role.Button) {
                haptics(RutaHaptic.Light)
                onClick()
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RouteThumbnail(points = routePoints, dimension = thumbSize)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = styles.name,
                color = colors.onBackground,
                maxLines = if (fontScale >= 1.6f) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = rowMeta,
                style = styles.meta,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = numberFormat.format(workout.steps),
                style = styles.steps,
                color = colors.onBackground,
                maxLines = 1,
            )
            Text(
                text = stepLabel,
                style = styles.label.copy(letterSpacing = 0.sp),
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(4.dp))
        RutaIcon(
            key = RutaIconKey.Next,
            contentDescription = null,
            size = 14.dp,
            tint = colors.onSurfaceVariant,
        )
    }
}

/**
 * A real route, drawn small. The archive shows what the walk actually
 * looked like, so a row can be recognised without opening it. Walks
 * without a GPS fix fall back to the mode icon, never to a fake map.
 */
@Composable
private fun RouteThumbnail(points: List<LatLng>, dimension: Dp) {
    val colors = MaterialTheme.colorScheme
    val tokens = RutaThemeTokens.extended
    val shape = RoundedCornerShape(RutaRadii.xs)
    Box(
        modifier = Modifier
            .size(dimension)
            .clip(shape)
            .background(tokens.paper)
            .border(1.dp, tokens.line, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (points.size >= 2) {
            Canvas(Modifier.fillMaxSize().padding(5.dp)) {
                val minLat = points.minOf { it.latitude }
                val maxLat = points.maxOf { it.latitude }
                val minLon = points.minOf { it.longitude }
                val maxLon = points.maxOf { it.longitude }
                val latSpan = (maxLat - minLat).coerceAtLeast(1e-5)
                val lonSpan = (maxLon - minLon).coerceAtLeast(1e-5)
                val span = maxOf(latSpan, lonSpan)
                val contentWidth = (lonSpan / span * size.width).toFloat()
                val contentHeight = (latSpan / span * size.height).toFloat()
                val offsetX = (size.width - contentWidth) / 2f
                val offsetY = (size.height - contentHeight) / 2f
                fun x(lon: Double) =
                    offsetX + ((lon - minLon) / lonSpan * contentWidth).toFloat()
                fun y(lat: Double) =
                    offsetY + ((maxLat - lat) / latSpan * contentHeight).toFloat()
                val first = points.first()
                val last = points.last()
                val path = Path().apply {
                    moveTo(x(first.longitude), y(first.latitude))
                    for (index in 1 until points.size) {
                        lineTo(x(points[index].longitude), y(points[index].latitude))
                    }
                }
                drawPath(
                    path = path,
                    color = tokens.coral,
                    style = Stroke(
                        width = 1.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
                drawCircle(
                    color = tokens.coral,
                    radius = 2.2.dp.toPx(),
                    center = Offset(x(first.longitude), y(first.latitude)),
                )
                drawCircle(
                    color = colors.onBackground,
                    radius = 2.dp.toPx(),
                    center = Offset(x(last.longitude), y(last.latitude)),
                )
            }
        } else {
            RutaIcon(
                key = RutaIconKey.Footsteps,
                contentDescription = null,
                size = 18.dp,
                tint = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyMonth(
    onStartWalkClick: () -> Unit,
    styles: HistoryStyles,
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.onBackground))
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.history_empty_title),
            style = RutaType.heading,
            color = colors.onBackground,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.history_empty_body),
            style = styles.body,
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(18.dp))
        RutaButton(
            text = stringResource(R.string.home_start_walk),
            onClick = onStartWalkClick,
            variant = RutaButtonVariant.Ink,
            fillWidth = false,
            leading = {
                RutaIcon(
                    key = RutaIconKey.Play,
                    contentDescription = null,
                    size = 18.dp,
                    tint = colors.background,
                )
            },
        )
    }
}

/** Saved title first, then a localized auto title by mode or start hour. */
private fun autoTitleRes(workout: WorkoutEntity): Int = when (workout.mode) {
    "dog" -> R.string.finish_title_dog
    "indoor" -> R.string.finish_title_indoor
    "wheelchair" -> R.string.finish_title_wheelchair
    else -> {
        val hour = Instant.ofEpochMilli(workout.startedAtMillis)
            .atZone(ZoneId.systemDefault())
            .hour
        when (hour) {
            in 5..10 -> R.string.finish_title_morning
            in 11..16 -> R.string.finish_title_noon
            in 17..21 -> R.string.finish_title_evening
            else -> R.string.finish_title_night
        }
    }
}


/**
 * Full-screen cumulative map ("Haritan"): every walk drawn on one map.
 * Reached from the bottom-nav Harita item (and mirrored as a card in
 * History). Back returns to home via MainActivity's BackHandler.
 */
@Composable
fun CumulativeMapContent(
    allRouteSegments: List<List<LatLng>>,
    exploredCells: Int,
    newCellsThisMonth: Int,
    cumulativeKm: Double,
    useKm: Boolean,
    onBackClick: () -> Unit,
) {
    val numberFormat = NumberFormat.getInstance(Locale.forLanguageTag("tr-TR"))
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RutaPaper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 20.dp),
    ) {
        HistoryHeader(title = "Haritan", onBackClick = onBackClick)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "${numberFormat.format(exploredCells.toLong())} alan keşfettin" +
                if (newCellsThisMonth > 0) {
                    " · bu ay ${numberFormat.format(newCellsThisMonth.toLong())} yeni"
                } else {
                    ""
                } +
                " · toplam ${fmtDistance(cumulativeKm * 1000.0, useKm)}",
            fontSize = 13.sp,
            color = RutaMuted,
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (allRouteSegments.isEmpty()) {
            Text(
                text = "Henüz çizilmiş bir yürüyüş yok. İlk turunu atınca haritan burada dolmaya başlar.",
                fontSize = 13.sp,
                color = RutaMuted,
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                RutaMap(
                    nowPoint = null,
                    routeSegments = allRouteSegments,
                    fitBoundsPoints = allRouteSegments.flatten(),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
fun WorkoutDetailContent(
    workout: WorkoutEntity,
    routePoints: List<LatLng>,
    breakMarkers: List<BreakMarkerEntity>,
    manualMarkers: List<BreakMarkerEntity>,
    weightKg: Float,
    useKm: Boolean,
    onNoteSave: (Long, String?) -> Unit,
    onBackClick: () -> Unit,
    onExportGpxClick: () -> Unit = {},
    onExportKmlClick: () -> Unit = {},
) {
    val numberFormat = NumberFormat.getInstance(Locale.forLanguageTag("tr-TR"))
    var expandedMarkerId by remember { mutableStateOf<Long?>(null) }

    // Route replay (P4 hero moment): the line draws itself point by
    // point with the now-dot at its head; pausable and cancelable.
    val replayScope = rememberCoroutineScope()
    val replayContext = LocalContext.current
    val reducedMotion = remember(replayContext) {
        Settings.Global.getFloat(
            replayContext.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
    val replayAnim = remember { Animatable(0f) }
    var replayActive by remember { mutableStateOf(false) }
    var replayPlaying by remember { mutableStateOf(false) }
    val replayDurationMillis = if (reducedMotion) {
        1
    } else {
        (routePoints.size * 40).coerceIn(3_000, 10_000)
    }
    LaunchedEffect(replayPlaying) {
        if (replayPlaying) {
            val remaining = ((1f - replayAnim.value) * replayDurationMillis)
                .toInt().coerceAtLeast(1)
            replayAnim.animateTo(1f, tween(remaining))
            replayPlaying = false
        }
    }
    val shownFraction = if (replayActive) replayAnim.value else 1f
    val shownCount = if (routePoints.isEmpty()) {
        0
    } else {
        (routePoints.size * shownFraction).toInt()
            .coerceIn(minOf(2, routePoints.size), routePoints.size)
    }
    val shownPoints = if (replayActive && routePoints.isNotEmpty()) {
        routePoints.take(shownCount)
    } else {
        routePoints
    }
    val shownSet = shownPoints.toSet()
    val paceSecondsPerKm = if (workout.distanceMeters >= 100.0 && workout.durationSeconds > 0) {
        workout.durationSeconds / (workout.distanceMeters / 1000.0)
    } else {
        null
    }
    val kcal = CalorieEstimator.estimateWalkKcal(
        distanceMeters = workout.distanceMeters,
        weightKg = weightKg,
        paceSecondsPerKm = paceSecondsPerKm,
        temperatureC = workout.temperatureC,
        humidityPercent = workout.humidityPercent,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RutaPaper)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 36.dp),
    ) {
        HistoryHeader(title = "Yürüyüş detayı", onBackClick = onBackClick)

        Spacer(modifier = Modifier.height(20.dp))
        val dateLine: @Composable () -> Unit = {
            Text(
                text = fmtDateTime(workout.startedAtMillis),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = RutaInk,
            )
        }
        // The KML button used to fill the row, starving the date down to one
        // character per line. The date now owns its own line at every font
        // scale and the share actions sit under it, so the header cannot
        // collapse again.
        Column(modifier = Modifier.fillMaxWidth()) {
            dateLine()
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailShareButton(
                    label = "GPX paylaş",
                    container = RutaInk,
                    content = Color.White,
                    onClick = onExportGpxClick,
                )
                DetailShareButton(
                    label = "KML paylaş",
                    container = Color.Transparent,
                    content = RutaInk,
                    outlined = true,
                    onClick = onExportKmlClick,
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(24.dp)),
        ) {
            RutaMap(
                nowPoint = if (replayActive) shownPoints.lastOrNull() else null,
                routePoints = shownPoints,
                breakPoints = breakMarkers
                    .map { LatLng(it.latitude, it.longitude) }
                    .filter { !replayActive || it in shownSet },
                markerPoints = manualMarkers
                    .map { LatLng(it.latitude, it.longitude) }
                    .filter { !replayActive || it in shownSet },
                fitBoundsPoints = routePoints,
                followLocation = false,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (routePoints.size >= 2) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .height(44.dp)
                        .clickable {
                            if (!replayActive) {
                                replayActive = true
                                replayPlaying = true
                            } else if (replayAnim.value >= 1f) {
                                replayScope.launch { replayAnim.snapTo(0f) }
                                replayPlaying = true
                            } else {
                                replayPlaying = !replayPlaying
                            }
                        },
                    shape = RoundedCornerShape(50.dp),
                    color = RutaInk,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = when {
                                !replayActive -> "Yürüyüşü yeniden oynat"
                                replayPlaying -> "Duraklat"
                                replayAnim.value >= 1f -> "Baştan oynat"
                                else -> "Devam et"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
                if (replayActive) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "%${(shownFraction * 100).toInt()}",
                        fontSize = 13.sp,
                        fontFamily = JetBrainsMono,
                        color = RutaMuted,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Bitir",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RutaCoral,
                        modifier = Modifier
                            .clickable {
                                replayPlaying = false
                                replayActive = false
                                replayScope.launch { replayAnim.snapTo(0f) }
                            }
                            .padding(8.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Surface(shape = RoundedCornerShape(20.dp), color = RutaSheet, shadowElevation = 2.dp) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                DetailRow("Mesafe", fmtDistance(workout.distanceMeters, useKm))
                DetailRow("Hareket süresi", fmtDurationClock(workout.durationSeconds))
                if (workout.totalDurationSeconds > workout.durationSeconds) {
                    DetailRow("Toplam süre", fmtDurationClock(workout.totalDurationSeconds))
                }
                DetailRow("Adım", numberFormat.format(workout.steps))
                DetailRow(
                    "Ortalama tempo",
                    paceSecondsPerKm?.let { pace ->
                        val shown = if (useKm) pace else pace * 1.609344
                        val minutes = shown.toInt() / 60
                        val seconds = (shown.toInt() % 60).toString().padStart(2, '0')
                        "$minutes'$seconds\"${if (useKm) "" else "/mi"}"
                    } ?: "—",
                )
                DetailRow("$kcal kcal (tahmin)", "", last = true)
            }
        }

        if (breakMarkers.isNotEmpty()) {
            Spacer(modifier = Modifier.height(20.dp))
            Text("Molalar", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RutaInk)
            Spacer(modifier = Modifier.height(10.dp))
            Surface(shape = RoundedCornerShape(20.dp), color = RutaSheet, shadowElevation = 2.dp) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    breakMarkers.forEachIndexed { index, marker ->
                        val minutes = marker.endedAtMillis?.let {
                            ((it - marker.startedAtMillis) / 60_000L).toString() + " dk"
                        } ?: "sürüyor"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE9A13B)),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Mola · ${fmtTime(marker.startedAtMillis)}",
                                fontSize = 13.sp,
                                color = RutaInk,
                                modifier = Modifier.weight(1f),
                            )
                            Text(text = minutes, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RutaInk)
                        }
                        if (index < breakMarkers.lastIndex) HorizontalDivider(color = RutaHairline)
                    }
                }
            }
        }

        if (manualMarkers.isNotEmpty()) {
            Spacer(modifier = Modifier.height(20.dp))
            Text("İşaretlerim", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RutaInk)
            Spacer(modifier = Modifier.height(10.dp))
            manualMarkers.forEach { marker ->
                key(marker.id) {
                    MarkerRow(
                        marker = marker,
                        fromStartMinutes = ((marker.startedAtMillis - workout.startedAtMillis) / 60_000L)
                            .coerceAtLeast(0L),
                        expanded = expandedMarkerId == marker.id,
                        onToggle = {
                            expandedMarkerId = if (expandedMarkerId == marker.id) null else marker.id
                        },
                        onNoteSave = { note -> onNoteSave(marker.id, note) },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun MarkerRow(
    marker: BreakMarkerEntity,
    expanded: Boolean,
    onToggle: () -> Unit,
    onNoteSave: (String?) -> Unit,
    fromStartMinutes: Long = 0L,
) {
    var draft by remember(marker.id, marker.note) { mutableStateOf(marker.note ?: "") }
    val photo = remember(marker.photoPath) {
        marker.photoPath?.let { decodeSampledBitmap(it) }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (photo != null) {
                        Image(
                            bitmap = photo.asImageBitmap(),
                            contentDescription = "Fotoğraflı işaret",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF7C3AED)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("◎", fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = fmtTime(marker.startedAtMillis) +
                            if (fromStartMinutes > 0) " · +$fromStartMinutes dk" else "",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RutaInk,
                    )
                    Text(
                        text = marker.note?.takeIf { it.isNotBlank() }
                            ?: if (marker.photoPath != null) "Fotoğraflı işaret" else "İşaret",
                        fontSize = 12.sp,
                        color = RutaMuted,
                        maxLines = 2,
                    )
                }
                Text(if (expanded) "⌄" else "›", fontSize = 20.sp, color = RutaMuted)
            }
            if (expanded) {
                if (photo != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Image(
                        bitmap = photo.asImageBitmap(),
                        contentDescription = "Marker fotoğrafı",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Notun") },
                    placeholder = { Text("Burada ne gördün, nasıl hissettin?") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.clickable {
                        onNoteSave(draft.ifBlank { null })
                    },
                    shape = RoundedCornerShape(50.dp),
                    color = RutaInk,
                ) {
                    Text(
                        text = "Notu kaydet",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, last: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
    ) {
        Text(label, fontSize = 14.sp, color = RutaMuted, modifier = Modifier.weight(1f))
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RutaInk)
    }
    if (!last) HorizontalDivider(color = RutaHairline)
}

@Composable
private fun HistoryHeader(title: String, onBackClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RutaCircleButton(onClick = onBackClick) {
            BackChevronIcon(modifier = Modifier.size(22.dp), color = RutaInk)
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(title, fontSize = 27.sp, fontWeight = FontWeight.Bold, color = RutaInk)
    }
}

@Composable
private fun BackChevronIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.width / 24f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val chevron = Path().apply {
            moveTo(o(14f, 5f).x, o(14f, 5f).y)
            lineTo(o(7f, 12f).x, o(7f, 12f).y)
            lineTo(o(14f, 19f).x, o(14f, 19f).y)
        }
        drawPath(
            chevron,
            color = color,
            style = Stroke(width = 2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/** Downsampled decode so a full-res photo can't blow up the detail screen. */
private fun decodeSampledBitmap(path: String, reqSize: Int = 640): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= reqSize && bounds.outHeight / (sample * 2) >= reqSize) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeFile(path, options)
}

@Preview(showBackground = true)
@Composable
private fun HistoryContentPreview() {
    RutaTheme {
        val today = LocalDate.now()
        val month = YearMonth.from(today)
        val steps = (1..today.dayOfMonth).associate { day ->
            month.atDay(day).toEpochDay() to (7_200L + day * 90L)
        }
        HistoryContent(
            month = month,
            stepsByDay = steps,
            workouts = listOf(
                WorkoutEntity(
                    id = 1,
                    startedAtMillis = System.currentTimeMillis() - 3_600_000L,
                    endedAtMillis = System.currentTimeMillis(),
                    distanceMeters = 4200.0,
                    durationSeconds = 2880L,
                    totalDurationSeconds = 3100L,
                    steps = 5680L,
                ),
            ),
            goalSteps = 10_000,
            todayEpochDay = today.toEpochDay(),
            useKm = true,
            onPrevMonthClick = {},
            onNextMonthClick = {},
            onOpenMapClick = {},
            onWorkoutClick = {},
            onStartWalkClick = {},
        )
    }
}

/** Round share action in the detail header. Height stays a 48dp target. */
@Composable
private fun DetailShareButton(
    label: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    outlined: Boolean = false,
) {
    val shape = RoundedCornerShape(50.dp)
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = container,
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (outlined) {
                        Modifier.border(1.2.dp, RutaInk.copy(alpha = 0.4f), shape)
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 16.dp, vertical = 13.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = content,
                maxLines = 1,
            )
        }
    }
}
