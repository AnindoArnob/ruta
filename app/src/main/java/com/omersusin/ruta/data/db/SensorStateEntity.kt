package com.omersusin.ruta.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Single-row table holding the last raw TYPE_STEP_COUNTER value.
 * Survives reboot (unlike sensor state) so deltas stay correct across
 * restarts; see [com.omersusin.ruta.data.StepDeltaCalculator].
 */
@Entity(tableName = "sensor_state")
data class SensorStateEntity(
    @PrimaryKey val id: Int = 1,
    val lastRawValue: Long,
    val lastBootCount: Int? = null,
    val lastUpdatedAtMillis: Long? = null,
)
