package com.omersusin.ruta

import com.omersusin.ruta.data.Achievements
import com.omersusin.ruta.data.StreakCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementsTest {

    private fun inputs(
        totalSteps: Long = 0L,
        totalDistanceKm: Double = 0.0,
        bestDaySteps: Long = 0L,
        workoutCount: Int = 0,
        longestWorkoutMeters: Double = 0.0,
        streakDays: Int = 0,
        breakCount: Int = 0,
        photoMarkerCount: Int = 0,
        hasNightWalk: Boolean = false,
    ) = Achievements.Inputs(
        totalSteps = totalSteps,
        totalDistanceKm = totalDistanceKm,
        bestDaySteps = bestDaySteps,
        workoutCount = workoutCount,
        longestWorkoutMeters = longestWorkoutMeters,
        streakDays = streakDays,
        breakCount = breakCount,
        photoMarkerCount = photoMarkerCount,
        hasNightWalk = hasNightWalk,
    )

    @Test
    fun emptyHistoryEarnsNothing() {
        assertTrue(Achievements.earnedBadges(inputs()).isEmpty())
    }

    @Test
    fun thresholdsUnlockExpectedBadges() {
        val earned = Achievements.earnedBadges(
            inputs(
                totalSteps = 500_000L,
                totalDistanceKm = 120.0,
                bestDaySteps = 31_000L,
                workoutCount = 12,
                longestWorkoutMeters = 12_000.0,
                streakDays = 8,
                breakCount = 12,
                photoMarkerCount = 2,
                hasNightWalk = true,
            ),
        )
        assertTrue("first_steps" in earned)
        assertTrue("first_walk" in earned)
        assertTrue("km_10" in earned)
        assertTrue("km_100" in earned)
        assertTrue("day_30k" in earned)
        assertTrue("streak_7" in earned)
        assertTrue("walks_10" in earned)
        assertTrue("long_walk" in earned)
        assertTrue("breaks_10" in earned)
        assertTrue("photo_first" in earned)
        assertTrue("night_owl" in earned)
    }

    @Test
    fun streakCountsConsecutiveGoalDays() {
        val steps = mapOf(18L to 12_000L, 19L to 11_000L, 20L to 10_500L)
        assertEquals(3, StreakCalculator.currentStreak(steps, todayEpochDay = 20L, goalSteps = 10_000))
    }

    @Test
    fun streakSurvivesTodayNotYetCompleted() {
        val steps = mapOf(18L to 12_000L, 19L to 11_000L)
        assertEquals(2, StreakCalculator.currentStreak(steps, todayEpochDay = 20L, goalSteps = 10_000))
    }

    @Test
    fun freezeDayKeepsStreakAliveOncePerWeek() {
        // Today 21,20,19 goal; 18 missed (freeze bridges it, no count);
        // 17 goal; 16 missed (same week block, no freeze left) -> stops.
        // Streak = goal days only: 21,20,19,17 = 4.
        val steps = mapOf(
            21L to 12_000L,
            20L to 11_000L,
            19L to 10_500L,
            17L to 12_000L,
        )
        assertEquals(4, StreakCalculator.currentStreak(steps, todayEpochDay = 21L, goalSteps = 10_000))
    }

    @Test
    fun gapWithoutPriorStreakIsZero() {
        val steps = mapOf(10L to 12_000L)
        assertEquals(0, StreakCalculator.currentStreak(steps, todayEpochDay = 20L, goalSteps = 10_000))
    }
}
