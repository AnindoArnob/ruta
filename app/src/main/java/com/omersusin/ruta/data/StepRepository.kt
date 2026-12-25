package com.omersusin.ruta.data

import androidx.room.withTransaction
import com.omersusin.ruta.data.db.DailyStepsEntity
import com.omersusin.ruta.data.db.HourlyStepsEntity
import com.omersusin.ruta.data.db.RutaDatabase
import com.omersusin.ruta.data.db.SensorStateEntity
import com.omersusin.ruta.data.export.GoogleTakeout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Single entry point for step data. Every screen reads from here so the
 * numbers can never disagree between views.
 */
class StepRepository(private val database: RutaDatabase) {

    private val dao = database.dailyStepsDao()

    fun observeTodaySteps(epochDay: Long): Flow<Long> =
        dao.observeDay(epochDay).map { it?.steps ?: 0L }

    /** Today's per-hour step totals for the Stats hourly chart (hourOfDay 0..23). */
    fun observeHourlyForDay(epochDay: Long): Flow<Map<Int, Long>> =
        dao.observeDayHours(epochDay).map { rows ->
            rows.associate { it.hourOfDay to it.steps }
        }

    /**
     * Steps for the 7 days starting at [fromEpochDay] (week strip on the
     * home sheet). Missing days are simply absent from the map.
     */
    /** Last raw sensor value (diagnostics in Settings). */
    fun observeLastRawSensorValue(): Flow<Long?> =
        dao.observeSensorState().map { it?.lastRawValue }

    fun observeWeekSteps(fromEpochDay: Long): Flow<Map<Long, Long>> =
        observeStepsBetween(fromEpochDay, fromEpochDay + 6)

    suspend fun getDayOnce(epochDay: Long): DailyStepsEntity? = dao.getDay(epochDay)

    suspend fun getDaysFromOnce(fromEpochDay: Long): List<DailyStepsEntity> =
        dao.getDaysFromOnce(fromEpochDay)

    suspend fun getAllDaysOnce(): List<DailyStepsEntity> = dao.getAllDaysOnce()

    suspend fun getAllHoursOnce(): List<HourlyStepsEntity> = dao.getAllHoursOnce()

    /** Import days from a backup: existing days are overwritten by file values. */
    suspend fun importDays(days: List<DailyStepsEntity>) {
        database.withTransaction {
            days.forEach { dao.upsertDay(it) }
        }
    }

    /**
     * Imports a full backup (days, hourly buckets, workouts, points, and
     * markers) in one transaction and skips workouts already present by
     * (startedAtMillis, endedAtMillis) so repeated imports stay idempotent.
     * @return Pair(daysUpserted, workoutsInserted).
     */
    suspend fun importBackup(
        backup: com.omersusin.ruta.data.export.BackupData,
    ): Pair<Int, Int> {
        return database.withTransaction {
            val workoutDao = database.workoutDao()
            backup.days.forEach { dao.upsertDay(it) }
            backup.hourlySteps.forEach { dao.upsertHour(it) }
            val existingKeys = workoutDao.getFinishedOnce()
                .mapTo(mutableSetOf()) { it.startedAtMillis to it.endedAtMillis }
            var insertedWorkouts = 0
            backup.workouts.forEach { item ->
                val key = item.workout.startedAtMillis to item.workout.endedAtMillis
                if (!existingKeys.add(key)) return@forEach
                val newId = workoutDao.insertWorkout(item.workout.copy(id = 0))
                if (item.points.isNotEmpty()) {
                    workoutDao.insertRoutePoints(
                        item.points.map { it.copy(id = 0, workoutId = newId) },
                    )
                }
                item.markers.forEach { marker ->
                    workoutDao.insertBreakMarker(
                        marker.copy(id = 0, workoutId = newId, photoPath = null),
                    )
                }
                insertedWorkouts++
            }
            backup.days.size to insertedWorkouts
        }
    }

