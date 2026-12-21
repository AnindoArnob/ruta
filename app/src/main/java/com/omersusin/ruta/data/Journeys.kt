package com.omersusin.ruta.data

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * Virtual journeys and the monthly challenge: pure functions over
 * distances the caller supplies. No server, no account, nothing leaves
 * the phone, and missed days or slow progress are never framed as
 * failure. This file knows nothing about Room or Android, so the UI
 * owns wiring stored data into the inputs below.
 *
 * Distance source: the primary input is the lifetime distance of
 * finished GPS walks (the same total StatsRepository sums into
 * totalWorkoutsDistanceKm and Achievements turns into km badges).
 * Finished means endedAtMillis is not null, which the DAO query
 * observeFinishedWorkouts already guarantees, so mapping is simply
 * finished walks to WalkInput(startedAtMillis, distanceMeters).
 * A steps and stride estimate is provided as a secondary overload
 * for a future steps only mode. Do not mix both sources for the same
 * figure, because workout steps are also counted in daily steps.
 */
object Journeys {

    private val EPSILON_KM = 1e-9

    data class Milestone(
        val name: String,
        val km: Double,
        /** Short story or fact shown when this stop is next (Extras). */
        val fact: String = "",
    ) {
        init {
            require(name.isNotBlank()) { "Milestone name must not be blank." }
            require(km.isFinite() && km > 0.0) { "Milestone km must be positive." }
        }
    }

    data class JourneyDefinition(
        val id: String,
        val title: String,
        val description: String,
        val totalKm: Double,
        val milestones: List<Milestone>,
    ) {
        init {
            require(id.isNotBlank()) { "Journey id must not be blank." }
            require(title.isNotBlank()) { "Journey title must not be blank." }
            require(totalKm.isFinite() && totalKm > 0.0) {
                "Journey totalKm must be positive."
            }
            require(milestones.all { it.km <= totalKm }) {
                "Milestone km must not exceed totalKm."
            }
            require(
                milestones.zipWithNext().all { (previous, current) ->
                    current.km > previous.km
                },
            ) { "Milestones must be in increasing km order." }
        }
    }

    /**
     * Progress on one journey. [coveredKm] is clamped to the journey
     * length, so over completion shows the finish, never beyond it.
     * [reachedMilestoneCount] counts milestones at or below
     * [coveredKm], [lastReachedMilestone] is the last of those (null
     * before the first), and [nextMilestone] is the first one not yet
     * reached (null once completed).
     */
    data class JourneyProgress(
        val journey: JourneyDefinition,
        val coveredKm: Double,
        val fraction: Double,
        val reachedMilestoneCount: Int,
        val lastReachedMilestone: Milestone?,
        val nextMilestone: Milestone?,
        val nextMilestoneKmRemaining: Double?,
        val remainingKm: Double,
        val completed: Boolean,
    )

    val catalog: List<JourneyDefinition> = listOf(
        JourneyDefinition(
            id = "sehir_turu",
            title = "City loop",
            description = "A short loop around the neighborhood. An easy pace around the park, no rush.",
            totalKm = 10.0,
            milestones = listOf(
                Milestone("Park corner", 2.5, "One lap around the park, a nice distance for a short break."),
                Milestone("Halfway", 5.0, "At the halfway mark the city falls behind and the streets ahead are waiting."),
                Milestone("Last corner", 7.5, "Round the last corner and the loop is nearly done."),
                Milestone("City loop complete", 10.0, "Neighborhood loop done. Home may start to feel close."),
            ),
        ),
        JourneyDefinition(
            id = "maraton_yolu",
            title = "Marathon road",
            description = "Walk the marathon distance at your own pace. Breaks are part of the road.",
            totalKm = 42.2,
            milestones = listOf(
                Milestone("First 10 km", 10.0, "Ten kilometers in your pocket. Your legs are already finding the rhythm."),
                Milestone("Half marathon", 21.1, "Half marathon distance walked. Half the road is behind you."),
                Milestone("30 km stop", 30.0, "At 30 kilometers the wall begins; steps get smaller, pace calms."),
                Milestone("Marathon road complete", 42.2, "42.2 kilometers done. The legendary marathon distance, at your own pace."),
            ),
        ),
        JourneyDefinition(
            id = "kapadokya_yolu",
            title = "Cappadocia road",
            description = "A long, calm road through the valleys. Short walks count toward it too.",
            totalKm = 100.0,
            milestones = listOf(
                Milestone("Fairy chimneys", 25.0, "The fairy chimneys are a UNESCO site; the valleys were carved over millions of years."),
                Milestone("Halfway", 50.0, "Halfway, 50 kilometers. Cappadocia's balloons rise at dawn."),
                Milestone("Sunset stop", 75.0, "Sunset stop. In the valleys the light turns orange."),
                Milestone("Cappadocia complete", 100.0, "100 kilometers done. A finish that feels like Goreme."),
            ),
        ),
        JourneyDefinition(
            id = "turkiye_turu",
            title = "Turkey tour",
            description = "A long dream, like wandering the country step by step. Today's short walk counts as a start too.",
            totalKm = 1000.0,
            milestones = listOf(
                Milestone("First quarter", 250.0, "250 kilometers. A few days' journey on foot."),
                Milestone("Halfway round", 500.0, "500 kilometers. Half the walking distance between Istanbul and Ankara."),
                Milestone("Last quarter", 750.0, "750 kilometers. The last quarter is as long as the start of the road."),
                Milestone("Turkey tour complete", 1000.0, "1000 kilometers done. The width of the country walked, in your pocket."),
            ),
        ),
    )

