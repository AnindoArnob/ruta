package com.omersusin.ruta.ui.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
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
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.omersusin.ruta.MainActivity
import com.omersusin.ruta.R
import com.omersusin.ruta.RutaApp
import com.omersusin.ruta.StepProgress
import com.omersusin.ruta.data.StreakCalculator
import com.omersusin.ruta.ui.theme.RutaCoral
import com.omersusin.ruta.ui.theme.RutaInk
import com.omersusin.ruta.ui.theme.RutaMuted
import com.omersusin.ruta.ui.theme.RutaSurface
import com.omersusin.ruta.ui.theme.RutaSurface2
import java.text.NumberFormat
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Home-screen widgets (P1-C + RE adoption pack): today's EXACT step
 * count (users hate rounded "3k") in three styles sharing one loader:
 * [RutaWidget] (count + percent + remaining + streak on wide sizes +
 * progress bar), [RutaRingWidget] (progress ring bitmap), and
 * [RutaPlainWidget] (minimal number, also offered on the lock screen
 * via widgetCategory keyguard in its provider metadata).
 * Brand colors are hardcoded ColorProviders on purpose: Glance runs
 * outside the Compose MaterialTheme, so tokens are carried as values.
 * Updates: system period (30 min) + explicit calls from StepService
 * (throttled) and MainActivity on open.
 *
 * Root-cause note (device finding, 2026-12-15): the widgets did not
 * appear in the system picker at all because the appwidget-provider
 * XML had no android:initialLayout. The system discards providers
 * without it (dumpsys showed min 0x0, initialLayout #0). Every
 * provider XML now declares its placeholder layout.
 */
internal data class RutaWidgetData(
    val steps: Long,
    val goalSteps: Int,
    val streakDays: Int,
)

internal suspend fun loadRutaWidgetData(context: Context): RutaWidgetData {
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
    return RutaWidgetData(steps, goal, streak)
}

private fun widgetNumberFormat(context: Context): NumberFormat =
    NumberFormat.getIntegerInstance(context.resources.configuration.locales[0])

class RutaWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(DpSize(110.dp, 56.dp), DpSize(180.dp, 110.dp)),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = withContext(Dispatchers.IO) { loadRutaWidgetData(context) }
        provideContent {
            WidgetContent(data, context)
        }
    }

    @Composable
    private fun WidgetContent(data: RutaWidgetData, context: Context) {
        val numberFormat = widgetNumberFormat(context)
        val fraction = StepProgress.fraction(data.steps.toInt(), data.goalSteps)
        val remaining = (data.goalSteps - data.steps).coerceAtLeast(0L)
        val contentWidth = LocalSize.current.width
        val wide = contentWidth >= 170.dp
        val track = RutaSurface2
        val barInnerWidth = ((contentWidth - 32.dp) * fraction.coerceIn(0.02f, 1f))
            .coerceAtLeast(6.dp)

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(RutaSurface))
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
                            context.getString(R.string.widget_today_streak, data.streakDays)
                        } else {
                            context.getString(R.string.widget_today)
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
                    text = context.getString(
                        R.string.widget_remaining,
                        (fraction * 100).toInt(),
                        numberFormat.format(remaining),
                    ),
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

/** Ring style: real progress arc drawn to a bitmap per update. */
class RutaRingWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = withContext(Dispatchers.IO) { loadRutaWidgetData(context) }
        provideContent {
            RingContent(data, context)
        }
    }

    @Composable
    private fun RingContent(data: RutaWidgetData, context: Context) {
        val numberFormat = widgetNumberFormat(context)
        val fraction = StepProgress.fraction(data.steps.toInt(), data.goalSteps)
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(RutaSurface))
                .clickable(actionStartActivity<MainActivity>()),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(createRingBitmap(fraction)),
                contentDescription = null,
                modifier = GlanceModifier.size(104.dp),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = numberFormat.format(data.steps),
                    style = TextStyle(
                        color = ColorProvider(RutaInk),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = context.getString(
                        R.string.widget_steps_percent,
                        numberFormat.format(data.steps),
                        (fraction * 100).toInt(),
                    ),
                    style = TextStyle(
                        color = ColorProvider(RutaMuted),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
        }
    }

    private fun createRingBitmap(fraction: Float): Bitmap {
        val sizePx = 240
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val strokeWidth = 20f
        val inset = strokeWidth / 2f + 2f
        val bounds = RectF(inset, inset, sizePx - inset, sizePx - inset)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            color = RutaSurface2.toArgb()
        }
        canvas.drawArc(bounds, 0f, 360f, false, trackPaint)
        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped > 0f) {
            val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                this.strokeWidth = strokeWidth
                strokeCap = Paint.Cap.ROUND
                color = RutaCoral.toArgb()
            }
            canvas.drawArc(bounds, -90f, 360f * clamped, false, progressPaint)
        }
        return bitmap
    }
}

/** Plain style: number only, also offered on the lock screen. */
class RutaPlainWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = withContext(Dispatchers.IO) { loadRutaWidgetData(context) }
        provideContent {
            PlainContent(data, context)
        }
    }

    @Composable
    private fun PlainContent(data: RutaWidgetData, context: Context) {
        val numberFormat = widgetNumberFormat(context)
        val fraction = StepProgress.fraction(data.steps.toInt(), data.goalSteps)
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(RutaSurface))
                .clickable(actionStartActivity<MainActivity>()),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = numberFormat.format(data.steps),
                    style = TextStyle(
                        color = ColorProvider(RutaInk),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = context.getString(
                        R.string.widget_steps_percent,
                        numberFormat.format(data.steps),
                        (fraction * 100).toInt(),
                    ),
                    style = TextStyle(
                        color = ColorProvider(RutaMuted),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

/** Receiver registered in the manifest. */
class RutaWidgetReceiver : androidx.glance.appwidget.GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RutaWidget()
}

/** Ring style receiver. */
class RutaRingWidgetReceiver : androidx.glance.appwidget.GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RutaRingWidget()
}

/** Plain style receiver. */
class RutaPlainWidgetReceiver : androidx.glance.appwidget.GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RutaPlainWidget()
}

/** Single entry point for explicit widget refreshes (all styles). */
object RutaWidgetUpdater {
    suspend fun updateAll(context: Context) {
        runCatching {
            val appContext = context.applicationContext
            val manager = androidx.glance.appwidget.GlanceAppWidgetManager(appContext)
            listOf(
                RutaWidget() to RutaWidget::class.java,
                RutaRingWidget() to RutaRingWidget::class.java,
                RutaPlainWidget() to RutaPlainWidget::class.java,
            ).forEach { (widget, widgetClass) ->
                manager.getGlanceIds(widgetClass).forEach { glanceId ->
                    widget.update(appContext, glanceId)
                }
            }
        }
    }
}
