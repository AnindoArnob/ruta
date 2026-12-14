package com.omersusin.ruta.ui.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.omersusin.ruta.MainActivity
import com.omersusin.ruta.RutaApp
import com.omersusin.ruta.StepProgress
import com.omersusin.ruta.data.StreakCalculator
import com.omersusin.ruta.ui.theme.RutaCoral
import com.omersusin.ruta.ui.theme.RutaInk
import com.omersusin.ruta.ui.theme.RutaMuted
import com.omersusin.ruta.ui.theme.RutaSheet
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Home-screen widget (P1-C): today's EXACT step count (users hate
 * rounded "3k"), % of goal, remaining steps, streak on wide sizes.
 * Brand colors are hardcoded ColorProviders on purpose: Glance runs
 * outside the Compose MaterialTheme, so tokens are carried as values.
 * Updates: system period (30 min) + explicit calls from StepService
 * (throttled) and MainActivity on open.
 */
class RutaWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(DpSize(110.dp, 56.dp), DpSize(180.dp, 110.dp)),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = withContext(Dispatchers.IO) { loadWidgetData(context) }
        provideContent {
            WidgetContent(data)
        }
    }

    private data class WidgetData(
        val steps: Long,
        val goalSteps: Int,
        val streakDays: Int,
    )

    private suspend fun loadWidgetData(context: Context): WidgetData {
        val container = (context.applicationContext as RutaApp).container
        val settings = runCatching { container.settingsRepository.settings.first() }.getOrNull()
        val goal = settings?.goalSteps ?: 10_000
        val days = runCatching { container.stepRepository.getAllDaysOnce() }.getOrDefault(emptyList())
        val today = LocalDate.now().toEpochDay()
        val steps = days.firstOrNull { it.epochDay == today }?.steps ?: 0L
        val restDays = if (settings != null &&
            settings.restEndEpochDay >= settings.restStartEpochDay &&
            settings.restEndEpochDay > 0L
        ) {
            (settings.restStartEpochDay..settings.restEndEpochDay).toSet()
        } else {
            emptySet()
        }
        val streak = StreakCalculator.currentStreak(
            stepsByDay = days.associate { it.epochDay to it.steps },
            todayEpochDay = today,
            goalSteps = goal,
            restDays = restDays,
        )
        return WidgetData(steps, goal, streak)
    }

    @Composable
    private fun WidgetContent(data: WidgetData) {
        val numberFormat = NumberFormat.getInstance(Locale.forLanguageTag("tr-TR"))
        val fraction = StepProgress.fraction(data.steps.toInt(), data.goalSteps)
        val remaining = (data.goalSteps - data.steps).coerceAtLeast(0L)
        val contentWidth = LocalSize.current.width
        val wide = contentWidth >= 170.dp
        val track = Color(0xFFEFE9DB)
        val barInnerWidth = ((contentWidth - 32.dp) * fraction.coerceIn(0.02f, 1f))
            .coerceAtLeast(6.dp)

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(RutaSheet))
                .clickable(actionStartActivity<MainActivity>()),
            contentAlignment = Alignment.TopStart,
        ) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = GlanceModifier
                            .height(7.dp)
                            .width(10.dp)
                            .background(ColorProvider(RutaCoral)),
                    ) {}
                    Spacer(modifier = GlanceModifier.padding(horizontal = 4.dp))
                    Text(
                        text = if (data.streakDays > 0) {
                            "BUGÜN · ${data.streakDays} GÜN SERİ"
                        } else {
                            "BUGÜN"
                        },
                        style = TextStyle(
                            color = ColorProvider(RutaMuted),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                }
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = numberFormat.format(data.steps),
                    style = TextStyle(
                        color = ColorProvider(RutaInk),
                        fontSize = if (wide) 30.sp else 24.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = "%${(fraction * 100).toInt()} · " +
                        "${numberFormat.format(remaining)} kaldı",
                    style = TextStyle(
                        color = ColorProvider(RutaMuted),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
                if (wide) {
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .background(ColorProvider(track)),
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .width(barInnerWidth)
                                .height(6.dp)
                                .background(ColorProvider(RutaCoral)),
                        ) {}
                    }
                }
            }
        }
    }
}

/** Receiver registered in the manifest. */
class RutaWidgetReceiver : androidx.glance.appwidget.GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RutaWidget()
}

/** Single entry point for explicit widget refreshes. */
object RutaWidgetUpdater {
    suspend fun updateAll(context: Context) {
        runCatching {
            val appContext = context.applicationContext
            val manager = androidx.glance.appwidget.GlanceAppWidgetManager(appContext)
            val widget = RutaWidget()
            manager.getGlanceIds(RutaWidget::class.java).forEach { glanceId ->
                widget.update(appContext, glanceId)
            }
        }
    }
}
