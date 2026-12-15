package com.omersusin.ruta

import com.omersusin.ruta.ui.history.StepHeat
import com.omersusin.ruta.ui.history.stepHeat
import com.omersusin.ruta.ui.history.summarizeHistoryMonth
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class HistoryMonthTest {

    @Test
    fun `heat levels split at half goal and goal`() {
        assertEquals(StepHeat.None, stepHeat(0, 10_000))
        assertEquals(StepHeat.Low, stepHeat(4_999, 10_000))
        assertEquals(StepHeat.Mid, stepHeat(5_000, 10_000))
        assertEquals(StepHeat.Goal, stepHeat(10_000, 10_000))
        assertEquals(StepHeat.Goal, stepHeat(12_000, 10_000))
    }

    @Test
    fun `current month counts goal days only up to today`() {
        val month = YearMonth.of(2026, 12)
        val today = LocalDate.of(2026, 12, 15)
        val steps = buildMap {
            for (day in 1..15) put(LocalDate.of(2026, 12, day).toEpochDay(), 10_000L)
            for (day in 16..31) put(LocalDate.of(2026, 12, day).toEpochDay(), 10_000L)
        }
        val summary = summarizeHistoryMonth(
            month = month,
            stepsByDay = steps,
            workoutMeters = listOf(4_200.0, 2_000.0),
            goalSteps = 10_000,
            todayEpochDay = today.toEpochDay(),
        )
        assertEquals(15, summary.goalDays)
        assertEquals(15, summary.elapsedDays)
        assertEquals(2, summary.walkCount)
        assertEquals(6_200.0, summary.totalMeters, 0.001)
    }

    @Test
    fun `past month counts every day`() {
        val month = YearMonth.of(2026, 11)
        val steps = buildMap {
            for (day in 1..30) put(LocalDate.of(2026, 11, day).toEpochDay(), 10_000L)
        }
        val summary = summarizeHistoryMonth(
            month = month,
            stepsByDay = steps,
            workoutMeters = emptyList(),
            goalSteps = 10_000,
            todayEpochDay = LocalDate.of(2026, 12, 15).toEpochDay(),
        )
        assertEquals(30, summary.goalDays)
        assertEquals(30, summary.elapsedDays)
        assertEquals(0, summary.walkCount)
    }
}
