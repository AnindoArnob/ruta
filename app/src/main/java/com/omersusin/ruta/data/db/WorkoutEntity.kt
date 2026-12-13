package com.omersusin.ruta.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One recorded walk. While recording, [endedAtMillis] is null and the
 * totals are only finalized on finish (TODO(checkpoint): persist progress
 * periodically so a process death mid-workout loses less).
 */
@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
    val distanceMeters: Double,
    val durationSeconds: Long,
    val steps: Long,
)

/**
 * A break marker dropped where the walk stopped (auto-detected after
 * 30 s stationary, or by manual pause). [endedAtMillis] stays null while
 * the break is open; duration = ended - started.
 */
@Entity(
    tableName = "break_markers",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["workoutId"])],
)
data class BreakMarkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val latitude: Double,
    val longitude: Double,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
)

/** One accepted GPS fix during a workout, in recording order ([seq]). */
@Entity(
    tableName = "route_points",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["workoutId"])],
)
data class RoutePointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val seq: Int,
    val latitude: Double,
    val longitude: Double,
    val recordedAtMillis: Long,
    val accuracyMeters: Float,
)
