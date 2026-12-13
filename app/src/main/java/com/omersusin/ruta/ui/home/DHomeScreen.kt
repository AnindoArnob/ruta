package com.omersusin.ruta.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omersusin.ruta.StepProgress
import com.omersusin.ruta.ui.theme.RutaCoral
import com.omersusin.ruta.ui.theme.RutaHairline
import com.omersusin.ruta.ui.theme.RutaInk
import com.omersusin.ruta.ui.theme.RutaMuted
import com.omersusin.ruta.ui.theme.RutaPaceSlow
import com.omersusin.ruta.ui.theme.RutaTheme
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import org.maplibre.android.geometry.LatLng

private val StartPillAccent = Color(0xFFC8F04A)
private val ProgressTrack = Color(0xFFE7E7E0)

/**
 * Locked design D home ("Map Today"): full-bleed map, floating
 * date+weather and settings controls, floating start pill, bottom sheet
 * with today's real steps and the week dots. See DESIGN.md in repo root.
 *
 * TODO(weather): the temperature in the pill is sample data (9°) until a
 * weather source lands; it must disappear silently when unavailable.
 * TODO(streak): the sheet's streak label arrives with streak rules.
 */
@Composable
fun DHomeContent(
    stepsToday: Long,
    weekSteps: Map<Long, Long>,
    mondayEpochDay: Long,
    todayEpochDay: Long,
    nowPoint: LatLng?,
    onSettingsClick: () -> Unit,
    onStartWalkClick: () -> Unit,
    goalSteps: Int = 10_000,
) {
    val numberFormat = NumberFormat.getInstance(Locale("tr", "TR"))
    val fraction = StepProgress.fraction(stepsToday.toInt(), goalSteps)
    val remaining = (goalSteps - stepsToday).coerceAtLeast(0L)
    // TODO(distance): replace the 0,74 m stride estimate with profile-based
    // stride once height/stride settings exist.
    val estimatedKm = stepsToday * 0.74 / 1000.0
    val dateText = DateTimeFormatter.ofPattern("d MMMM EEEE", Locale("tr", "TR"))
        .format(LocalDate.now())

    Box(modifier = Modifier.fillMaxSize()) {
        RutaMap(nowPoint = nowPoint, modifier = Modifier.fillMaxSize())

        // Date + weather pill (top-left, floats on the map).
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 20.dp, top = 36.dp),
            shape = RoundedCornerShape(50.dp),
            color = Color.White,
            shadowElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WeatherSunIcon()
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$dateText · 9°",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RutaInk,
                )
            }
        }

        // Settings button (top-right, sliders/"Tune" glyph like the mockup).
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 20.dp, top = 36.dp)
                .size(36.dp)
                .clickable(onClick = onSettingsClick),
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 2.dp,
        ) {
            Icon(
                imageVector = Icons.Filled.Tune,
                contentDescription = "Ayarlar",
                modifier = Modifier.padding(9.dp),
                tint = RutaInk,
            )
        }

        // Start-walk pill floats on the map, above the sheet (bottom-right).
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 336.dp)
                .clickable(onClick = onStartWalkClick),
            shape = RoundedCornerShape(50.dp),
            color = RutaInk,
            shadowElevation = 4.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = StartPillAccent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Yürüyüşe başla",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // Bottom sheet.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(320.dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color.White),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 10.dp)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(50.dp))
                        .background(Color(0xFFDDDDD6)),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "BUGÜNKÜ ADIM",
                        fontSize = 8.sp,
                        letterSpacing = 1.2.sp,
                        color = RutaMuted,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "HEDEF ${numberFormat.format(goalSteps.toLong())}",
                        fontSize = 8.sp,
                        letterSpacing = 1.2.sp,
                        color = RutaMuted,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = numberFormat.format(stepsToday),
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = RutaInk,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "adım",
                        fontSize = 13.sp,
                        color = RutaMuted,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${numberFormat.format(remaining)} kaldı",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RutaInk,
                        )
                        Text(
                            text = "hedefin %${(fraction * 100).toInt()}'ü",
                            fontSize = 10.sp,
                            color = RutaMuted,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50.dp))
                        .background(ProgressTrack),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(RutaCoral),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    // TODO(stats): duration and kcal join this line once the
                    // service stores active time; distance stays an estimate.
                    text = "≈ ${String.format(Locale("tr", "TR"), "%.1f", estimatedKm)} km tahminî mesafe",
                    fontSize = 12.sp,
                    color = Color(0xFF3A4149),
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = RutaHairline)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "BU HAFTA",
                    fontSize = 8.sp,
                    letterSpacing = 1.2.sp,
                    color = RutaMuted,
                )
                Spacer(modifier = Modifier.height(8.dp))
                WeekDots(
                    weekSteps = weekSteps,
                    mondayEpochDay = mondayEpochDay,
                    todayEpochDay = todayEpochDay,
                    goalSteps = goalSteps,
                )
                Spacer(modifier = Modifier.weight(1f))
                HorizontalDivider(color = RutaHairline)
                BottomNav(onSettingsClick = onSettingsClick)
            }
        }
    }
}

