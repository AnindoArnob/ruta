package com.omersusin.ruta.data.db

import androidx.room.Entity

/**
 * Steps per hour bucket. Written together with [DailyStepsEntity] in the
 * same transaction so a future hourly heatmap (v1.1 candidate) needs no
 * migration. Ambient steps are bucketed by the time the sensor reported
 * them, which is when the service was running to receive the event.
 */
@Entity(tableName = "hourly_steps", primaryKeys = ["epochDay", "hourOfDay"])
data class HourlyStepsEntity(
    val epochDay: Long,
    val hourOfDay: Int,
    val steps: Long,
)
