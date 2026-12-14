package com.omersusin.ruta

import com.omersusin.ruta.data.Achievements
import com.omersusin.ruta.data.StreakCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        dailyStepsByDay: Map<Long, Long> = emptyMap(),
        goalSteps: Int = 10_000,
        bestStreakDays: Int = 0,
        strideMeters: Float = 0.74f,
        lifetimeDistanceMeters: Double? = null,
        walks: List<Achievements.WalkSummary> = emptyList(),
        longestWorkoutSeconds: Long = 0L,
        restDays: Set<Long> = emptySet(),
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
        dailyStepsByDay = dailyStepsByDay,
        goalSteps = goalSteps,
        bestStreakDays = bestStreakDays,
        strideMeters = strideMeters,
        lifetimeDistanceMeters = lifetimeDistanceMeters,
        walks = walks,
        longestWorkoutSeconds = longestWorkoutSeconds,
        restDays = restDays,
    )

    private fun progress(input: Achievements.Inputs, badgeId: String) =
        Achievements.progressFor(input, badgeId)!!

    private fun earned(input: Achievements.Inputs) = Achievements.earnedBadges(input)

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

    @Test
    fun existingBadgeIdsArePreservedAndCatalogGrew() {
        val existingIds = listOf(
            "first_steps", "first_walk", "km_10", "km_100", "km_500",
            "day_10k", "day_20k", "day_30k", "streak_7", "streak_30",
            "walks_10", "walks_50", "long_walk", "breaks_10",
            "photo_first", "night_owl",
        )
        val badgeIds = Achievements.allBadges.map { it.id }
        assertTrue(badgeIds.containsAll(existingIds))
        assertEquals(31, badgeIds.size)
        assertEquals(badgeIds, Achievements.definitions.map { it.id })
        assertEquals(badgeIds, Achievements.allDefinitions.map { it.id })
        assertTrue(Achievements.definitions.all { it.target > 0.0 })
        val byId = Achievements.definitions.associateBy { it.id }
        assertEquals(Achievements.BadgeFamily.STREAK, byId.getValue("streak_3").family)
        assertEquals(Achievements.BadgeFamily.WEEKLY, byId.getValue("week_70k").family)
        assertEquals(Achievements.BadgeFamily.WEEKLY, byId.getValue("goal_5_in_7").family)
        assertEquals(Achievements.BadgeFamily.LIFETIME, byId.getValue("steps_1m").family)
        assertEquals(Achievements.BadgeFamily.LIFETIME, byId.getValue("km_42_2").family)
        assertEquals(Achievements.BadgeFamily.WALK, byId.getValue("walk_1h").family)
        assertEquals(70_000.0, byId.getValue("week_70k").target, 0.0)
        assertEquals(42_200.0, byId.getValue("km_42_2").target, 0.0)
    }

    @Test
    fun singleDay15kThresholdJustBelowAndAt() {
        val below = earned(inputs(bestDaySteps = 14_999L))
        assertTrue("day_10k" in below)
        assertFalse("day_15k" in below)
        val at = earned(inputs(bestDaySteps = 15_000L))
        assertTrue("day_15k" in at)
        assertFalse("day_20k" in at)
    }

    @Test
    fun singleDay50kThresholdJustBelowAndAt() {
        assertFalse("day_50k" in earned(inputs(bestDaySteps = 49_999L)))
        assertTrue("day_50k" in earned(inputs(bestDaySteps = 50_000L)))
    }

    @Test
    fun bestDayDerivedFromDailyMapWhenScalarMissing() {
        val scored = earned(inputs(dailyStepsByDay = mapOf(5L to 16_000L)))
        assertTrue("day_15k" in scored)
        assertFalse("day_20k" in scored)
        assertEquals(16_000.0, progress(inputs(dailyStepsByDay = mapOf(5L to 16_000L)), "day_15k").current, 0.0)
    }

    @Test
    fun streakTiersJustBelowAndAtThresholds() {
        assertTrue("streak_3" in earned(inputs(bestStreakDays = 6)))
        assertFalse("streak_7" in earned(inputs(bestStreakDays = 6)))
        assertTrue("streak_7" in earned(inputs(bestStreakDays = 7)))
        assertFalse("streak_14" in earned(inputs(bestStreakDays = 13)))
        assertTrue("streak_14" in earned(inputs(bestStreakDays = 14)))
        assertFalse("streak_30" in earned(inputs(bestStreakDays = 29)))
        assertTrue("streak_30" in earned(inputs(bestStreakDays = 30)))
        assertFalse("streak_100" in earned(inputs(bestStreakDays = 99)))
        assertTrue("streak_100" in earned(inputs(bestStreakDays = 100)))
    }

    @Test
    fun legacyCurrentStreakStillUnlocksStreakBadges() {
        val week = earned(inputs(streakDays = 7))
        assertTrue("streak_3" in week)
        assertTrue("streak_7" in week)
        assertFalse("streak_14" in week)
        assertTrue("streak_30" in earned(inputs(streakDays = 30)))
        assertTrue(progress(inputs(streakDays = 7), "streak_7").unlocked)
    }

    @Test
    fun bestStreakComputedFromDailyMapWithRestDayBridging() {
        val days = mapOf(1L to 10_000L, 2L to 10_000L, 4L to 10_000L)
        assertEquals(3, StreakCalculator.bestStreak(days, goalSteps = 10_000, restDays = setOf(3L)))
        val scored = inputs(dailyStepsByDay = days, restDays = setOf(3L))
        assertEquals(3, Achievements.bestStreakDays(scored))
        assertTrue("streak_3" in earned(scored))
        assertFalse("streak_7" in earned(scored))
    }

    @Test
    fun bestStreakFreezeBridgesOneMissedDayPerWeekBlock() {
        // Days 14, 15, 17 hit the goal, day 16 is missed inside the
        // same epoch week block (14/7 = 2 through 17/7 = 2): the run
        // bridges the gap but the frozen day does not count.
        val bridged = mapOf(14L to 10_000L, 15L to 10_000L, 17L to 10_000L)
        assertEquals(3, StreakCalculator.bestStreak(bridged, goalSteps = 10_000))
        // Two missed days in the same block break the run.
        val broken = mapOf(14L to 10_000L, 15L to 10_000L, 18L to 10_000L)
        assertEquals(2, StreakCalculator.bestStreak(broken, goalSteps = 10_000))
    }

    @Test
    fun rollingSevenDayTotalJustBelowAndAtThreshold() {
        val below = (10L..15L).associateWith { 10_000L } + (16L to 9_999L)
        assertEquals(69_999L, Achievements.maxRollingWindowSteps(below))
        assertFalse("week_70k" in earned(inputs(dailyStepsByDay = below)))
        val at = (10L..16L).associateWith { 10_000L }
        assertEquals(70_000L, Achievements.maxRollingWindowSteps(at))
        assertTrue("week_70k" in earned(inputs(dailyStepsByDay = at)))
    }

    @Test
    fun rollingWindowExcludesDaysOlderThanSevenDaySpan() {
        // Day 7 still sees day 1, day 8 no longer does.
        val inside = mapOf(1L to 35_000L, 7L to 35_000L)
        assertEquals(70_000L, Achievements.maxRollingWindowSteps(inside))
        assertTrue("week_70k" in earned(inputs(dailyStepsByDay = inside)))
        val outside = mapOf(1L to 35_000L, 8L to 35_000L)
        assertEquals(35_000L, Achievements.maxRollingWindowSteps(outside))
        assertFalse("week_70k" in earned(inputs(dailyStepsByDay = outside)))
    }

    @Test
    fun rollingWindowCountsAnyWindowInHistoryNotOnlyLatestWeek() {
        val days = (1L..7L).associateWith { 10_000L } +
            mapOf(20L to 1_000L, 21L to 1_000L, 22L to 1_000L)
        assertTrue("week_70k" in earned(inputs(dailyStepsByDay = days)))
    }

    @Test
    fun consistencyFiveGoalDaysInSevenUnlocks() {
        val five = (1L..5L).associateWith { 10_000L }
        assertEquals(5, Achievements.maxGoalDaysInWindow(five, goalSteps = 10_000))
        assertTrue("goal_5_in_7" in earned(inputs(dailyStepsByDay = five)))
        val four = (1L..4L).associateWith { 10_000L }
        assertEquals(4, Achievements.maxGoalDaysInWindow(four, goalSteps = 10_000))
        assertFalse("goal_5_in_7" in earned(inputs(dailyStepsByDay = four)))
    }

    @Test
    fun consistencyFiveGoalDaysSpreadOverEightDaysDoesNotUnlock() {
        // Five goal days in total, but every 7 day window holds at
        // most four of them (1..7 has 1,3,5,7 and 2..8 has 3,5,7,8).
        val days = listOf(1L, 3L, 5L, 7L, 8L).associateWith { 10_000L }
        assertEquals(4, Achievements.maxGoalDaysInWindow(days, goalSteps = 10_000))
        assertFalse("goal_5_in_7" in earned(inputs(dailyStepsByDay = days)))
    }

    @Test
    fun consistencyWindowBoundaryIncludesSeventhDay() {
        val days = listOf(1L, 2L, 3L, 4L, 7L).associateWith { 10_000L }
        assertEquals(5, Achievements.maxGoalDaysInWindow(days, goalSteps = 10_000))
        assertTrue("goal_5_in_7" in earned(inputs(dailyStepsByDay = days)))
    }

    @Test
    fun consistencyRespectsGoalAndNonPositiveGoalCountsNothing() {
        val days = (1L..5L).associateWith { 9_000L }
        assertEquals(0, Achievements.maxGoalDaysInWindow(days, goalSteps = 10_000))
        assertFalse("goal_5_in_7" in earned(inputs(dailyStepsByDay = days)))
        assertEquals(5, Achievements.maxGoalDaysInWindow(days, goalSteps = 9_000))
        assertTrue("goal_5_in_7" in earned(inputs(dailyStepsByDay = days, goalSteps = 9_000)))
        assertEquals(0, Achievements.maxGoalDaysInWindow(days, goalSteps = 0))
        assertEquals(0f, progress(inputs(dailyStepsByDay = days, goalSteps = 0), "goal_5_in_7").fraction, 0.0001f)
    }

    @Test
    fun lifetimeStepsOneMillionJustBelowAndAt() {
        val below = earned(inputs(totalSteps = 999_999L))
        assertTrue("first_steps" in below)
        assertFalse("steps_1m" in below)
        val at = earned(inputs(totalSteps = 1_000_000L))
        assertTrue("steps_1m" in at)
        assertEquals(1_000_000.0, progress(inputs(totalSteps = 1_000_000L), "steps_1m").target, 0.0)
    }

    @Test
    fun lifetimeStepsDerivedFromDailyMapSum() {
        val days = (1L..100L).associateWith { 10_000L }
        val scored = inputs(dailyStepsByDay = days)
        assertTrue("steps_1m" in earned(scored))
        assertEquals(1_000_000.0, progress(scored, "steps_1m").current, 0.0)
    }

    @Test
    fun marathonDistanceFromStepsTimesStride() {
        val below = inputs(totalSteps = 42_199L, strideMeters = 1.0f)
        assertEquals(42_199.0, Achievements.lifetimeDistanceMeters(below), 0.0)
        assertFalse("km_42_2" in earned(below))
        val at = inputs(totalSteps = 42_200L, strideMeters = 1.0f)
        assertTrue("km_42_2" in earned(at))
        // Default stride 0.74 m: 57.028 steps cover 42,2 km.
        val defaultStride = inputs(totalSteps = 57_028L)
        assertEquals(42_200.72, Achievements.lifetimeDistanceMeters(defaultStride), 1.0)
        assertTrue("km_42_2" in earned(defaultStride))
    }

    @Test
    fun lifetimeDistanceKeepsGpsKmBadgesAndExplicitOverrideWins() {
        val gpsOnly = inputs(totalDistanceKm = 100.0)
        assertTrue("km_100" in earned(gpsOnly))
        assertEquals(1.0f, progress(gpsOnly, "km_100").fraction, 0.0001f)
        // Step based distance can also carry the km badges.
        assertTrue("km_10" in earned(inputs(totalSteps = 10_000L, strideMeters = 1.0f)))
        // An explicit lifetime distance overrides the derived one.
        val explicit = inputs(
            totalSteps = 100_000L,
            strideMeters = 1.0f,
            lifetimeDistanceMeters = 5_000.0,
        )
        assertEquals(5_000.0, Achievements.lifetimeDistanceMeters(explicit), 0.0)
        assertFalse("km_10" in earned(explicit))
    }

    @Test
    fun walkCountTiersFromWalksListAndScalarFallback() {
        val walks99 = List(99) { Achievements.WalkSummary(1_000.0, 600L) }
        val below = earned(inputs(walks = walks99))
        assertTrue("first_walk" in below)
        assertTrue("walks_50" in below)
        assertFalse("walks_100" in below)
        val walks100 = List(100) { Achievements.WalkSummary(1_000.0, 600L) }
        assertTrue("walks_100" in earned(inputs(walks = walks100)))
        // Scalar only call sites keep the old behaviour.
        assertTrue("walks_10" in earned(inputs(workoutCount = 10)))
        assertTrue("first_walk" in earned(inputs(workoutCount = 1)))
    }

    @Test
    fun singleWalkDistanceTiersJustBelowAndAt() {
        fun walked(meters: Double) =
            earned(inputs(walks = listOf(Achievements.WalkSummary(meters, 600L))))
        assertFalse("walk_5km" in walked(4_999.0))
        assertTrue("walk_5km" in walked(5_000.0))
        assertFalse("long_walk" in walked(5_000.0))
        assertTrue("long_walk" in walked(10_000.0))
        assertFalse("walk_21_1km" in walked(21_099.0))
        assertTrue("walk_21_1km" in walked(21_100.0))
        assertFalse("walk_42_2km" in walked(42_199.0))
        assertTrue("walk_42_2km" in walked(42_200.0))
        // Scalar longest walk fallback still feeds the tiers.
        assertTrue("walk_5km" in earned(inputs(longestWorkoutMeters = 5_000.0)))
    }

    @Test
    fun longestWalkDurationTiersFromWalksAndScalarFallback() {
        fun walked(seconds: Long) =
            earned(inputs(walks = listOf(Achievements.WalkSummary(1_000.0, seconds))))
        assertFalse("walk_1h" in walked(3_599L))
        assertTrue("walk_1h" in walked(3_600L))
        assertFalse("walk_2h" in walked(3_600L))
        assertTrue("walk_2h" in walked(7_200L))
        val hourWalk = inputs(walks = listOf(Achievements.WalkSummary(1_000.0, 3_600L)))
        assertEquals(3_600.0, progress(hourWalk, "walk_1h").current, 0.0)
        assertEquals(3_600.0, progress(hourWalk, "walk_1h").target, 0.0)
        // Scalar longest duration fallback when no walks are passed.
        assertTrue("walk_1h" in earned(inputs(longestWorkoutSeconds = 3_600L)))
        assertFalse("walk_2h" in earned(inputs(longestWorkoutSeconds = 3_600L)))
    }

    @Test
    fun progressFractionsAreMonotonicClampedAndCarryValues() {
        val half = progress(inputs(bestDaySteps = 10_000L), "day_20k")
        assertEquals(10_000.0, half.current, 0.0)
        assertEquals(20_000.0, half.target, 0.0)
        assertFalse(half.unlocked)
        assertEquals(0.5f, half.fraction, 0.0001f)
        val threeQuarters = progress(inputs(bestDaySteps = 15_000L), "day_20k")
        assertEquals(0.75f, threeQuarters.fraction, 0.0001f)
        assertTrue(threeQuarters.fraction > half.fraction)
        val over = progress(inputs(bestDaySteps = 60_000L), "day_50k")
        assertTrue(over.unlocked)
        assertEquals(60_000.0, over.current, 0.0)
        assertEquals(1.0f, over.fraction, 0.0001f)
        val marathonHalf = progress(inputs(totalSteps = 21_100L, strideMeters = 1.0f), "km_42_2")
        assertEquals(21_100.0, marathonHalf.current, 0.0)
        assertEquals(0.5f, marathonHalf.fraction, 0.0001f)
        assertFalse(marathonHalf.unlocked)
    }

    @Test
    fun progressForUnknownIdIsNullAndEmptyHistoryIsAllZero() {
        assertTrue(Achievements.progressFor(inputs(), "no_such_badge") == null)
        val all = Achievements.progressFor(inputs())
        assertEquals(Achievements.allBadges.size, all.size)
        assertTrue(all.all { !it.unlocked && it.fraction == 0f && it.current == 0.0 })
        // Negative aggregates clamp to zero progress, never negative.
        val negative = inputs(totalSteps = -5L, bestDaySteps = -1L, totalDistanceKm = -3.0)
        assertEquals(0f, progress(negative, "first_steps").fraction, 0.0001f)
        assertFalse(progress(negative, "first_steps").unlocked)
        assertEquals(0f, progress(negative, "day_10k").fraction, 0.0001f)
        assertEquals(0f, progress(negative, "km_10").fraction, 0.0001f)
    }

    @Test
    fun earnedBadgesMatchesUnlockedProgressForRichInput() {
        val days = (1L..7L).associateWith { 10_000L }
        val rich = inputs(
            totalSteps = 70_000L,
            dailyStepsByDay = days,
            walks = List(12) { Achievements.WalkSummary(12_000.0, 7_200L) },
            breakCount = 10,
            photoMarkerCount = 1,
            hasNightWalk = true,
        )
        val scored = earned(rich)
        assertTrue("week_70k" in scored)
        assertTrue("goal_5_in_7" in scored)
        assertTrue("walks_10" in scored)
        assertTrue("long_walk" in scored)
        assertTrue("walk_2h" in scored)
        val unlockedIds = Achievements.progressFor(rich)
            .filter { it.unlocked }
            .map { it.id }
            .toSet()
        assertEquals(unlockedIds, scored)
    }

    @Test
    fun freezesEarnedPerSevenDayBestStreakCappedAtThree() {
        assertEquals(0, Achievements.freezesEarned(-14))
        assertEquals(0, Achievements.freezesEarned(0))
        assertEquals(0, Achievements.freezesEarned(6))
        assertEquals(1, Achievements.freezesEarned(7))
        assertEquals(1, Achievements.freezesEarned(13))
        assertEquals(2, Achievements.freezesEarned(14))
        assertEquals(2, Achievements.freezesEarned(20))
        assertEquals(3, Achievements.freezesEarned(21))
        assertEquals(3, Achievements.freezesEarned(100))
        assertEquals(3, Achievements.MAX_EARNED_FREEZES)
        // Inputs overload uses the effective best streak.
        assertEquals(2, Achievements.freezesEarned(inputs(streakDays = 14)))
        val bridgedWeek = inputs(
            dailyStepsByDay = mapOf(
                1L to 10_000L, 2L to 10_000L, 3L to 10_000L,
                5L to 10_000L, 6L to 10_000L, 7L to 10_000L, 8L to 10_000L,
            ),
            restDays = setOf(4L),
        )
        assertEquals(7, Achievements.bestStreakDays(bridgedWeek))
        assertEquals(1, Achievements.freezesEarned(bridgedWeek))
    }
}