@Composable
private fun WeekDots(
    weekSteps: Map<Long, Long>,
    mondayEpochDay: Long,
    todayEpochDay: Long,
    goalSteps: Int,
) {
    val letters = listOf("P", "S", "Ç", "P", "C", "C", "P")
    Row(modifier = Modifier.fillMaxWidth()) {
        letters.forEachIndexed { index, letter ->
            val epochDay = mondayEpochDay + index
            val isToday = epochDay == todayEpochDay
            val dayFraction = StepProgress.fraction(
                (weekSteps[epochDay] ?: 0L).toInt(),
                goalSteps,
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            if (isToday) RutaCoral
                            else RutaInk.copy(alpha = 0.16f + 0.5f * dayFraction),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isToday) {
                        Text(
                            text = "${(dayFraction * 100).toInt()}",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = letter,
                    fontSize = 9.sp,
                    fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isToday) RutaCoral else RutaMuted,
                )
            }
        }
    }
}

@Composable
private fun BottomNav(onSettingsClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        NavItem(Icons.Filled.Home, "Bugün", active = true, onClick = {})
        NavItem(Icons.Filled.History, "Geçmiş", active = false, onClick = {})
        NavItem(Icons.Filled.Map, "Harita", active = false, onClick = {})
        NavItem(Icons.Filled.Tune, "Ayarlar", active = false, onClick = onSettingsClick)
    }
}

@Composable
private fun NavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val tint = if (active) RutaCoral else RutaMuted
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        if (active) {
            Box(
                modifier = Modifier
                    .size(width = 5.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(RutaCoral),
            )
            Spacer(modifier = Modifier.height(3.dp))
        }
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = tint,
        )
    }
}

@Composable
private fun WeatherSunIcon() {
    Canvas(modifier = Modifier.size(16.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val dotRadius = size.minDimension * 0.2f
        val rayInner = size.minDimension * 0.32f
        val rayOuter = size.minDimension * 0.46f
        for (i in 0 until 8) {
            val angle = (i * 45.0) * (Math.PI / 180.0)
            drawLine(
                color = RutaPaceSlow,
                start = Offset(
                    center.x + (rayInner * cos(angle)).toFloat(),
                    center.y + (rayInner * sin(angle)).toFloat(),
                ),
                end = Offset(
                    center.x + (rayOuter * cos(angle)).toFloat(),
                    center.y + (rayOuter * sin(angle)).toFloat(),
                ),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round,
            )
        }
        drawCircle(color = RutaPaceSlow, radius = dotRadius, center = center)
    }
}

@Preview(showBackground = true)
@Composable
private fun DHomeContentPreview() {
    RutaTheme {
        val today = LocalDate.now()
        val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
        DHomeContent(
            stepsToday = 8412L,
            weekSteps = mapOf(
                monday.toEpochDay() to 5200L,
                monday.plusDays(1).toEpochDay() to 6800L,
                monday.plusDays(2).toEpochDay() to 4500L,
                monday.plusDays(3).toEpochDay() to 8400L,
                monday.plusDays(4).toEpochDay() to 6100L,
                today.toEpochDay() to 8412L,
            ),
            mondayEpochDay = monday.toEpochDay(),
            todayEpochDay = today.toEpochDay(),
            nowPoint = null,
            onSettingsClick = {},
            onStartWalkClick = {},
        )
    }
}
