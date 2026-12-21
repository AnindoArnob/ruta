package com.omersusin.ruta

import com.omersusin.ruta.ui.history.StepHeat
import com.omersusin.ruta.ui.stats.yearDensity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class StatsDensityTest {

    @Test
    fun `year density sums elapsed days only and marks future months empty`() {
        val today = LocalDate.of(2026, 6, 10)
        val steps = buildMap {
            for (month in 1..5) {
                for (day in 1..YearMonth.of(2026, month).lengthOfMonth()) {
                    put(LocalDate.of(2026, month, day).toEpochDay(), 10_000L)
                }
            }
            for (day in 1..10) put(LocalDate.of(2026, 6, day).toEpochDay(), 5_000L)
            for (day in 11..30) put(LocalDate.of(2026, 6, day).toEpochDay(), 99_000L)
            for (day in 1..31) put(LocalDate.of(2026, 7, day).toEpochDay(), 99_000L)
        }

        val tiles = yearDensity(2026, steps, goalSteps = 10_000, today = today)

        assertEquals(12, tiles.size)
        assertEquals(YearMonth.of(2026, 1), tiles[0].month)
        assertEquals(310_000L, tiles[0].totalSteps)
        assertEquals(31, tiles[0].elapsedDays)
        assertEquals(StepHeat.Goal, tiles[0].heat)
        // June stops at today (10 days): future days in the same month are ignored.
        assertEquals(50_000L, tiles[5].totalSteps)
        assertEquals(10, tiles[5].elapsedDays)
        assertEquals(StepHeat.Mid, tiles[5].heat)
        // July is in the future, so it stays empty even if rows exist.
        assertEquals(0L, tiles[6].totalSteps)
        assertEquals(0, tiles[6].elapsedDays)
        assertEquals(StepHeat.None, tiles[6].heat)
    }
}
