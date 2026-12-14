package com.omersusin.ruta.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omersusin.ruta.StepProgress
import com.omersusin.ruta.data.Achievements
import com.omersusin.ruta.data.Journeys
import com.omersusin.ruta.data.MonthlyChallenge
import com.omersusin.ruta.data.StatsSnapshot
import com.omersusin.ruta.ui.components.RutaCircleButton
import com.omersusin.ruta.ui.theme.RutaCoral
import com.omersusin.ruta.ui.theme.RutaHairline
import com.omersusin.ruta.ui.theme.RutaInk
import com.omersusin.ruta.ui.theme.RutaMuted
import com.omersusin.ruta.ui.theme.RutaPaper
import com.omersusin.ruta.ui.theme.RutaSheet
import com.omersusin.ruta.ui.theme.RutaTheme
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Stats: paged monthly heatmap (tap a day for detail), year bars,
 * last-7-days chart, personal records + distance equivalences and
 * the local badge shelf. Month paging via [monthOffset].
 */
@Composable
fun StatsContent(
    snapshot: StatsSnapshot?,
    monthSteps: Map<Long, Long>,
    weekSteps: Map<Long, Long>,
    mondayEpochDay: Long,
    goalSteps: Int,
    strideMeters: Float,
    useKm: Boolean = true,
    shareEnabled: Boolean,
    onShareClick: () -> Unit,
    onBackClick: () -> Unit,
    monthOffset: Int = 0,
    onMonthOffsetChange: (Int) -> Unit = {},
    prevMonthSteps: Map<Long, Long> = emptyMap(),
    yearSteps: Map<Long, Long> = emptyMap(),
    manualDays: Set<Long> = emptySet(),
    monthlyWalkInputs: List<MonthlyChallenge.WalkInput> = emptyList(),
    todayHourlySteps: Map<Int, Long> = emptyMap(),
    onCorrectSteps: (Long, Long) -> Unit = { _, _ -> },
    insights: List<com.omersusin.ruta.data.Insight> = emptyList(),
    onShareMonthClick: () -> Unit = {},
    aiText: String? = null,
    aiGenerating: Boolean = false,
    hasAiKey: Boolean = false,
    aiConsentGiven: Boolean = false,
    aiProviderName: String = "Groq",
    aiRetentionNote: String = "",
    onGenerateAiClick: () -> Unit = {},
    onAiConsent: () -> Unit = {},
    onOpenAiSettingsClick: () -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    val numberFormat = NumberFormat.getInstance(Locale.forLanguageTag("tr-TR"))
    fun fmtDistanceKm(km: Double): String =
        if (useKm) {
            String.format(Locale.forLanguageTag("tr-TR"), "%.1f km", km)
        } else {
            String.format(Locale.forLanguageTag("tr-TR"), "%.1f mi", km * 1000.0 / 1609.344)
        }
    val today = LocalDate.now()
    var selectedEpochDay by remember { mutableLongStateOf(today.toEpochDay()) }
    val month = YearMonth.from(today).plusMonths(monthOffset.toLong())
    val monthTitle = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("tr-TR")).format(month)
    // Keep the selected day inside the displayed month when paging.
    LaunchedEffect(month) {
        selectedEpochDay = if (monthOffset == 0) {
            today.toEpochDay()
        } else {
            month.atDay(1).toEpochDay()
        }
    }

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
        Row(verticalAlignment = Alignment.CenterVertically) {
            RutaCircleButton(onClick = onBackClick) {
                BackChevronIcon(modifier = Modifier.size(22.dp), color = RutaInk)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text("İstatistik", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = RutaInk)
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                modifier = Modifier
                    .height(38.dp)
                    .clickable(enabled = shareEnabled, onClick = onShareClick),
                shape = RoundedCornerShape(50.dp),
                color = if (shareEnabled) RutaInk else Color(0xFFD9D9D2),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Kartı paylaş",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // On-device insights (P3): computed sentences, no network/AI.
        if (insights.isNotEmpty()) {
            Text("İçgörüler", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RutaInk)
            Spacer(modifier = Modifier.height(12.dp))
            Surface(shape = RoundedCornerShape(20.dp), color = RutaSheet, shadowElevation = 2.dp) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    insights.forEachIndexed { index, insight ->
                        Column(modifier = Modifier.padding(vertical = 10.dp)) {
                            Text(
                                text = insight.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RutaCoral,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = insight.body,
                                fontSize = 13.sp,
                                color = RutaInk,
                            )
                        }
                        if (index < insights.lastIndex) {
                            HorizontalDivider(color = RutaHairline)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // BYOK AI insight (P5a): opt-in, aggregates only, cached.
        var showAiConsent by remember { mutableStateOf(false) }
        Spacer(modifier = Modifier.height(4.dp))
        Surface(shape = RoundedCornerShape(20.dp), color = RutaSheet, shadowElevation = 2.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("AI yorumu", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = RutaInk)
                Spacer(modifier = Modifier.height(6.dp))
                if (aiText != null) {
                    Text(aiText, fontSize = 13.sp, color = RutaInk)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "AI yorumu · $aiProviderName ile · sayılar cihazında hesaplandı; tıbbi tavsiye değildir.",
                        fontSize = 11.sp,
                        color = RutaMuted,
                    )
                } else if (!hasAiKey) {
                    Text(
                        text = "Kendi API anahtarınla bu dönemi yorumlatabilirsin. Veri yalnızca toplu sayılar olur, rota gitmez.",
                        fontSize = 12.sp,
                        color = RutaMuted,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Anahtar ekle",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RutaCoral,
                        modifier = Modifier
                            .clickable(onClick = onOpenAiSettingsClick)
                            .padding(vertical = 6.dp),
                    )
                } else {
                    Text(
                        text = "Son 28 günün adım ortalamaları $aiProviderName ile yorumlanır.",
                        fontSize = 12.sp,
                        color = RutaMuted,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (aiGenerating) "Yorum hazırlanıyor…" else "Bu dönemi yorumla",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (aiGenerating) RutaMuted else RutaCoral,
                        modifier = Modifier
                            .clickable(enabled = !aiGenerating) {
                                if (aiConsentGiven) onGenerateAiClick() else showAiConsent = true
                            }
                            .padding(vertical = 6.dp),
                    )
                }
            }
        }
        if (showAiConsent) {
            AlertDialog(
                onDismissRequest = { showAiConsent = false },
                title = { Text("Veri paylaşımı onayı") },
                text = {
                    Text(
                        // SEC-03: this text must list the real payload built in
                        // AiInsightsClient.buildPayloadJson. If the payload
                        // changes, bump PAYLOAD_VERSION and update this text.
                        text = "Şu veriler $aiProviderName'e gönderilir: son 28 günün günlük " +
                            "adım sayıları ve ortalaması, önceki 28 günün ortalaması, son 56 " +
                            "günün hafta içi ortalamaları, son 90 gündeki yürüyüş sayısı ve " +
                            "en fazla 10 yürüyüşün mesafe, süre, tempo ve modu. Konum, rota, " +
                            "notlar, fotoğraflar, boy ve kilo gönderilmez. $aiRetentionNote " +
                            "Onayın seçili sağlayıcıya bağlıdır; sağlayıcıyı değiştirirsen " +
                            "yeniden sorulur. İstediğin an Ayarlar'dan anahtarı silerek " +
                            "vazgeçebilirsin.",
                        fontSize = 13.sp,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showAiConsent = false
                            onAiConsent()
                            onGenerateAiClick()
                        },
                    ) { Text("Anladım, yorumla") }
                },
                dismissButton = {
                    TextButton(onClick = { showAiConsent = false }) { Text("Vazgeç") }
                },
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Monthly heatmap with month paging.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MonthPagerButton(symbol = "‹", enabled = monthOffset > -24) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onMonthOffsetChange(monthOffset - 1)
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                monthTitle.replaceFirstChar { it.uppercase() },
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = RutaInk,
            )
            Spacer(modifier = Modifier.weight(1f))
            MonthPagerButton(symbol = "›", enabled = monthOffset < 0) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onMonthOffsetChange(monthOffset + 1)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        val monthTotal = monthSteps.values.sum()
        val prevTotal = prevMonthSteps.values.sum()
        val monthLine = buildString {
            append("${numberFormat.format(monthTotal)} adım")
            if (monthTotal > 0L) {
                append(" · ≈ ${fmtDistanceKm(monthTotal * strideMeters / 1000.0)}")
            }
            if (prevTotal > 0L && monthTotal > 0L) {
                val delta = ((monthTotal - prevTotal) * 100 / prevTotal).toInt()
                append(
                    if (delta >= 0) " · geçen aya göre +%$delta"
                    else " · geçen aya göre %$delta",
                )
            }
        }
        Text(monthLine, fontSize = 12.sp, color = RutaMuted)
        if (monthTotal > 0L) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier
                    .height(40.dp)
                    .clickable(onClick = onShareMonthClick),
                shape = RoundedCornerShape(50.dp),
                color = Color.Transparent,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(1.2.dp, RutaInk.copy(alpha = 0.4f), RoundedCornerShape(50.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Bu ayın özet kartını paylaş",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RutaInk,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            "Bir güne dokun: adım ve tahminî mesafe.",
            fontSize = 12.sp,
            color = RutaMuted,
        )
        Spacer(modifier = Modifier.height(12.dp))
        val weekdayLetters = listOf("P", "S", "Ç", "P", "C", "C", "P")
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayLetters.forEach { letter ->
                Text(
                    text = letter,
                    fontSize = 10.sp,
                    color = RutaMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        val firstDay = month.atDay(1)
        val leadingBlanks = firstDay.dayOfWeek.value - 1
        val cells: List<Int?> = (List(leadingBlanks) { null } +
            (1..month.lengthOfMonth()).toList()).let { raw ->
            val padded = raw + List((7 - raw.size % 7) % 7) { null }
            padded
        }
        cells.chunked(7).forEach { weekRow ->
            Row(modifier = Modifier.fillMaxWidth()) {
                weekRow.forEach { dayNumber ->
                    if (dayNumber == null) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        val date = month.atDay(dayNumber)
                        val epochDay = date.toEpochDay()
                        val steps = monthSteps[epochDay] ?: 0L
                        val fraction = StepProgress.fraction(steps.toInt(), goalSteps)
                        val isToday = epochDay == today.toEpochDay()
                        val isFuture = date.isAfter(today)
                        val cellColor = when {
                            isFuture -> Color(0xFFEEEEEC)
                            fraction <= 0f -> Color(0xFFE7E7E0)
                            else -> RutaInk.copy(alpha = 0.14f + 0.72f * fraction)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(cellColor)
                                .then(
                                    if (isToday) Modifier.border(2.dp, RutaCoral, RoundedCornerShape(10.dp))
                                    else Modifier,
                                )
                                .clickable(enabled = !isFuture) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedEpochDay = epochDay
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = dayNumber.toString(),
                                fontSize = 11.sp,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                color = if (!isFuture && fraction > 0.45f) Color.White else RutaInk,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        val selectedDate = LocalDate.ofEpochDay(selectedEpochDay)
        val selectedSteps = monthSteps[selectedEpochDay] ?: weekSteps[selectedEpochDay] ?: 0L
        var correcting by remember { mutableStateOf(false) }
        var correctionDraft by remember { mutableStateOf("") }
        Surface(shape = RoundedCornerShape(20.dp), color = RutaSheet, shadowElevation = 2.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = DateTimeFormatter.ofPattern("d MMMM EEEE", Locale.forLanguageTag("tr-TR"))
                            .format(selectedDate)
                            .replaceFirstChar { it.uppercase() },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RutaInk,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "Düzelt",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RutaCoral,
                        modifier = Modifier
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                correctionDraft = selectedSteps.toString()
                                correcting = true
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                if (selectedSteps > 0L) {
                    val distanceText = fmtDistanceKm(selectedSteps * strideMeters / 1000.0)
                    Text(
                        text = "${numberFormat.format(selectedSteps)} adım · ≈ $distanceText tahminî" +
                            if (selectedEpochDay in manualDays) " · düzeltilmiş" else "",
                        fontSize = 13.sp,
                        color = RutaMuted,
                    )
                } else {
                    Text(
                        text = "Bu gün için kayıt yok. Telefon yanında değildiyse düzeltip ekleyebilirsin.",
                        fontSize = 13.sp,
                        color = RutaMuted,
                    )
                }
            }
        }
        if (correcting) {
            AlertDialog(
                onDismissRequest = { correcting = false },
                title = { Text("Günün adım sayısını düzelt") },
                text = {
                    Column {
                        Text(
                            text = "Telefonun yanında olmadığı veya sayılmayan adımlar için doğru sayıyı yaz.",
                            fontSize = 13.sp,
                            color = RutaMuted,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = correctionDraft,
                            onValueChange = { value ->
                                correctionDraft = value.filter(Char::isDigit).take(7)
                            },
                            label = { Text("Adım") },
                            singleLine = true,
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            correctionDraft.toLongOrNull()?.let { steps ->
                                onCorrectSteps(selectedEpochDay, steps)
                            }
                            correcting = false
                        },
                    ) { Text("Kaydet") }
                },
                dismissButton = {
                    TextButton(onClick = { correcting = false }) { Text("Vazgeç") }
                },
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Today hourly bars (RE adoption: Stepsy hourly overview pattern;
        // the hourly_steps table already recorded every sensor batch).
        Text("Bugün saatlik", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RutaInk)
        Spacer(modifier = Modifier.height(12.dp))
        Surface(shape = RoundedCornerShape(20.dp), color = RutaSheet, shadowElevation = 2.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                val maxHourSteps = todayHourlySteps.values.maxOrNull() ?: 0L
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    for (hour in 0..23) {
                        val steps = todayHourlySteps[hour] ?: 0L
                        val fraction = if (maxHourSteps > 0L) {
                            steps.toFloat() / maxHourSteps.toFloat()
                        } else {
                            0f
                        }
                        val isCurrentHour = hour == java.time.LocalTime.now().hour
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height((4 + 52 * fraction).dp)
                                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                .background(
                                    if (isCurrentHour) RutaCoral
                                    else RutaInk.copy(alpha = 0.25f + 0.55f * fraction),
                                ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("00", "06", "12", "18", "24").forEachIndexed { index, label ->
                        if (index > 0) Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = label,
                            fontSize = 9.sp,
                            color = RutaMuted,
                        )
                    }
                }
                if (maxHourSteps <= 0L) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Bugün henüz saatlik kayıt yok.",
                        fontSize = 12.sp,
                        color = RutaMuted,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Last 7 days chart.
        Text("Son 7 gün", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RutaInk)
        Spacer(modifier = Modifier.height(12.dp))
        Surface(shape = RoundedCornerShape(20.dp), color = RutaSheet, shadowElevation = 2.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    for (index in 0..6) {
                        val epochDay = mondayEpochDay + index
                        val steps = weekSteps[epochDay] ?: monthSteps[epochDay] ?: 0L
                        val fraction = StepProgress.fraction(steps.toInt(), goalSteps)
                        val isToday = epochDay == today.toEpochDay()
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height((6 + 52 * fraction).dp)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(if (isToday) RutaCoral else RutaInk.copy(alpha = 0.75f)),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = RutaHairline)
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdayLetters.forEachIndexed { index, letter ->
                        val isToday = mondayEpochDay + index == today.toEpochDay()
                        Text(
                            text = letter,
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center,
                            color = if (isToday) RutaCoral else RutaMuted,
                            fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Year summary: 12 month bars for the displayed month's year.
        val yearTotalSteps = yearSteps.values.sum()
        if (yearTotalSteps > 0L) {
            Text(
                "${month.year} yılı",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = RutaInk,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${numberFormat.format(yearTotalSteps)} adım · ≈ " +
                    fmtDistanceKm(yearTotalSteps * strideMeters / 1000.0),
                fontSize = 12.sp,
                color = RutaMuted,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Surface(shape = RoundedCornerShape(20.dp), color = RutaSheet, shadowElevation = 2.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val monthTotals = (1..12).map { m ->
                        val ym = YearMonth.of(month.year, m)
                        yearSteps.entries
                            .filter { (epochDay, _) ->
                                epochDay in ym.atDay(1).toEpochDay()..ym.atEndOfMonth().toEpochDay()
                            }
                            .sumOf { it.value }
                    }
                    val maxMonth = monthTotals.maxOrNull() ?: 0L
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        monthTotals.forEachIndexed { index, total ->
                            val fraction = if (maxMonth > 0L) total.toFloat() / maxMonth else 0f
                            val isCurrentMonth = month.year == today.year &&
                                index + 1 == today.monthValue
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(16.dp)
                                        .height((6 + 52 * fraction).dp)
                                        .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                        .background(
                                            if (isCurrentMonth) RutaCoral
                                            else RutaInk.copy(alpha = 0.75f),
                                        ),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = RutaHairline)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("O", "Ş", "M", "N", "M", "H", "T", "A", "E", "E", "K", "A")
                            .forEachIndexed { index, letter ->
                                val isCurrentMonth = month.year == today.year &&
                                    index + 1 == today.monthValue
                                Text(
                                    text = letter,
                                    fontSize = 9.sp,
                                    textAlign = TextAlign.Center,
                                    color = if (isCurrentMonth) RutaCoral else RutaMuted,
                                    fontWeight = if (isCurrentMonth) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Records.
        Text("Rekorlar", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RutaInk)
        Spacer(modifier = Modifier.height(12.dp))
        Surface(shape = RoundedCornerShape(20.dp), color = RutaSheet, shadowElevation = 2.dp) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                RecordRow("Toplam adım", numberFormat.format(snapshot?.totalSteps ?: 0L))
                RecordRow(
                    "Yürüyüş toplamı",
                    fmtDistanceKm(snapshot?.totalWorkoutsDistanceKm ?: 0.0),
                )
                RecordRow("En iyi gün", "${numberFormat.format(snapshot?.bestDaySteps ?: 0L)} adım")
                RecordRow(
                    "En uzun yürüyüş",
                    fmtDistanceKm((snapshot?.longestWorkoutMeters ?: 0.0) / 1000.0),
                )
                RecordRow("Antrenman sayısı", numberFormat.format((snapshot?.workoutCount ?: 0).toLong()))
                RecordRow(
                    "Toplam mesafe (tahminî)",
                    fmtDistanceKm((snapshot?.totalSteps ?: 0L) * strideMeters / 1000.0),
                )
                RecordRow(
                    "Seri (dondurma haklı)",
                    "${snapshot?.streakDays ?: 0} gün · en iyi ${snapshot?.bestStreakDays ?: 0} gün · ${snapshot?.earnedFreezes ?: 0} dondurma",
                    last = true,
                )
            }
        }
        val lifetimeKm = (snapshot?.totalSteps ?: 0L) * strideMeters / 1000.0
        if (lifetimeKm > 0.0) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = equivalenceSentence(lifetimeKm),
                fontSize = 13.sp,
                color = RutaMuted,
            )
        }

        // Virtual journeys + monthly challenge (Extras pass). Progress
        // uses finished GPS walk distance only, so it agrees with the
        // "Yürüyüş toplamı" record above and never mixes in the stride
        // estimate. Monthly attribution is by walk start month.
        val journeyProgresses = remember(snapshot?.totalWorkoutsDistanceKm) {
            Journeys.progressAllFromKm(snapshot?.totalWorkoutsDistanceKm ?: 0.0)
        }
        val activeJourney = journeyProgresses.firstOrNull { !it.completed }
            ?: journeyProgresses.lastOrNull()
        val monthlyProgress = remember(monthlyWalkInputs, month) {
            MonthlyChallenge.progressForMonth(month, monthlyWalkInputs)
        }
        if (activeJourney != null) {
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                "Yolculuklar",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = RutaInk,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Surface(shape = RoundedCornerShape(20.dp), color = RutaSheet, shadowElevation = 2.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = activeJourney.journey.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RutaInk,
                        )
                        Text(
                            text = "%${(activeJourney.fraction * 100).toInt()}",
                            fontSize = 13.sp,
                            color = RutaMuted,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(RutaHairline),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(activeJourney.fraction.toFloat())
                                .height(6.dp)
                                .clip(RoundedCornerShape(50.dp))
                                .background(RutaCoral),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = when {
                            activeJourney.completed ->
                                "Tamamlandı. Güzel yolculuk oldu."
                            activeJourney.coveredKm <= 0.0 ->
                                "İlk GPS yürüyüşünle başlar; mesafe yürüyüşlerinden sayılır."
                            activeJourney.nextMilestone != null ->
                                "Sıradaki durak: ${activeJourney.nextMilestone.name} · " +
                                    "${fmtDistanceKm(activeJourney.nextMilestoneKmRemaining ?: 0.0)} kaldı"
                            else -> ""
                        },
                        fontSize = 12.sp,
                        color = RutaMuted,
                    )
                    activeJourney.nextMilestone?.fact?.takeIf { it.isNotBlank() }?.let { fact ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = fact,
                            fontSize = 11.sp,
                            color = RutaMuted,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = RutaHairline)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "$monthTitle meydan okuması",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RutaInk,
                        )
                        Text(
                            text = "${fmtDistanceKm(monthlyProgress.coveredKm)} / " +
                                fmtDistanceKm(monthlyProgress.targetKm),
                            fontSize = 13.sp,
                            color = RutaMuted,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(RutaHairline),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(monthlyProgress.fraction.toFloat())
                                .height(6.dp)
                                .clip(RoundedCornerShape(50.dp))
                                .background(RutaCoral),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (monthlyProgress.completed) {
                            "Bu ayın hedefi tamam."
                        } else {
                            "Bitirmek için ${fmtDistanceKm(monthlyProgress.remainingKm)} kaldı."
                        },
                        fontSize = 12.sp,
                        color = RutaMuted,
                    )
                }
            }
            val doneTitles = journeyProgresses.filter { it.completed }.map { it.journey.title }
            if (doneTitles.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tamamlanan yolculuklar: ${doneTitles.joinToString(", ")}",
                    fontSize = 12.sp,
                    color = RutaMuted,
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Badges shelf.
        val earned = snapshot?.earnedBadgeIds ?: emptySet()
        Text(
            "Rozetler (${earned.size}/${Achievements.allBadges.size})",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = RutaInk,
        )
        Spacer(modifier = Modifier.height(12.dp))
        val badgeProgressById = snapshot?.badgeProgress?.associateBy { it.id } ?: emptyMap()
        Achievements.allBadges.chunked(3).forEach { rowBadges ->
            Row(modifier = Modifier.fillMaxWidth()) {
                rowBadges.forEach { badge ->
                    val isEarned = badge.id in earned
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .alpha(if (isEarned) 1f else 0.45f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color(badge.tintHex)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = badge.glyph,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = badge.title,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RutaInk,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = badge.subtitle,
                            fontSize = 9.sp,
                            color = RutaMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        // Locked badges show progress toward the next unlock
                        // (Extras pass; earned set comes from the repository).
                        val progress = badgeProgressById[badge.id]
                        if (!isEarned && progress != null && progress.target > 0.0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(width = 56.dp, height = 4.dp)
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(RutaHairline),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress.fraction)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(50.dp))
                                        .background(RutaCoral),
                                )
                            }
                            Text(
                                text = "%${(progress.fraction * 100).toInt()}",
                                fontSize = 9.sp,
                                color = RutaMuted,
                            )
                        }
                    }
                }
                repeat(3 - rowBadges.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Rozetler tamamen cihazında hesaplanır; verin telefonundan çıkmaz.",
            fontSize = 11.sp,
            color = RutaMuted,
        )
    }
}

@Composable
private fun MonthPagerButton(symbol: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(40.dp)
            .clickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        color = RutaSheet,
        shadowElevation = 1.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = symbol,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) RutaInk else RutaMuted.copy(alpha = 0.4f),
            )
        }
    }
}

/** Human-scale equivalence for lifetime estimated distance (delight, Records). */
private fun equivalenceSentence(totalKm: Double): String {
    if (totalKm <= 0.0) return "İlk kilometreler seni bekliyor."
    val landmarks = listOf(
        1.56 to "Boğaziçi Köprüsü",
        42.2 to "bir maraton",
        450.0 to "İstanbul–Ankara arası",
        2_490.0 to "İstanbul–Londra arası (kuş uçuşu)",
    )
    val match = landmarks.lastOrNull { totalKm >= it.first }
    return if (match != null) {
        val times = totalKm / match.first
        val timesText = String.format(Locale.forLanguageTag("tr-TR"), "%.1f", times)
        "≈ ${match.second} mesafesinin $timesText katını yürüdün."
    } else {
        val pct = (totalKm / 1.56 * 100).toInt()
        "Boğaziçi Köprüsü uzunluğunun %$pct'si kadar yürüdün."
    }
}

@Composable
private fun RecordRow(label: String, value: String, last: Boolean = false) {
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

@Preview(showBackground = true)
@Composable
private fun StatsContentPreview() {
    RutaTheme {
        val today = LocalDate.now()
        val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
        StatsContent(
            snapshot = StatsSnapshot(
                totalSteps = 182_400L,
                totalWorkoutsDistanceKm = 42.5,
                workoutCount = 9,
                bestDaySteps = 14_200L,
                longestWorkoutMeters = 8_400.0,
                longestWorkoutSeconds = 5_400L,
                streakDays = 6,
                totalBreaks = 4,
                photoMarkers = 1,
                earnedBadgeIds = setOf("first_steps", "first_walk", "day_10k"),
                latestWorkout = null,
            ),
            monthSteps = mapOf(today.toEpochDay() to 8_412L),
            weekSteps = mapOf(today.toEpochDay() to 8_412L),
            mondayEpochDay = monday.toEpochDay(),
            goalSteps = 10_000,
            strideMeters = 0.74f,
            shareEnabled = true,
            onShareClick = {},
            onBackClick = {},
        )
    }
}
