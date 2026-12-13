package com.omersusin.ruta.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// TODO(db): turn exportSchema on and commit schema JSONs before the first
// public release (backup/restore and upgrades depend on disciplined versions).
@Database(
    entities = [
        DailyStepsEntity::class,
        HourlyStepsEntity::class,
        SensorStateEntity::class,
        WorkoutEntity::class,
        RoutePointEntity::class,
        BreakMarkerEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class RutaDatabase : RoomDatabase() {
    abstract fun dailyStepsDao(): DailyStepsDao
    abstract fun workoutDao(): WorkoutDao

    companion object {
        /** v1 -> v2: workout recording tables (see WorkoutEntity.kt). */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `workouts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`startedAtMillis` INTEGER NOT NULL, `endedAtMillis` INTEGER, " +
                        "`distanceMeters` REAL NOT NULL, `durationSeconds` INTEGER NOT NULL, " +
                        "`steps` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `route_points` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`workoutId` INTEGER NOT NULL, `seq` INTEGER NOT NULL, " +
                        "`latitude` REAL NOT NULL, `longitude` REAL NOT NULL, " +
                        "`recordedAtMillis` INTEGER NOT NULL, `accuracyMeters` REAL NOT NULL, " +
                        "FOREIGN KEY(`workoutId`) REFERENCES `workouts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_route_points_workoutId` ON `route_points` (`workoutId`)",
                )
            }
        }

        /** v2 -> v3: break markers dropped where a walk stopped. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `break_markers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`workoutId` INTEGER NOT NULL, `latitude` REAL NOT NULL, `longitude` REAL NOT NULL, " +
                        "`startedAtMillis` INTEGER NOT NULL, `endedAtMillis` INTEGER, " +
                        "FOREIGN KEY(`workoutId`) REFERENCES `workouts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_break_markers_workoutId` ON `break_markers` (`workoutId`)",
                )
            }
        }
    }
}