    fun journeyById(id: String): JourneyDefinition? =
        catalog.firstOrNull { it.id == id }

    fun progress(
        journey: JourneyDefinition,
        cumulativeMeters: Double,
    ): JourneyProgress =
        buildProgress(journey, DistanceUnits.metersToKm(cumulativeMeters))

    fun progressFromKm(
        journey: JourneyDefinition,
        cumulativeKm: Double,
    ): JourneyProgress = buildProgress(journey, cumulativeKm)

    /** Steps only estimate via stride length. Secondary input shape. */
    fun progressForSteps(
        journey: JourneyDefinition,
        totalSteps: Long,
        strideMeters: Float,
    ): JourneyProgress {
        val meters = if (totalSteps <= 0L || !strideMeters.isFinite() || strideMeters <= 0f) {
            0.0
        } else {
            DistanceUnits.estimatedMeters(totalSteps, strideMeters)
        }
        return progress(journey, meters)
    }

    fun progressAll(cumulativeMeters: Double): List<JourneyProgress> =
        catalog.map { progress(it, cumulativeMeters) }

    fun progressAllFromKm(cumulativeKm: Double): List<JourneyProgress> =
        catalog.map { progressFromKm(it, cumulativeKm) }

    fun progressAllForSteps(
        totalSteps: Long,
        strideMeters: Float,
    ): List<JourneyProgress> =
        catalog.map { progressForSteps(it, totalSteps, strideMeters) }

    /**
     * Pattern only custom journey for a later UI and preferences pass.
     * No persistence here. A blank name falls back to a default title
     * instead of failing, while a non positive totalKm is rejected.
     * Auto milestones sit at 25, 50, 75 and 100 percent.
     */
    fun createCustomJourney(
        name: String,
        totalKm: Double,
        id: String? = null,
    ): JourneyDefinition {
        require(totalKm.isFinite() && totalKm > 0.0) {
            "Custom journey totalKm must be positive."
        }
        val title = name.trim().ifBlank { "My journey" }
        val resolvedId = id?.trim()?.takeIf { it.isNotBlank() }
            ?: ("custom_" + slugify(title).ifBlank { "journey" })
        return JourneyDefinition(
            id = resolvedId,
            title = title,
            description = "Your own custom route.",
            totalKm = totalKm,
            milestones = listOf(
                Milestone("First quarter", totalKm * 0.25),
                Milestone("Halfway", totalKm * 0.50),
                Milestone("Last quarter", totalKm * 0.75),
                Milestone("Finish", totalKm),
            ),
        )
    }

    private fun buildProgress(
        journey: JourneyDefinition,
        rawCoveredKm: Double,
    ): JourneyProgress {
        val safeKm = if (rawCoveredKm.isNaN()) 0.0 else rawCoveredKm
        val completed = safeKm > 0.0 && safeKm >= journey.totalKm - EPSILON_KM
        val coveredKm = if (completed) {
            journey.totalKm
        } else {
            safeKm.coerceIn(0.0, journey.totalKm)
        }
        val fraction = (coveredKm / journey.totalKm).coerceIn(0.0, 1.0)
        val reachedMilestoneCount =
            journey.milestones.count { it.km <= coveredKm + EPSILON_KM }
        val lastReachedMilestone = if (reachedMilestoneCount == 0) {
            null
        } else {
            journey.milestones.getOrNull(reachedMilestoneCount - 1)
        }
        val nextMilestone = if (completed) {
            null
        } else {
            journey.milestones.getOrNull(reachedMilestoneCount)
        }
        return JourneyProgress(
            journey = journey,
            coveredKm = coveredKm,
            fraction = fraction,
            reachedMilestoneCount = reachedMilestoneCount,
            lastReachedMilestone = lastReachedMilestone,
            nextMilestone = nextMilestone,
            nextMilestoneKmRemaining = nextMilestone?.let { milestone ->
                (milestone.km - coveredKm).coerceAtLeast(0.0)
            },
            remainingKm = (journey.totalKm - coveredKm).coerceAtLeast(0.0),
            completed = completed,
        )
    }

