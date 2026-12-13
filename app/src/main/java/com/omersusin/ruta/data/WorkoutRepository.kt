package com.omersusin.ruta.data

import com.omersusin.ruta.data.db.RoutePointEntity
import com.omersusin.ruta.data.db.WorkoutDao
import com.omersusin.ruta.data.db.WorkoutEntity
import kotlinx.coroutines.flow.Flow

/** Workout records and their GPS route points. */
class WorkoutRepository(private val workoutDao: WorkoutDao) {

    suspend fun startWorkout(startedAtMillis: Long): Long =
        workoutDao.insertWorkout(
            WorkoutEntity(
                startedAtMillis = startedAtMillis,
                endedAtMillis = null,
                distanceMeters = 0.0,
                durationSeconds = 0L,
                steps = 0L,
            ),
        )

    suspend fun addRoutePoint(
        workoutId: Long,
        seq: Int,
        latitude: Double,
        longitude: Double,
        recordedAtMillis: Long,
        accuracyMeters: Float,
    ) {
        workoutDao.insertRoutePoint(
            RoutePointEntity(
                workoutId = workoutId,
                seq = seq,
                latitude = latitude,
                longitude = longitude,
                recordedAtMillis = recordedAtMillis,
                accuracyMeters = accuracyMeters,
            ),
        )
    }

    suspend fun finishWorkout(
        workoutId: Long,
        endedAtMillis: Long,
        distanceMeters: Double,
        durationSeconds: Long,
        steps: Long,
    ) {
        workoutDao.finishWorkout(
            workoutId = workoutId,
            endedAtMillis = endedAtMillis,
            distanceMeters = distanceMeters,
            durationSeconds = durationSeconds,
            steps = steps,
        )
    }

    fun observeWorkout(workoutId: Long): Flow<WorkoutEntity?> =
        workoutDao.observeWorkout(workoutId)

    fun observeRoutePoints(workoutId: Long): Flow<List<RoutePointEntity>> =
        workoutDao.observeRoutePoints(workoutId)

    fun observeLatestFinishedRoutePoints(): Flow<List<RoutePointEntity>> =
        workoutDao.observeLatestFinishedRoutePoints()
}
