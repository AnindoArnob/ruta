package com.omersusin.ruta.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One day's totals — the single source of truth for every screen
 * (design rule: never show different numbers in different views).
 * [epochDay] is `LocalDate.toEpochDay()`.
 */
@Entity(tableName = "daily_steps")
data class DailyStepsEntity(
    @PrimaryKey val epochDay: Long,
    val steps: Long,
    val updatedAtMillis: Long,
    /** True after a manual correction in Stats; sensor adds preserve it. */
    val manuallyCorrected: Boolean = false,
)
