package com.omersusin.ruta.ui.workout

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omersusin.ruta.R
import com.omersusin.ruta.data.DistanceUnits
import com.omersusin.ruta.ui.components.RutaButton
import com.omersusin.ruta.ui.components.RutaButtonVariant
import com.omersusin.ruta.ui.components.RutaHaptic
import com.omersusin.ruta.ui.components.RutaIcon
import com.omersusin.ruta.ui.components.RutaIconKey
import com.omersusin.ruta.ui.components.rememberRutaHaptics
import com.omersusin.ruta.ui.home.MapAttributionChip
import com.omersusin.ruta.ui.home.MapScaleChip
import com.omersusin.ruta.ui.home.RutaMap
import com.omersusin.ruta.ui.theme.JetBrainsMono
import com.omersusin.ruta.ui.theme.RutaMotion
import com.omersusin.ruta.ui.theme.RutaRadii
import com.omersusin.ruta.ui.theme.RutaThemeTokens
import com.omersusin.ruta.ui.theme.RutaType
import com.omersusin.ruta.ui.theme.rememberReducedMotion
import org.maplibre.android.geometry.LatLng
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.min
import kotlin.math.roundToInt

/** Everything the finish sheet needs, captured once when the walk ends. */
data class FinishSummary(
    val workoutId: Long,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val steps: Long,
    val distanceMeters: Double,
    val movingSeconds: Long,
    val totalSeconds: Long,
    val splitsSeconds: List<Long>,
    val routePoints: List<LatLng>,
    val title: String?,
    val note: String?,
    val mode: String,
)

/**
 * Finish, the receipt. The map keeps the walked route and a stamp proves
 * the save; below it the walk gets a name, four numbers, its splits and a
 * note. The only ink button is Done. No coral action lives here, the route
 * is the coral fact of the screen.
 */
