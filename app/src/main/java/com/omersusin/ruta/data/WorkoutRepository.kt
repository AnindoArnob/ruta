package com.omersusin.ruta.data

import com.omersusin.ruta.data.db.BreakMarkerEntity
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
        // Finishing closes any still-open break at the finish time.
        workoutDao.closeOpenBreakMarkers(workoutId, endedAtMillis)
        workoutDao.finishWorkout(
            workoutId = workoutId,
            endedAtMillis = endedAtMillis,
            distanceMeters = distanceMeters,
            durationSeconds = durationSeconds,
            steps = steps,
        )
    }

    suspend fun addBreakMarker(
        workoutId: Long,
        latitude: Double,
        longitude: Double,
        startedAtMillis: Long,
    ): Long = workoutDao.insertBreakMarker(
        BreakMarkerEntity(
            workoutId = workoutId,
            latitude = latitude,
            longitude = longitude,
            startedAtMillis = startedAtMillis,
            endedAtMillis = null,
        ),
    )

    suspend fun closeBreakMarker(markerId: Long, endedAtMillis: Long) {
        workoutDao.closeBreakMarker(markerId, endedAtMillis)
    }

    fun observeBreakMarkers(workoutId: Long): Flow<List<BreakMarkerEntity>> =
        workoutDao.observeBreakMarkers(workoutId)

    fun observeLatestFinishedBreakMarkers(): Flow<List<BreakMarkerEntity>> =
        workoutDao.observeLatestFinishedBreakMarkers()

    fun observeWorkout(workoutId: Long): Flow<WorkoutEntity?> =
        workoutDao.observeWorkout(workoutId)

    fun observeRoutePoints(workoutId: Long): Flow<List<RoutePointEntity>> =
        workoutDao.observeRoutePoints(workoutId)

    fun observeLatestFinishedRoutePoints(): Flow<List<RoutePointEntity>> =
        workoutDao.observeLatestFinishedRoutePoints()
}
