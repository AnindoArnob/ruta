package com.omersusin.ruta.ui.history

import java.time.YearMonth

/** Fill level of one calendar cell. Goal days are the only ink cells. */
enum class StepHeat {
    None,
    Low,
    Mid,
    Goal,
}

data class HistoryMonthSummary(
    val totalMeters: Double,
    val walkCount: Int,
    val goalDays: Int,
    val elapsedDays: Int,
)

/**
 * Four density levels from the daily goal. The mid band starts at half
 * the goal, so a normal day and a goal day never look the same.
 */
fun stepHeat(steps: Long, goalSteps: Int): StepHeat {
    val goal = goalSteps.coerceAtLeast(1)
    return when {
        steps <= 0L -> StepHeat.None
        steps >= goal -> StepHeat.Goal
        steps * 2L >= goal -> StepHeat.Mid
        else -> StepHeat.Low
    }
}

/**
 * Month summary for the archive page. Goal days only count elapsed days,
 * so the current month never promises days that have not happened yet.
 * Future months show zero elapsed days and the calendar draws them dashed.
 */
fun summarizeHistoryMonth(
    month: YearMonth,
    stepsByDay: Map<Long, Long>,
    workoutMeters: List<Double>,
    goalSteps: Int,
    todayEpochDay: Long,
): HistoryMonthSummary {
    val firstEpochDay = month.atDay(1).toEpochDay()
    val lastEpochDay = month.atEndOfMonth().toEpochDay()
    val elapsedLast = minOf(lastEpochDay, todayEpochDay)
    val elapsedDays = if (elapsedLast < firstEpochDay) {
        0
    } else {
        (elapsedLast - firstEpochDay + 1).toInt()
    }
    var goalDays = 0
    if (elapsedDays > 0) {
        val goal = goalSteps.coerceAtLeast(1)
        for (epochDay in firstEpochDay..elapsedLast) {
            if ((stepsByDay[epochDay] ?: 0L) >= goal) goalDays++
        }
    }
    return HistoryMonthSummary(
        totalMeters = workoutMeters.sum(),
        walkCount = workoutMeters.size,
        goalDays = goalDays,
        elapsedDays = elapsedDays,
    )
}
