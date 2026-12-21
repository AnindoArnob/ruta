package com.omersusin.ruta.ui.stats

import com.omersusin.ruta.ui.history.StepHeat
import com.omersusin.ruta.ui.history.stepHeat
import java.time.LocalDate
import java.time.YearMonth

/** Period selected on Stats. The density section below follows it. */
enum class StatsPeriod { WEEK, MONTH, YEAR }

/** One month tile in the year density grid. */
data class MonthDensity(
    val month: YearMonth,
    val totalSteps: Long,
    val elapsedDays: Int,
    val heat: StepHeat,
)

/**
 * Twelve month tiles for [year]. Only elapsed days count, so the current
 * month stops at today and future months stay empty.
 */
fun yearDensity(
    year: Int,
    stepsByDay: Map<Long, Long>,
    goalSteps: Int,
    today: LocalDate,
): List<MonthDensity> = (1..12).map { monthValue ->
    val month = YearMonth.of(year, monthValue)
    val first = month.atDay(1)
    val elapsedLast = minOf(month.atEndOfMonth(), today)
    if (elapsedLast.isBefore(first)) {
        MonthDensity(month, 0L, 0, StepHeat.None)
    } else {
        val firstEpochDay = first.toEpochDay()
        val elapsedDays = (elapsedLast.toEpochDay() - firstEpochDay + 1).toInt()
        var total = 0L
        for (epochDay in firstEpochDay..elapsedLast.toEpochDay()) {
            total += stepsByDay[epochDay] ?: 0L
        }
        MonthDensity(month, total, elapsedDays, stepHeat(total / elapsedDays, goalSteps))
    }
}