    /**
     * Imports Google Takeout step days. Never lowers an existing day and
     * keeps its manual-correction flag.
     */
    suspend fun mergeImportedDays(days: List<DailyStepsEntity>) {
        database.withTransaction {
            val existing = dao.getAllDaysOnce()
            val merged = GoogleTakeout.mergeDailySteps(existing, days)
            val before = existing.associate { it.epochDay to it }
            merged.forEach { day ->
                if (before[day.epochDay] != day) dao.upsertDay(day)
            }
        }
    }

    fun observeStepsBetween(fromEpochDay: Long, toEpochDay: Long): Flow<Map<Long, Long>> =
        dao.observeRange(fromEpochDay, toEpochDay)
            .map { rows -> rows.associate { it.epochDay to it.steps } }

    fun observeManualDays(): Flow<Set<Long>> =
        dao.observeManualDays().map { it.toSet() }

    fun observeAllDays(): Flow<List<DailyStepsEntity>> = dao.observeAllDays()

    suspend fun getHourSteps(epochDay: Long, hourOfDay: Int): Long =
        dao.getHour(epochDay, hourOfDay)?.steps ?: 0L

    /**
     * Manual correction for one day (phone left behind, desk treadmill).
     * Sets the day total outright and flags it; later sensor steps add on top.
     */
    suspend fun correctDaySteps(epochDay: Long, steps: Long, nowMillis: Long) {
        database.withTransaction {
            dao.upsertDay(
                DailyStepsEntity(
                    epochDay = epochDay,
                    steps = steps.coerceAtLeast(0L),
                    updatedAtMillis = nowMillis,
                    manuallyCorrected = true,
                ),
            )
        }
    }

    /**
     * Records one sensor reading. The read-modify-write of day total, hour
     * bucket and sensor baseline happens in a single transaction, so a
     * process death can never leave counters half-updated.
     */
    /** @return evaluated result (delta added, persisted baseline, and anomaly flag). */
    suspend fun recordSensorReading(
        rawValue: Long,
        epochDay: Long,
        hourOfDay: Int,
        nowMillis: Long,
        bootCount: Int? = null,
        elapsedSinceBootMillis: Long? = null,
    ): StepDeltaCalculator.StepReadingResult {
        return database.withTransaction {
            val previous = dao.getSensorState()
            val result = StepDeltaCalculator.evaluate(
                previousRaw = previous?.lastRawValue,
                raw = rawValue,
                previousBootCount = previous?.lastBootCount,
                currentBootCount = bootCount,
                previousAtMillis = previous?.lastUpdatedAtMillis,
                nowMillis = nowMillis,
                elapsedSinceBootMillis = elapsedSinceBootMillis,
            )
            val keptStaleBaseline = result.isAnomaly &&
                previous != null &&
                result.nextRawValue == previous.lastRawValue
            dao.upsertSensorState(
                SensorStateEntity(
                    lastRawValue = result.nextRawValue,
                    lastBootCount = bootCount ?: previous?.lastBootCount,
                    lastUpdatedAtMillis = if (keptStaleBaseline) {
                        previous?.lastUpdatedAtMillis ?: nowMillis
                    } else {
                        nowMillis
                    },
                ),
            )
            if (result.delta > 0L) {
                val day = dao.getDay(epochDay)
                dao.upsertDay(
                    DailyStepsEntity(
                        epochDay = epochDay,
                        steps = (day?.steps ?: 0L) + result.delta,
                        updatedAtMillis = nowMillis,
                        manuallyCorrected = day?.manuallyCorrected ?: false,
                    ),
                )
                val hour = dao.getHour(epochDay, hourOfDay)
                dao.upsertHour(
                    HourlyStepsEntity(
                        epochDay = epochDay,
                        hourOfDay = hourOfDay,
                        steps = (hour?.steps ?: 0L) + result.delta,
                    ),
                )
            }
            result
        }
    }
}
