package com.omersusin.ruta.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Insert
    suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Query(
        """
        UPDATE workouts
        SET endedAtMillis = :endedAtMillis,
            distanceMeters = :distanceMeters,
            durationSeconds = :durationSeconds,
            steps = :steps
        WHERE id = :workoutId
        """,
    )
    suspend fun finishWorkout(
        workoutId: Long,
        endedAtMillis: Long,
        distanceMeters: Double,
        durationSeconds: Long,
        steps: Long,
    )

    @Query("SELECT * FROM workouts WHERE id = :workoutId")
    fun observeWorkout(workoutId: Long): Flow<WorkoutEntity?>

    @Insert
    suspend fun insertRoutePoint(point: RoutePointEntity)

    @Query("SELECT * FROM route_points WHERE workoutId = :workoutId ORDER BY seq ASC")
    fun observeRoutePoints(workoutId: Long): Flow<List<RoutePointEntity>>

    /**
     * Points of the most recently finished workout — drawn on the home map
     * as "today's / last route" until a newer workout replaces it.
     */
    @Query(
        """
        SELECT * FROM route_points
        WHERE workoutId = (
            SELECT id FROM workouts
            WHERE endedAtMillis IS NOT NULL
            ORDER BY startedAtMillis DESC
            LIMIT 1
        )
        ORDER BY seq ASC
        """,
    )
    fun observeLatestFinishedRoutePoints(): Flow<List<RoutePointEntity>>

    @Insert
    suspend fun insertBreakMarker(marker: BreakMarkerEntity): Long

    @Query("UPDATE break_markers SET endedAtMillis = :endedAtMillis WHERE id = :markerId")
    suspend fun closeBreakMarker(markerId: Long, endedAtMillis: Long)

    @Query(
        """
        UPDATE break_markers SET endedAtMillis = :endedAtMillis
        WHERE workoutId = :workoutId AND endedAtMillis IS NULL
        """,
    )
    suspend fun closeOpenBreakMarkers(workoutId: Long, endedAtMillis: Long)

    @Query("SELECT * FROM break_markers WHERE workoutId = :workoutId ORDER BY startedAtMillis ASC")
    fun observeBreakMarkers(workoutId: Long): Flow<List<BreakMarkerEntity>>

    @Query(
        """
        SELECT * FROM break_markers
        WHERE workoutId = (
            SELECT id FROM workouts
            WHERE endedAtMillis IS NOT NULL
            ORDER BY startedAtMillis DESC
            LIMIT 1
        )
        ORDER BY startedAtMillis ASC
        """,
    )
    fun observeLatestFinishedBreakMarkers(): Flow<List<BreakMarkerEntity>>
}
