package com.omersusin.ruta.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyStepsDao {

    @Query("SELECT * FROM daily_steps WHERE epochDay = :epochDay")
    fun observeDay(epochDay: Long): Flow<DailyStepsEntity?>

    @Query("SELECT * FROM daily_steps WHERE epochDay = :epochDay")
    suspend fun getDay(epochDay: Long): DailyStepsEntity?

    @Upsert
    suspend fun upsertDay(entity: DailyStepsEntity)

    @Query("SELECT * FROM hourly_steps WHERE epochDay = :epochDay AND hourOfDay = :hourOfDay")
    suspend fun getHour(epochDay: Long, hourOfDay: Int): HourlyStepsEntity?

    @Upsert
    suspend fun upsertHour(entity: HourlyStepsEntity)

    @Query("SELECT * FROM hourly_steps WHERE epochDay = :epochDay ORDER BY hourOfDay ASC")
    fun observeDayHours(epochDay: Long): Flow<List<HourlyStepsEntity>>

    @Query("SELECT * FROM daily_steps WHERE epochDay BETWEEN :fromEpochDay AND :toEpochDay")
    fun observeRange(fromEpochDay: Long, toEpochDay: Long): Flow<List<DailyStepsEntity>>

    @Query("SELECT * FROM daily_steps ORDER BY epochDay ASC")
    fun observeAllDays(): Flow<List<DailyStepsEntity>>

    @Query("SELECT * FROM daily_steps ORDER BY epochDay ASC")
    suspend fun getAllDaysOnce(): List<DailyStepsEntity>

    @Query("SELECT * FROM daily_steps WHERE epochDay >= :fromEpochDay ORDER BY epochDay ASC")
    suspend fun getDaysFromOnce(fromEpochDay: Long): List<DailyStepsEntity>

    @Query("SELECT * FROM hourly_steps ORDER BY epochDay ASC, hourOfDay ASC")
    suspend fun getAllHoursOnce(): List<HourlyStepsEntity>

    @Query("SELECT epochDay FROM daily_steps WHERE manuallyCorrected = 1")
    fun observeManualDays(): Flow<List<Long>>

    @Query("SELECT * FROM sensor_state WHERE id = 1")
    suspend fun getSensorState(): SensorStateEntity?

    @Query("SELECT * FROM sensor_state WHERE id = 1")
    fun observeSensorState(): Flow<SensorStateEntity?>

    @Upsert
    suspend fun upsertSensorState(entity: SensorStateEntity)
}