@Composable
fun FinishContent(
    summary: FinishSummary,
    useKm: Boolean,
    onClose: () -> Unit,
    onDone: () -> Unit,
    onTitleSave: (String?) -> Unit,
    onNoteSave: (String?) -> Unit,
    onAddPhoto: () -> Unit,
    onShare: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tokens = RutaThemeTokens.extended
    val haptics = rememberRutaHaptics()
    val locale = LocalConfiguration.current.locales[0]
    val reduced = rememberReducedMotion()
    val fontScale = LocalDensity.current.fontScale
    val dataScale = fontScale.coerceAtMost(1.35f)
    val labelScale = min(11f * fontScale, 14f) / fontScale

    fun dataSize(base: Float): TextUnit = (base * dataScale / fontScale).sp
    fun capped(base: Float, max: Float): TextUnit = (min(base * fontScale, max) / fontScale).sp

    val decimalFormat = remember(locale) {
        NumberFormat.getInstance(locale).apply {
            minimumFractionDigits = 1
            maximumFractionDigits = 1
        }
    }
    val integerFormat = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val dateFormat = remember(locale) { DateTimeFormatter.ofPattern("d MMMM EEEE", locale) }
    val timeFormat = remember(locale) { DateTimeFormatter.ofPattern("HH:mm", locale) }

    val labelStyle = RutaType.label.copy(
        fontSize = labelScale.sp,
        lineHeight = (labelScale + 3f).sp,
    )
    val dataStyle = RutaType.data.copy(
        fontSize = dataSize(18f),
        lineHeight = dataSize(21f),
    )
    val titleStyle = RutaType.title.copy(
        fontSize = capped(28f, 40f),
        lineHeight = capped(32f, 44f),
    )
    val smallMonotext = RutaType.small.copy(
        fontFamily = JetBrainsMono,
        fontSize = capped(10.5f, 13f),
        lineHeight = capped(15f, 18f),
    )

    val distanceValue = if (useKm) {
        DistanceUnits.metersToKm(summary.distanceMeters)
    } else {
        DistanceUnits.metersToMiles(summary.distanceMeters)
    }
    val unit = if (useKm) "km" else "mi"
    val paceSeconds = if (distanceValue > 0.05 && summary.movingSeconds > 0) {
        summary.movingSeconds / distanceValue
    } else {
        0.0
    }
    val start = Instant.ofEpochMilli(summary.startedAtMillis).atZone(ZoneId.systemDefault())
    val end = Instant.ofEpochMilli(summary.endedAtMillis).atZone(ZoneId.systemDefault())
    val modeLabel = stringResource(
        when (summary.mode) {
            "dog" -> R.string.mode_dog
            "indoor" -> R.string.mode_indoor
            "wheelchair" -> R.string.mode_wheelchair
            else -> R.string.mode_walk
        },
    )

    val defaultTitle = when (summary.mode) {
        "dog" -> stringResource(R.string.finish_title_dog)
        "indoor" -> stringResource(R.string.finish_title_indoor)
        "wheelchair" -> stringResource(R.string.finish_title_wheelchair)
        else -> when (start.hour) {
            in 5..10 -> stringResource(R.string.finish_title_morning)
            in 11..16 -> stringResource(R.string.finish_title_noon)
            in 17..21 -> stringResource(R.string.finish_title_evening)
            else -> stringResource(R.string.finish_title_night)
        }
    }
    var title by remember(summary.workoutId, summary.title) {
        mutableStateOf(summary.title?.takeIf { it.isNotBlank() } ?: defaultTitle)
    }
    var note by remember(summary.workoutId, summary.note) {
        mutableStateOf(summary.note?.takeIf { it.isNotBlank() })
    }
    var titleDialogOpen by remember { mutableStateOf(false) }
    var noteDialogOpen by remember { mutableStateOf(false) }

    val fullKms = summary.splitsSeconds.size
    val shownSplits = summary.splitsSeconds.takeLast(4)
    val splitStart = fullKms - shownSplits.size
    val remainderMeters = summary.distanceMeters - fullKms * 1000.0
    val remainderSeconds = summary.totalSeconds - summary.splitsSeconds.sum()
    val remainderDistance = if (useKm) remainderMeters / 1000.0 else remainderMeters / 1609.344
    val showRemainder = remainderMeters >= 50.0 && remainderSeconds > 0

    val mapHeight = if (fontScale >= 1.5f) 260.dp else 292.dp

    Column(modifier = Modifier.fillMaxSize().background(tokens.paper)) {
        Box(modifier = Modifier.fillMaxWidth().height(mapHeight)) {
            RutaMap(
                nowPoint = summary.routePoints.lastOrNull(),
                routePoints = summary.routePoints,
                fitBoundsPoints = summary.routePoints,
                followLocation = false,
                modifier = Modifier.fillMaxSize(),
            )

            Stamp(
                time = timeFormat.format(end),
                reduced = reduced,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 16.dp, top = 15.dp),
            )

            val closeLabel = stringResource(R.string.finish_close)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(end = 16.dp, top = 14.dp)
                    .size(44.dp)
                    .clip(RoundedCornerShape(RutaRadii.sm))
                    .background(tokens.paper)
                    .border(1.dp, tokens.ink, RoundedCornerShape(RutaRadii.sm))
                    .semantics { contentDescription = closeLabel }
                    .clickable(role = Role.Button) {
                        haptics(RutaHaptic.Light)
                        onClose()
                    },
                contentAlignment = Alignment.Center,
            ) {
                RutaIcon(
                    key = RutaIconKey.X,
                    contentDescription = null,
                    size = 19.dp,
                    tint = tokens.ink,
                )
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

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(tokens.paper),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, top = 13.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = dateFormat.format(start).uppercase(locale),
                        style = labelStyle,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = modeLabel.uppercase(locale),
                        style = labelStyle,
                        color = colors.onBackground,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clickable(role = Role.Button) {
                            haptics(RutaHaptic.Light)
                            titleDialogOpen = true
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = titleStyle,
                        color = colors.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(2.dp))
                    RutaIcon(
                        key = RutaIconKey.Pencil,
                        contentDescription = stringResource(R.string.finish_edit_title),
                        size = 18.dp,
                        tint = colors.onSurfaceVariant,
                    )
                }
                Text(
                    text = "${timeFormat.format(start)} · ${timeFormat.format(end)}",
                    style = RutaType.small,
                    color = colors.onSurfaceVariant,
                )

                Grid2(
                    stepsText = integerFormat.format(summary.steps),
                    distanceText = decimalFormat.format(distanceValue),
                    distanceUnit = unit,
                    durationText = formatElapsed(summary.movingSeconds),
                    paceText = formatPace(paceSeconds),
                    labelStyle = labelStyle,
                    dataStyle = dataStyle,
                    ink = colors.onBackground,
                    muted = colors.onSurfaceVariant,
                    line = tokens.line,
                )

                if (shownSplits.isNotEmpty()) {
                    Spacer(Modifier.height(13.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.live_km_splits).uppercase(locale),
                            style = labelStyle,
                            color = colors.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.finish_per_km).uppercase(locale),
                            style = labelStyle,
                            color = colors.onBackground,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    val fast = shownSplits.minOrNull() ?: 0L
                    val slow = shownSplits.maxOrNull() ?: fast
                    shownSplits.forEachIndexed { index, seconds ->
                        val speed = if (slow == fast) {
                            1f
                        } else {
                            (slow - seconds).toFloat() / (slow - fast)
                        }
                        val fill = 0.34f + 0.66f * speed.coerceIn(0f, 1f)
                        val isFast = seconds == fast
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = (splitStart + index + 1).toString(),
                                style = labelStyle,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.width(18.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(tokens.line),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fill)
                                        .fillMaxHeight()
                                        .background(
                                            if (isFast) {
                                                tokens.paceFast
                                            } else {
                                                colors.onBackground.copy(alpha = 0.28f)
                                            },
                                        ),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = formatPace(seconds.toDouble()),
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Medium,
                                fontSize = dataSize(13f),
                                lineHeight = dataSize(16f),
                                color = if (isFast) tokens.paceFast else colors.onBackground,
                                maxLines = 1,
                            )
                        }
                    }
                    if (showRemainder) {
                        Spacer(Modifier.height(7.dp))
                        Text(
                            text = stringResource(
                                R.string.finish_remainder,
                                decimalFormat.format(remainderDistance),
                                if (useKm) "km" else "mi",
                                formatElapsed(remainderSeconds),
                            ),
                            style = smallMonotext,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.finish_note).uppercase(locale),
                    style = labelStyle,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (fontScale >= 1.5f) 108.dp else 150.dp)
                        .clip(RoundedCornerShape(RutaRadii.md))
                        .border(1.dp, tokens.muted, RoundedCornerShape(RutaRadii.md))
                        .clickable(role = Role.Button) {
                            haptics(RutaHaptic.Light)
                            noteDialogOpen = true
                        }
                        .padding(start = 13.dp, end = 4.dp, top = 13.dp, bottom = 4.dp),
                ) {
                    Text(
                        text = note?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.finish_note_placeholder),
                        style = RutaType.small,
                        color = if (note.isNullOrBlank()) {
                            colors.onSurfaceVariant
                        } else {
                            colors.onBackground
                        },
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Row(
                        modifier = Modifier.align(Alignment.BottomEnd),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val photoLabel = stringResource(R.string.finish_add_photo)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(RutaRadii.sm))
                                .semantics { contentDescription = photoLabel }
                                .clickable(role = Role.Button) {
                                    haptics(RutaHaptic.Light)
                                    onAddPhoto()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            RutaIcon(
                                key = RutaIconKey.Camera,
                                contentDescription = null,
                                size = 18.dp,
                                tint = colors.onSurfaceVariant,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(RutaRadii.sm))
                                .clickable(role = Role.Button) {
                                    haptics(RutaHaptic.Light)
                                    noteDialogOpen = true
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            RutaIcon(
                                key = RutaIconKey.Pencil,
                                contentDescription = null,
                                size = 18.dp,
                                tint = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val shareLabel = stringResource(R.string.finish_share)
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(RutaRadii.md))
                        .border(1.dp, tokens.ink, RoundedCornerShape(RutaRadii.md))
                        .semantics { contentDescription = shareLabel }
                        .clickable(role = Role.Button) {
                            haptics(RutaHaptic.Light)
                            onShare()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    RutaIcon(
                        key = RutaIconKey.Share,
                        contentDescription = null,
                        size = 21.dp,
                        tint = tokens.ink,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    RutaButton(
                        text = stringResource(R.string.finish_done),
                        onClick = {
                            haptics(RutaHaptic.Light)
                            onDone()
                        },
                        variant = RutaButtonVariant.Ink,
                    )
                }
            }
        }
    }

    if (titleDialogOpen) {
        TextDialog(
            title = stringResource(R.string.finish_title_dialog),
            initial = title,
            placeholder = defaultTitle,
            confirmLabel = stringResource(R.string.finish_save),
            singleLine = true,
            onDismiss = { titleDialogOpen = false },
            onConfirm = { value ->
                titleDialogOpen = false
                val clean = value.trim()
                title = clean.ifBlank { defaultTitle }
                haptics(RutaHaptic.Heavy)
                onTitleSave(clean.ifBlank { null })
            },
        )
    }

    if (noteDialogOpen) {
        TextDialog(
            title = stringResource(R.string.finish_note),
            initial = note.orEmpty(),
            placeholder = stringResource(R.string.finish_note_placeholder),
            confirmLabel = stringResource(R.string.finish_save),
            singleLine = false,
            onDismiss = { noteDialogOpen = false },
            onConfirm = { value ->
                noteDialogOpen = false
                val clean = value.trim()
                note = clean.ifBlank { null }
                haptics(RutaHaptic.Heavy)
                onNoteSave(clean.ifBlank { null })
            },
        )
    }
}

