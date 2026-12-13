package com.omersusin.ruta.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

// TODO(db): turn exportSchema on and commit schema JSONs before the first
// migration (backup/restore and upgrades depend on disciplined versions).
@Database(
    entities = [
        DailyStepsEntity::class,
        HourlyStepsEntity::class,
        SensorStateEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class RutaDatabase : RoomDatabase() {
    abstract fun dailyStepsDao(): DailyStepsDao
}
