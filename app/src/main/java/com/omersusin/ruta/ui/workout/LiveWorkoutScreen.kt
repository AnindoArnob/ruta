package com.omersusin.ruta.ui.workout

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omersusin.ruta.data.CalorieEstimator
import com.omersusin.ruta.service.LiveWorkoutState
import com.omersusin.ruta.service.NowPlayingListenerService
import com.omersusin.ruta.service.NowPlayingUiState
import com.omersusin.ruta.ui.home.RutaMap
import androidx.compose.material3.MaterialTheme
import com.omersusin.ruta.ui.components.Eyebrow
import com.omersusin.ruta.ui.components.RutaCircleButton
import com.omersusin.ruta.ui.theme.JetBrainsMono
import com.omersusin.ruta.ui.theme.RutaCoral
import com.omersusin.ruta.ui.theme.RutaFrost
import com.omersusin.ruta.ui.theme.RutaHairline
import com.omersusin.ruta.ui.theme.RutaInk
import com.omersusin.ruta.ui.theme.RutaMuted
import com.omersusin.ruta.ui.theme.RutaSheet
import com.omersusin.ruta.ui.theme.RutaTheme
import java.text.NumberFormat
import java.util.Locale
import org.maplibre.android.geometry.LatLng

/**
 * Live workout screen (design D, right mockup): full-screen map following
 * the user, floating stats panel, circular pause/resume, outlined finish.
 *
 * TODO(live-polish): pace-colored route segments (mockup legend) need
 * per-segment speed from stored point timestamps — the data is recorded,
 * the coloring is a later pass.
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
    val haptic = LocalHapticFeedback.current
    val numberFormat = NumberFormat.getInstance(Locale.forLanguageTag("tr-TR"))
    // Indoor mode: GPS distance is fiction indoors; stride×steps is honest.
    val effectiveDistanceMeters = if (state.mode == "indoor") {
        state.steps * strideMeters.toDouble()
    } else {
        state.distanceMeters
    }
    val distanceKm = effectiveDistanceMeters / 1000.0
    val displayDistance = if (useKm) distanceKm else effectiveDistanceMeters / 1609.344
    val effectiveSeconds = state.movingSeconds
    val paceSecondsPerKm = if (effectiveDistanceMeters >= 100.0 && effectiveSeconds > 0L) {
        effectiveSeconds / (effectiveDistanceMeters / 1000.0)
    } else {
        null
    }
    val paceText = paceSecondsPerKm?.let { pace ->
        formatPace(if (useKm) pace else pace * 1.609344)
    } ?: "—"
    val kcal = CalorieEstimator.estimateWalkKcal(
        distanceMeters = effectiveDistanceMeters,
        weightKg = weightKg,
        paceSecondsPerKm = paceSecondsPerKm,
        temperatureC = state.temperatureC,
        humidityPercent = state.humidityPercent,
    )
    var musicExpanded by remember { mutableStateOf(false) }
    var intervalOn by remember { mutableStateOf(false) }
    val intervalFastPhase = (state.movingSeconds % 360L) < 180L
    LaunchedEffect(intervalOn, intervalFastPhase) {
        if (intervalOn) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        RutaMap(
            nowPoint = nowPoint,
            routePoints = routePoints,
            breakPoints = breakPoints,
            markerPoints = markerPoints,
            followLocation = true,
            modifier = Modifier.fillMaxSize(),
        )

        // Top row: back | recording chip | music slot. When the music pill
        // expands the chip slides left (the weight spacer absorbs the growth
        // with animateContentSize) and the player sits beside it, same row.
        // Collapsed, the slot is just the album-cover circle (or the note
        // button that opens the music app when nothing is loaded). A paused
        // song keeps its session alive here — play resumes from the pill.
        val hasMusicSession = showNowPlaying &&
            (nowPlaying.isPlaying || nowPlaying.title.isNotBlank() || nowPlaying.artwork != null)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .animateContentSize(spring(dampingRatio = 0.7f, stiffness = 380f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RutaCircleButton(onClick = onBackClick, size = 44.dp) {
                BackChevronIcon(modifier = Modifier.size(20.dp), color = RutaInk)
            }
            Spacer(modifier = Modifier.weight(1f))

            // Recording chip: slides left as the music pill expands; while
            // expanded it sheds its label (dot + timer only) so both fit
            // one row without the pill running off the right edge.
            val chipCompact = musicExpanded && hasMusicSession
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = RutaFrost,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, RutaHairline),
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = if (chipCompact) 12.dp else 16.dp,
                        vertical = 12.dp,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (state.isPaused) RutaMuted else RutaCoral),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (!chipCompact) {
                        Text(
                            text = if (state.isPaused) {
                                "DURAKLATILDI"
                            } else {
                                when (state.mode) {
                                    "dog" -> "KÖPEK TURU"
                                    "indoor" -> "İÇ MEKÂN"
                                    "wheelchair" -> "TEKERLEKLİ SANDALYE"
                                    else -> "KAYIT"
                                }
                            },
                            fontSize = 9.sp,
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RutaInk,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = formatElapsed(state.movingSeconds),
                        fontSize = 12.sp,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Medium,
                        color = RutaInk,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Music slot.
            if (musicExpanded && hasMusicSession) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = RutaSheet,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, RutaHairline),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(RutaCoral)
                                .clickable { musicExpanded = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            val artwork = nowPlaying.artwork
                            if (artwork != null) {
                                Image(
                                    bitmap = artwork.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                MusicNoteIcon(color = Color.White, modifier = Modifier.padding(6.dp))
                            }
                        }
                        // No title column: cover + transports only (the
                        // original ask). Title text squeezed the row and
                        // pushed the next button off-screen.
                        Spacer(modifier = Modifier.width(6.dp))
                        TransportButton(onClick = { NowPlayingListenerService.skipToPrevious() }) {
                            SkipGlyph(previous = true, color = RutaInk)
                        }
                        TransportButton(
                            onClick = {
                                if (nowPlaying.isPlaying) {
                                    NowPlayingListenerService.pause()
                                } else {
                                    NowPlayingListenerService.play()
                                }
                            },
                        ) {
                            if (nowPlaying.isPlaying) {
                                PauseGlyph(color = RutaInk, modifier = Modifier.padding(7.dp))
                            } else {
                                PlayGlyph(color = RutaInk, modifier = Modifier.padding(7.dp))
                            }
                        }
                        TransportButton(onClick = { NowPlayingListenerService.skipToNext() }) {
                            SkipGlyph(previous = false, color = RutaInk)
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clickable {
                            if (hasMusicSession) musicExpanded = true else onMusicClick()
                        },
                    shape = CircleShape,
                    color = if (hasMusicSession && nowPlaying.artwork == null) RutaCoral else RutaFrost,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, RutaHairline),
                ) {
                    val artwork = if (hasMusicSession) nowPlaying.artwork else null
                    if (artwork != null) {
                        Image(
                            bitmap = artwork.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        MusicNoteIcon(
                            modifier = Modifier.padding(11.dp),
                            color = if (hasMusicSession) Color.White else RutaInk,
                        )
                    }
                }
            }
        }

        // Marker tools float on the map under the top row (secondary
        // controls off the panel, so pause/finish own the panel row).
        if (showMarkerControls) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(end = 20.dp, top = 66.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RutaCircleButton(onClick = onMarkerClick, size = 52.dp) {
                    PinGlyph(color = RutaInk)
                }
                RutaCircleButton(onClick = onCameraClick, size = 52.dp) {
                    CameraGlyph(color = RutaInk)
                }
            }
        }

        // Floating stats panel: hero distance, quiet supporting stats.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .shadow(16.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(RutaSheet)
                .padding(horizontal = 22.dp, vertical = 20.dp),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column {
                        Eyebrow("Mesafe")
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = String.format(
                                    Locale.forLanguageTag("tr-TR"),
                                    "%.2f",
                                    displayDistance,
                                ),
                                style = MaterialTheme.typography.displayMedium,
                                color = RutaInk,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (useKm) "km" else "mi",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = RutaMuted,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Eyebrow("Süre")
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatElapsed(state.movingSeconds),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = JetBrainsMono,
                            color = RutaInk,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = RutaHairline)
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Eyebrow("Tempo")
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${paceText}${if (useKm) "/km" else "/mi"}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = JetBrainsMono,
                            color = RutaInk,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(36.dp)
                            .background(RutaHairline),
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Eyebrow("Adım")
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = numberFormat.format(state.steps),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = JetBrainsMono,
                            color = RutaInk,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(36.dp)
                            .background(RutaHairline),
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Eyebrow("Kalori")
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "$kcal kcal",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = JetBrainsMono,
                            color = RutaInk,
                        )
                    }
                }
                if (state.totalSeconds > state.movingSeconds) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "toplam ${formatElapsed(state.totalSeconds)} (molalar dahil)",
                        fontSize = 11.sp,
                        color = RutaMuted,
                    )
                }
                if (splitsSeconds.isNotEmpty() && useKm) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        splitsSeconds.forEachIndexed { index, seconds ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                            ) {
                                Text(
                                    text = "${index + 1}. km · ${formatPace(seconds.toDouble())}",
                                    fontSize = 11.sp,
                                    fontFamily = JetBrainsMono,
                                    color = RutaInk,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
                // Interval walking toggle (Japanese 3dk hızlı / 3dk sakin):
                // phase follows moving time; a tick marks each switch.
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier
                            .height(34.dp)
                            .clickable { intervalOn = !intervalOn },
                        shape = RoundedCornerShape(50.dp),
                        color = if (intervalOn) RutaInk else Color.Transparent,
                    ) {
                        Box(
                            modifier = if (intervalOn) {
                                Modifier
                            } else {
                                Modifier.border(
                                    1.dp,
                                    RutaInk.copy(alpha = 0.35f),
                                    RoundedCornerShape(50.dp),
                                )
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (intervalOn) "Aralıklı açık" else "Aralıklı 3/3",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (intervalOn) Color.White else RutaInk,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 13.dp),
                            )
                        }
                    }
                    if (intervalOn) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (intervalFastPhase) "Hızlı tempo" else "Sakin tempo",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (intervalFastPhase) RutaCoral else RutaMuted,
                        )
                    }
                }
                if (state.isPaused) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Hareket edince kayıt otomatik devam eder",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RutaCoral,
                    )
                }
                if (calibrating) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Kalibrasyon: 100 m yürü (${state.distanceMeters.toInt()} m)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RutaCoral,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = RutaHairline)
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Pause/resume: one coral pill (glyph + label together).
                    // The old circle + free-floating label squeezed Bitir
                    // into wrapping (two weight() spacers competing).
                    Surface(
                        modifier = Modifier
                            .height(64.dp)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPauseResumeClick()
                            },
                        shape = RoundedCornerShape(50.dp),
                        color = RutaCoral,
                        shadowElevation = 8.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AnimatedContent(
                                    targetState = state.isPaused,
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    label = "pausePlayIcon",
                                ) { paused ->
                                    if (paused) {
                                        PlayGlyph(color = Color.White, iconSize = 28.dp)
                                    } else {
                                        PauseGlyph(color = Color.White, iconSize = 28.dp)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (state.isPaused) "Devam et" else "Duraklat",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onFinishClick()
                            },
                        shape = RoundedCornerShape(50.dp),
                        color = Color.Transparent,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(1.5.dp, RutaInk, RoundedCornerShape(50.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Bitir",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RutaInk,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatElapsed(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

private fun formatPace(secondsPerKm: Double): String {
    val minutes = secondsPerKm.toInt() / 60
    val seconds = (secondsPerKm.toInt() % 60).toString().padStart(2, '0')
    return "$minutes'$seconds\""
}

@Composable
private fun TransportButton(
    onClick: () -> Unit,
    glyph: @Composable () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        glyph()
    }
}

@Composable
private fun SkipGlyph(previous: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val s = size.width / 24f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val triangle = Path().apply {
            if (previous) {
                moveTo(o(17f, 6f).x, o(17f, 6f).y)
                lineTo(o(17f, 18f).x, o(17f, 18f).y)
                lineTo(o(8f, 12f).x, o(8f, 12f).y)
            } else {
                moveTo(o(7f, 6f).x, o(7f, 6f).y)
                lineTo(o(7f, 18f).x, o(7f, 18f).y)
                lineTo(o(16f, 12f).x, o(16f, 12f).y)
            }
            close()
        }
        drawPath(triangle, color = color)
        val barX = if (previous) 6.5f else 17.5f
        drawLine(
            color = color,
            start = o(barX, 6f),
            end = o(barX, 18f),
            strokeWidth = 2f * s,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun MusicNoteIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.width / 24f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        // Beam joining the two stems.
        val beam = Path().apply {
            moveTo(o(9f, 5f).x, o(9f, 5f).y)
            lineTo(o(17f, 3.2f).x, o(17f, 3.2f).y)
            lineTo(o(17f, 5.4f).x, o(17f, 5.4f).y)
            lineTo(o(9f, 7.2f).x, o(9f, 7.2f).y)
            close()
        }
        drawPath(beam, color = color)
        // Stems.
        drawLine(color, o(9f, 6f), o(9f, 17f), strokeWidth = 1.8f * s, cap = StrokeCap.Round)
        drawLine(color, o(17f, 4.2f), o(17f, 15f), strokeWidth = 1.8f * s, cap = StrokeCap.Round)
        // Note heads.
        drawOval(
            color = color,
            topLeft = Offset((4.8f) * s, (16.2f) * s),
            size = androidx.compose.ui.geometry.Size(4.6f * s, 3.6f * s),
        )
        drawOval(
            color = color,
            topLeft = Offset((12.8f) * s, (14.2f) * s),
            size = androidx.compose.ui.geometry.Size(4.6f * s, 3.6f * s),
        )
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

@Composable
private fun PauseGlyph(
    color: Color,
    modifier: Modifier = Modifier,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.width / 24f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val bar = Path().apply {
            moveTo(o(7f, 5f).x, o(7f, 5f).y)
            lineTo(o(10.5f, 5f).x, o(10.5f, 5f).y)
            lineTo(o(10.5f, 19f).x, o(10.5f, 19f).y)
            lineTo(o(7f, 19f).x, o(7f, 19f).y)
            close()
            moveTo(o(13.5f, 5f).x, o(13.5f, 5f).y)
            lineTo(o(17f, 5f).x, o(17f, 5f).y)
            lineTo(o(17f, 19f).x, o(17f, 19f).y)
            lineTo(o(13.5f, 19f).x, o(13.5f, 19f).y)
            close()
        }
        drawPath(bar, color = color)
    }
}

@Composable
private fun PlayGlyph(
    color: Color,
    modifier: Modifier = Modifier,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.width / 24f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val triangle = Path().apply {
            moveTo(o(8f, 5f).x, o(8f, 5f).y)
            lineTo(o(19f, 12f).x, o(19f, 12f).y)
            lineTo(o(8f, 19f).x, o(8f, 19f).y)
            close()
        }
        drawPath(triangle, color = color)
    }
}

@Composable
private fun PinGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(22.dp)) {
        val s = size.width / 24f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val pin = Path().apply {
            moveTo(o(12f, 3f).x, o(12f, 3f).y)
            cubicTo(o(7.2f, 3f).x, o(7.2f, 3f).y, o(5f, 6.6f).x, o(5f, 6.6f).y, o(5f, 10.2f).x, o(5f, 10.2f).y)
            cubicTo(o(5f, 15.5f).x, o(5f, 15.5f).y, o(12f, 21f).x, o(12f, 21f).y, o(12f, 21f).x, o(12f, 21f).y)
            cubicTo(o(12f, 21f).x, o(12f, 21f).y, o(19f, 15.5f).x, o(19f, 15.5f).y, o(19f, 10.2f).x, o(19f, 10.2f).y)
            cubicTo(o(19f, 6.6f).x, o(19f, 6.6f).y, o(16.8f, 3f).x, o(16.8f, 3f).y, o(12f, 3f).x, o(12f, 3f).y)
            close()
        }
        drawPath(
            pin,
            color = color,
            style = Stroke(width = 1.8f * s, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawCircle(color = color, radius = 2.2f * s, center = o(12f, 10f), style = Stroke(width = 1.8f * s))
    }
}

@Composable
private fun CameraGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(22.dp)) {
        val s = size.width / 24f
        val stroke = Stroke(width = 1.8f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(3f * s, 7.5f * s),
            size = androidx.compose.ui.geometry.Size(18f * s, 12f * s),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5f * s, 2.5f * s),
            style = stroke,
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(8f * s, 4.8f * s),
            size = androidx.compose.ui.geometry.Size(8f * s, 3f * s),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.2f * s, 1.2f * s),
            style = stroke,
        )
        drawCircle(
            color = color,
            radius = 3.2f * s,
            center = Offset(12f * s, 13.5f * s),
            style = stroke,
        )
        drawCircle(color = color, radius = 1f * s, center = Offset(18.4f * s, 9.8f * s))
    }
}

@Preview(showBackground = true)
@Composable
private fun LiveWorkoutContentPreview() {
    RutaTheme {
        LiveWorkoutContent(
            routePoints = listOf(
                LatLng(41.0082, 28.9784),
                LatLng(41.0120, 28.9850),
                LatLng(41.0180, 28.9900),
            ),
            nowPoint = LatLng(41.0180, 28.9900),
            state = LiveWorkoutState(
                workoutId = 1L,
                isRecording = true,
                distanceMeters = 4200.0,
                elapsedSeconds = 2892L,
                steps = 5680L,
            ),
            splitsSeconds = listOf(648L, 675L, 702L, 725L),
            onPauseResumeClick = {},
            onFinishClick = {},
            onBackClick = {},
        )
    }
}