    private fun slugify(value: String): String {
        val mapped = value.lowercase().map { char ->
            when (char) {
                'ç' -> 'c'
                'ğ' -> 'g'
                'ı' -> 'i'
                'ö' -> 'o'
                'ş' -> 's'
                'ü' -> 'u'
                'â' -> 'a'
                'î' -> 'i'
                'û' -> 'u'
                else -> char
            }
        }.joinToString(separator = "")
        return mapped.replace(Regex("[^a-z0-9]+"), "_").trim('_')
    }
}

/**
 * Monthly distance challenge over finished walks. Primary input is
 * walks with a start time and a distance, matching stored workouts:
 * startedAtMillis decides the month in the given zone and
 * distanceMeters is the finalized distance. A steps estimate over
 * daily epoch days is kept as a secondary overload only.
 */
object MonthlyChallenge {

    const val DEFAULT_TARGET_KM = 100.0

    data class WalkInput(
        val startedAtMillis: Long,
        val distanceMeters: Double,
    )

    /**
     * [coveredKm] is the actual month distance and is not clamped, so
     * exceeding the target stays visible. [fraction] is clamped to
     * 0..1 and [remainingKm] never drops below zero.
     */
    data class MonthlyProgress(
        val yearMonth: YearMonth,
        val coveredKm: Double,
        val targetKm: Double,
        val fraction: Double,
        val remainingKm: Double,
        val completed: Boolean,
    )

    fun monthDistanceKm(
        walks: List<WalkInput>,
        yearMonth: YearMonth,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Double {
        val meters = walks
            .filter { walk ->
                YearMonth.from(Instant.ofEpochMilli(walk.startedAtMillis).atZone(zone)) ==
                    yearMonth
            }
            .sumOf { walk -> safeMeters(walk.distanceMeters) }
        return DistanceUnits.metersToKm(meters)
    }

    fun progressForMonth(
        yearMonth: YearMonth,
        walks: List<WalkInput>,
        zone: ZoneId = ZoneId.systemDefault(),
        targetKm: Double = DEFAULT_TARGET_KM,
    ): MonthlyProgress =
        buildProgress(yearMonth, monthDistanceKm(walks, yearMonth, zone), targetKm)

    /** Steps only month estimate via stride length. Secondary input. */
    fun monthStepsDistanceKm(
        stepsByEpochDay: Map<Long, Long>,
        yearMonth: YearMonth,
        strideMeters: Float,
    ): Double {
        if (!strideMeters.isFinite() || strideMeters <= 0f) return 0.0
        val stepsInMonth = stepsByEpochDay.entries
            .filter { entry ->
                entry.value > 0L &&
                    YearMonth.from(LocalDate.ofEpochDay(entry.key)) == yearMonth
            }
            .sumOf { entry -> entry.value }
        return DistanceUnits.metersToKm(
            DistanceUnits.estimatedMeters(stepsInMonth, strideMeters),
        )
    }

    fun progressForMonthFromSteps(
        yearMonth: YearMonth,
        stepsByEpochDay: Map<Long, Long>,
        strideMeters: Float,
        targetKm: Double = DEFAULT_TARGET_KM,
    ): MonthlyProgress = buildProgress(
        yearMonth,
        monthStepsDistanceKm(stepsByEpochDay, yearMonth, strideMeters),
        targetKm,
    )

    private fun buildProgress(
        yearMonth: YearMonth,
        coveredKmRaw: Double,
        targetKmRaw: Double,
    ): MonthlyProgress {
        val targetKm = if (targetKmRaw.isFinite() && targetKmRaw > 0.0) {
            targetKmRaw
        } else {
            DEFAULT_TARGET_KM
        }
        val coveredKm = if (coveredKmRaw.isNaN()) {
            0.0
        } else {
            coveredKmRaw.coerceAtLeast(0.0)
        }
        return MonthlyProgress(
            yearMonth = yearMonth,
            coveredKm = coveredKm,
            targetKm = targetKm,
            fraction = (coveredKm / targetKm).coerceIn(0.0, 1.0),
            remainingKm = (targetKm - coveredKm).coerceAtLeast(0.0),
            completed = coveredKm >= targetKm,
        )
    }

    private fun safeMeters(meters: Double): Double =
        if (meters.isFinite() && meters > 0.0) meters else 0.0
}
