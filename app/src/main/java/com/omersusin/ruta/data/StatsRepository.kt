package com.omersusin.ruta.data

import com.omersusin.ruta.data.db.RoutePointEntity
import com.omersusin.ruta.data.db.RutaDatabase
import com.omersusin.ruta.data.db.WorkoutEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Aggregated lifetime stats + records + earned badges (all local). */
data class StatsSnapshot(
    val totalSteps: Long,
    val totalWorkoutsDistanceKm: Double,
    val workoutCount: Int,
    val bestDaySteps: Long,
    val longestWorkoutMeters: Double,
    val longestWorkoutSeconds: Long,
    val streakDays: Int,
    val totalBreaks: Int,
    val photoMarkers: Int,
    val earnedBadgeIds: Set<String>,
    val latestWorkout: WorkoutEntity?,
)

class StatsRepository(private val database: RutaDatabase) {
    private val dailyDao = database.dailyStepsDao()
    private val workoutDao = database.workoutDao()

    /** [goalSteps] is snapshotted per collection; recompute when it changes. */
    fun observeStats(
        goalSteps: Int,
        restDays: Set<Long> = emptySet(),
    ): Flow<StatsSnapshot> = combine(
        dailyDao.observeAllDays(),
        workoutDao.observeFinishedWorkouts(),
        workoutDao.observeBreakCount(),
        workoutDao.observePhotoMarkerCount(),
    ) { days, workouts, breaks, photos ->
        val totalSteps = days.sumOf { it.steps }
        val totalKm = workouts.sumOf { it.distanceMeters } / 1000.0
        val bestDay = days.maxOfOrNull { it.steps } ?: 0L
        val longestWorkout = workouts.maxByOrNull { it.distanceMeters }
        val today = LocalDate.now().toEpochDay()
        val streak = StreakCalculator.currentStreak(
            stepsByDay = days.associate { it.epochDay to it.steps },
            todayEpochDay = today,
            goalSteps = goalSteps,
            restDays = restDays,
        )
        val hasNightWalk = workouts.any { workout ->
            val hour = Instant.ofEpochMilli(workout.startedAtMillis)
                .atZone(ZoneId.systemDefault()).hour
            hour >= 22 || hour < 5
        }
        val inputs = Achievements.Inputs(
            totalSteps = totalSteps,
            totalDistanceKm = totalKm,
            bestDaySteps = bestDay,
            workoutCount = workouts.size,
            longestWorkoutMeters = longestWorkout?.distanceMeters ?: 0.0,
            streakDays = streak,
            breakCount = breaks,
            photoMarkerCount = photos,
            hasNightWalk = hasNightWalk,
        )
        StatsSnapshot(
            totalSteps = totalSteps,
            totalWorkoutsDistanceKm = totalKm,
            workoutCount = workouts.size,
            bestDaySteps = bestDay,
            longestWorkoutMeters = longestWorkout?.distanceMeters ?: 0.0,
            longestWorkoutSeconds = longestWorkout?.durationSeconds ?: 0L,
            streakDays = streak,
            totalBreaks = breaks,
            photoMarkers = photos,
            earnedBadgeIds = Achievements.earnedBadges(inputs),
            latestWorkout = workouts.firstOrNull(),
        )
    }
}