@Composable
private fun Stamp(
    time: String,
    reduced: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val tokens = RutaThemeTokens.extended
    val scale = remember { Animatable(if (reduced) 1f else 1.12f) }
    LaunchedEffect(Unit) {
        if (!reduced) {
            scale.animateTo(1f, tween(RutaMotion.StampMs, easing = RutaMotion.Ease))
        }
    }
    val fontScale = LocalDensity.current.fontScale
    val stampFont = (min(10f * fontScale, 13f) / fontScale).sp
    Row(
        modifier = modifier
            .graphicsLayer {
                rotationZ = -1.6f
                scaleX = scale.value
                scaleY = scale.value
            }
            .shadow(1.dp, RoundedCornerShape(4.dp))
            .clip(RoundedCornerShape(4.dp))
            .background(tokens.paper)
            .border(1.5.dp, tokens.ink, RoundedCornerShape(4.dp))
            .padding(start = 8.dp, end = 10.dp, top = 7.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RutaIcon(
            key = RutaIconKey.Check,
            contentDescription = null,
            size = 13.dp,
            tint = tokens.paceFast,
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = stringResource(R.string.finish_saved, time)
                .uppercase(LocalConfiguration.current.locales[0]),
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.SemiBold,
            fontSize = stampFont,
            lineHeight = stampFont,
            letterSpacing = 1.1.sp,
            color = colors.onBackground,
            maxLines = 1,
        )
    }
}

@Composable
private fun Grid2(
    stepsText: String,
    distanceText: String,
    distanceUnit: String,
    durationText: String,
    paceText: String,
    labelStyle: androidx.compose.ui.text.TextStyle,
    dataStyle: androidx.compose.ui.text.TextStyle,
    ink: Color,
    muted: Color,
    line: Color,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .drawBehind {
                val stroke = 1.dp.toPx()
                val middle = size.height / 2f
                drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), stroke)
                drawLine(line, Offset(0f, middle), Offset(size.width, middle), stroke)
                drawLine(
                    line,
                    Offset(0f, size.height - stroke / 2f),
                    Offset(size.width, size.height - stroke / 2f),
                    stroke,
                )
                drawLine(line, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), stroke)
            },
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            FinishCell(
                label = stringResource(R.string.finish_steps),
                value = stepsText,
                labelStyle = labelStyle,
                dataStyle = dataStyle,
                ink = ink,
                muted = muted,
                modifier = Modifier.weight(1f),
            )
            FinishCell(
                label = stringResource(R.string.finish_distance),
                value = distanceText,
                unit = distanceUnit,
                labelStyle = labelStyle,
                dataStyle = dataStyle,
                ink = ink,
                muted = muted,
                modifier = Modifier.weight(1f),
                startPadding = 16.dp,
            )
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            FinishCell(
                label = stringResource(R.string.finish_duration),
                value = durationText,
                labelStyle = labelStyle,
                dataStyle = dataStyle,
                ink = ink,
                muted = muted,
                modifier = Modifier.weight(1f),
            )
            FinishCell(
                label = stringResource(R.string.finish_pace),
                value = paceText,
                labelStyle = labelStyle,
                dataStyle = dataStyle,
                ink = ink,
                muted = muted,
                modifier = Modifier.weight(1f),
                startPadding = 16.dp,
            )
        }
    }
}

