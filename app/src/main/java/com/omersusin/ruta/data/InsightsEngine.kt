package com.omersusin.ruta.data

import com.omersusin.ruta.data.db.DailyStepsEntity
import com.omersusin.ruta.data.db.WorkoutEntity
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

/** One plain-language, fully computed insight (no network, no AI). */
data class Insight(
    val title: String,
    val body: String,
)

/**
 * On-device insights (P3): deterministic sentences over stored data,
 * Apple-Fitness-Trends style. Every number is computed here first —
 * the UI never shows a figure the engine didn't derive. This is the
 * free/private layer; BYOK AI (if ever) would only rephrase these.
 */
object InsightsEngine {

    private val numberFormat = NumberFormat.getInstance(Locale.forLanguageTag("tr-TR"))

    private val weekdayNames = listOf(
        "pazartesi", "salı", "çarşamba", "perşembe", "cuma", "cumartesi", "pazar",
    ) // index = DayOfWeek.value - 1

    fun build(
        days: List<DailyStepsEntity>,
        workouts: List<WorkoutEntity>,
        goalSteps: Int,
        today: LocalDate,
    ): List<Insight> {
        // No early return: pace insight works off workouts alone, and
        // every day-based insight already nulls out on empty data.
        val byDay = days.associate { it.epochDay to it.steps }
        val insights = mutableListOf<Insight>()

        loadInsight(byDay, today)?.let(insights::add)
        trendInsight(byDay, today)?.let(insights::add)
        weekdayInsight(byDay, today)?.let(insights::add)
        paceInsight(workouts)?.let(insights::add)

        return insights.take(3)
    }

    /** Gentler-style load band: acute (7d) vs chronic (28d) average steps. */
    private fun loadInsight(byDay: Map<Long, Long>, today: LocalDate): Insight? {
        val todayEpoch = today.toEpochDay()
        fun average(fromOffset: Long, toOffset: Long): Double? {
            val values = (fromOffset..toOffset).map { byDay[todayEpoch - it] ?: 0L }
            if (values.all { it == 0L }) return null
            return values.average()
        }
        val acute = average(0, 6) ?: return null
        val chronic = average(0, 27) ?: return null
        if (chronic <= 0.0) return null
        val ratio = acute / chronic
        val body = when {
            ratio < 0.8 -> "Bu hafta yükün düşük — bugün güzel bir tur için uygun zemin var."
            ratio > 1.3 -> "Bu hafta yükün yüksek. Dinlenmek de ilerlemenin parçası; bugün sakin geçsin."
            else -> "Yükün dengede: son hafta, 4 haftalık ortalamanla uyumlu gidiyor."
        }
        return Insight("Yük durumu", body)
    }

    /** Last 28 days vs previous 28 days, neutral band ±5%. */
    private fun trendInsight(byDay: Map<Long, Long>, today: LocalDate): Insight? {
        val todayEpoch = today.toEpochDay()
        fun total(fromOffset: Long, toOffset: Long): Long =
            (fromOffset..toOffset).sumOf { byDay[todayEpoch - it] ?: 0L }
        val last28 = total(0, 27)
        val prev28 = total(28, 55)
        if (last28 == 0L || prev28 == 0L) return null
        val deltaPercent = ((last28 - prev28) * 100 / prev28).toInt()
        val lastAvg = last28 / 28
        val body = when {
            deltaPercent > 5 ->
                "Son 28 günde gün başına ${numberFormat.format(lastAvg)} adım — önceki 28 güne göre %$deltaPercent yukarıdasın."
            deltaPercent < -5 ->
                "Son 28 günde gün başına ${numberFormat.format(lastAvg)} adım — önceki dönemden %${-deltaPercent} düşük. Küçük bir tur farkı kapatır."
            else ->
                "Son 28 günde gün başına ${numberFormat.format(lastAvg)} adım — tempolu sayılmaz ama istikrarlısın."
        }
        return Insight("Eğilim", body)
    }

    /** Best weekday + weekend dip over the last 90 days. */
    private fun weekdayInsight(byDay: Map<Long, Long>, today: LocalDate): Insight? {
        val todayEpoch = today.toEpochDay()
        val byWeekday = mutableMapOf<Int, MutableList<Long>>()
        for (offset in 0L..89L) {
            val epochDay = todayEpoch - offset
            val date = LocalDate.ofEpochDay(epochDay)
            byWeekday.getOrPut(date.dayOfWeek.value - 1) { mutableListOf() }
                .add(byDay[epochDay] ?: 0L)
        }
        val averages = byWeekday.mapValues { (_, values) -> values.average() }
            .filterValues { it > 0.0 }
        if (averages.size < 3) return null

        val bestWeekday = averages.maxByOrNull { it.value } ?: return null
        val bestAvg = bestWeekday.value.toLong()
        val weekdayAvg = listOf(0, 1, 2, 3, 4).mapNotNull { averages[it] }.averageOrNull()
        val weekendAvg = listOf(5, 6).mapNotNull { averages[it] }.averageOrNull()

        val body = StringBuilder()
        body.append(
            "En hareketli günün ${weekdayNames[bestWeekday.key]} " +
                "(ort. ${numberFormat.format(bestAvg)} adım).",
        )
        if (weekdayAvg != null && weekendAvg != null && weekdayAvg > 0.0) {
            val diffPercent = ((weekendAvg - weekdayAvg) * 100 / weekdayAvg).toInt()
            if (diffPercent <= -10) {
                body.append(
                    " Hafta sonları hafta içine göre %${-diffPercent} düşük gidiyor.",
                )
            } else if (diffPercent >= 10) {
                body.append(
                    " Hafta sonların hafta içinden %$diffPercent hareketli — hafta sonu insanısın.",
                )
            }
        }
        return Insight("Haftanın ritmi", body.toString())
    }

    /** Pace trend from recorded walks (needs >=4 comparable walks). */
    private fun paceInsight(workouts: List<WorkoutEntity>): Insight? {
        val comparable = workouts
            .filter { it.distanceMeters >= 500.0 && it.durationSeconds > 0 }
            .sortedBy { it.startedAtMillis }
        if (comparable.size < 4) return null

        fun avgPaceSecondsPerKm(list: List<WorkoutEntity>): Double =
            list.sumOf { it.durationSeconds.toDouble() } /
                (list.sumOf { it.distanceMeters } / 1000.0)

        val half = comparable.size / 2
        val firstHalf = comparable.take(half)
        val secondHalf = comparable.takeLast(half)
        val firstPace = avgPaceSecondsPerKm(firstHalf)
        val secondPace = avgPaceSecondsPerKm(secondHalf)
        if (firstPace <= 0.0 || secondPace <= 0.0) return null

        val deltaPercent = ((firstPace - secondPace) / firstPace * 100).toInt()
        val body = when {
            deltaPercent >= 3 ->
                "Tempon hızlanıyor: ilk yarıda ${formatPace(firstPace)}/km, son yürüyüşlerde ${formatPace(secondPace)}/km."
            deltaPercent <= -3 ->
                "Tempon biraz yavaşladı (${formatPace(firstPace)}/km → ${formatPace(secondPace)}/km). Acele etme, ritim geri gelir."
            else ->
                "Tempon istikrarlı: ${formatPace(secondPace)}/km civarındasın."
        }
        return Insight("Tempo", body)
    }

    private fun formatPace(secondsPerKm: Double): String {
        val total = secondsPerKm.toInt()
        return "${total / 60}'${(total % 60).toString().padStart(2, '0')}\""
    }

    private fun List<Double>.averageOrNull(): Double? =
        if (isEmpty()) null else average()
}