@Composable
private fun FinishCell(
    label: String,
    value: String,
    labelStyle: androidx.compose.ui.text.TextStyle,
    dataStyle: androidx.compose.ui.text.TextStyle,
    ink: Color,
    muted: Color,
    modifier: Modifier = Modifier,
    unit: String? = null,
    startPadding: androidx.compose.ui.unit.Dp = 0.dp,
) {
    val locale = LocalConfiguration.current.locales[0]
    Column(
        modifier = modifier.padding(
            start = startPadding,
            end = 8.dp,
            top = 8.dp,
            bottom = 9.dp,
        ),
    ) {
        Text(
            text = label.uppercase(locale),
            style = labelStyle,
            color = muted,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = dataStyle,
                color = ink,
                maxLines = 1,
            )
            if (unit != null) {
                Spacer(Modifier.width(3.dp))
                Text(
                    text = unit,
                    fontFamily = JetBrainsMono,
                    fontSize = dataStyle.fontSize * 0.62f,
                    lineHeight = dataStyle.lineHeight,
                    fontWeight = FontWeight.Medium,
                    color = muted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TextDialog(
    title: String,
    initial: String,
    placeholder: String,
    confirmLabel: String,
    singleLine: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tokens = RutaThemeTokens.extended
    var value by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(RutaRadii.dialog),
        containerColor = tokens.paper,
        titleContentColor = colors.onBackground,
        textContentColor = colors.onBackground,
        title = { Text(text = title, style = RutaType.heading) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = placeholder,
                        style = RutaType.small,
                        color = colors.onSurfaceVariant,
                    )
                },
                textStyle = RutaType.body,
                singleLine = singleLine,
                minLines = if (singleLine) 1 else 3,
                maxLines = if (singleLine) 1 else 6,
                shape = RoundedCornerShape(RutaRadii.sm),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.onBackground,
                    unfocusedTextColor = colors.onBackground,
                    focusedBorderColor = tokens.ink,
                    unfocusedBorderColor = tokens.line,
                    cursorColor = tokens.ink,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value) }) {
                Text(
                    text = confirmLabel,
                    color = colors.onBackground,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.common_cancel),
                    color = colors.onSurfaceVariant,
                )
            }
        },
    )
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
