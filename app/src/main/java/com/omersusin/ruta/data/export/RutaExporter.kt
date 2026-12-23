package com.omersusin.ruta.data.export

import com.omersusin.ruta.data.db.BreakMarkerEntity
import com.omersusin.ruta.data.db.DailyStepsEntity
import com.omersusin.ruta.data.db.HourlyStepsEntity
import com.omersusin.ruta.data.db.RoutePointEntity
import com.omersusin.ruta.data.db.WorkoutEntity
import java.time.Instant
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

/** One workout with its points and markers, as carried by a backup. */
data class BackupWorkout(
    val workout: WorkoutEntity,
    val points: List<RoutePointEntity>,
    val markers: List<BreakMarkerEntity>,
)

/** Parsed Ruta JSON backup (supports "ruta-backup" v1 and v2). */
data class BackupData(
    val days: List<DailyStepsEntity>,
    val workouts: List<BackupWorkout>,
    val hourlySteps: List<HourlyStepsEntity> = emptyList(),
)

/**
 * Human-readable exports + full backup. CSV/GPX are deliberately plain
 * so they stay useful in a spreadsheet/map tool years later; the JSON
 * backup carries no photo paths (photos stay on the device).
 */
object RutaExporter {

    private fun escapeXml(value: String): String =
        value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

    private fun optNullableFiniteFloat(obj: JSONObject, key: String): Float? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val value = obj.optDouble(key, Double.NaN)
        return if (value.isFinite()) value.toFloat() else null
    }

    private fun optNullableString(obj: JSONObject, key: String): String? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return obj.optString(key).takeIf { it.isNotEmpty() }
    }

    fun dailyStepsCsv(days: List<DailyStepsEntity>): String {
        val lines = mutableListOf("date,epochDay,steps")
        days.sortedBy { it.epochDay }.forEach { day ->
            lines += "${LocalDate.ofEpochDay(day.epochDay)},${day.epochDay},${day.steps}"
        }
        return lines.joinToString("\n") + "\n"
    }

    fun workoutGpx(workout: WorkoutEntity, points: List<RoutePointEntity>): String {
        val startDate = Instant.ofEpochMilli(workout.startedAtMillis).toString()
        val trackName = escapeXml(workout.title?.takeIf { it.isNotBlank() } ?: "Ruta walk $startDate")
        val builder = StringBuilder()
        builder.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        builder.append("<gpx version=\"1.1\" creator=\"Ruta\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n")
        builder.append(" <trk><name>").append(trackName).append("</name><type>walking</type>\n")
        builder.append("  <trkseg>\n")
        points.sortedBy { it.seq }.forEach { point ->
            builder.append("   <trkpt lat=\"").append(point.latitude)
                .append("\" lon=\"").append(point.longitude).append("\">")
                .append("<time>").append(Instant.ofEpochMilli(point.recordedAtMillis))
                .append("</time></trkpt>\n")
        }
        builder.append("  </trkseg>\n </trk>\n</gpx>\n")
        return builder.toString()
    }

    /**
     * KML for Google My Maps / Earth (Google Maps itself imports KML,
     * not GPX). Coordinates are "longitude,latitude,altitude".
     */
    fun workoutKml(workout: WorkoutEntity, points: List<RoutePointEntity>): String {
        val startDate = Instant.ofEpochMilli(workout.startedAtMillis).toString()
        val trackName = escapeXml(workout.title?.takeIf { it.isNotBlank() } ?: "Ruta walk $startDate")
        val coordinates = points.sortedBy { it.seq }.joinToString(" ") { point ->
            "${point.longitude},${point.latitude},0"
        }
        return """
<?xml version="1.0" encoding="UTF-8"?>
<kml xmlns="http://www.opengis.net/kml/2.2">
 <Document>
  <name>$trackName</name>
  <Placemark>
   <name>$trackName</name>
   <LineString>
    <tessellate>1</tessellate>
    <coordinates>$coordinates</coordinates>
   </LineString>
  </Placemark>
 </Document>
</kml>
""".trimIndent() + "\n"
    }

    fun backupJson(
        days: List<DailyStepsEntity>,
        workouts: List<BackupWorkout>,
        exportedAtMillis: Long,
        hourlySteps: List<HourlyStepsEntity> = emptyList(),
    ): String {
        val root = JSONObject()
        root.put("format", "ruta-backup")
        root.put("version", 2)
        root.put("exportedAtMillis", exportedAtMillis)

        val daysArray = JSONArray()
        days.sortedBy { it.epochDay }.forEach { day ->
            daysArray.put(
                JSONObject()
                    .put("epochDay", day.epochDay)
                    .put("steps", day.steps)
                    .put("updatedAtMillis", day.updatedAtMillis)
                    .put("manuallyCorrected", day.manuallyCorrected),
            )
        }
        root.put("dailySteps", daysArray)

        val hoursArray = JSONArray()
        hourlySteps.sortedWith(compareBy({ it.epochDay }, { it.hourOfDay })).forEach { hour ->
            hoursArray.put(
                JSONObject()
                    .put("epochDay", hour.epochDay)
                    .put("hourOfDay", hour.hourOfDay)
                    .put("steps", hour.steps),
            )
        }
        root.put("hourlySteps", hoursArray)

        val workoutsArray = JSONArray()
        workouts.forEach { backup ->
            val w = backup.workout
            val workoutObject = JSONObject()
                .put("startedAtMillis", w.startedAtMillis)
                .put("endedAtMillis", w.endedAtMillis ?: JSONObject.NULL)
                .put("distanceMeters", if (w.distanceMeters.isFinite()) w.distanceMeters else 0.0)
                .put("durationSeconds", w.durationSeconds)
                .put("totalDurationSeconds", w.totalDurationSeconds)
                .put("steps", w.steps)
                .put("temperatureC", w.temperatureC?.takeIf { it.isFinite() }?.toDouble() ?: JSONObject.NULL)
                .put("humidityPercent", w.humidityPercent ?: JSONObject.NULL)
                .put("windKph", w.windKph?.takeIf { it.isFinite() }?.toDouble() ?: JSONObject.NULL)
                .put("mode", w.mode)
                .put("title", w.title ?: JSONObject.NULL)
                .put("note", w.note ?: JSONObject.NULL)

            val pointsArray = JSONArray()
            backup.points.sortedBy { it.seq }.forEach { point ->
                pointsArray.put(
                    JSONObject()
                        .put("seq", point.seq)
                        .put("latitude", point.latitude)
                        .put("longitude", point.longitude)
                        .put("recordedAtMillis", point.recordedAtMillis)
                        .put("accuracyMeters", if (point.accuracyMeters.isFinite()) point.accuracyMeters.toDouble() else 0.0),
                )
            }
            workoutObject.put("points", pointsArray)

            val markersArray = JSONArray()
            backup.markers.forEach { marker ->
                markersArray.put(
                    JSONObject()
                        .put("kind", marker.kind)
                        .put("latitude", marker.latitude)
                        .put("longitude", marker.longitude)
                        .put("startedAtMillis", marker.startedAtMillis)
                        .put("endedAtMillis", marker.endedAtMillis ?: JSONObject.NULL)
                        .put("note", marker.note ?: JSONObject.NULL),
                )
            }
            workoutObject.put("markers", markersArray)
            workoutsArray.put(workoutObject)
        }
        root.put("workouts", workoutsArray)
        return root.toString()
    }

    /**
     * Parses a v1 or v2 backup. Entities come back with id/workoutId zeroed.
     * Import assigns fresh ids. @throws IllegalArgumentException on any
     * malformed or unsupported input (callers show a friendly message).
     */
    fun parseBackupJson(text: String): BackupData {
        try {
            val root = JSONObject(text)
            val version = root.optInt("version", 0)
            if (root.optString("format") != "ruta-backup" || version !in 1..2) {
                throw IllegalArgumentException("Unsupported backup format")
            }
            val days = mutableListOf<DailyStepsEntity>()
            val daysArray = root.optJSONArray("dailySteps") ?: JSONArray()
            for (i in 0 until daysArray.length()) {
                val day = daysArray.getJSONObject(i)
                val steps = day.getLong("steps")
                if (steps < 0L) throw IllegalArgumentException("Negative step count in backup")
                days += DailyStepsEntity(
                    epochDay = day.getLong("epochDay"),
                    steps = steps,
                    updatedAtMillis = day.optLong("updatedAtMillis", 0L),
                    manuallyCorrected = day.optBoolean("manuallyCorrected", false),
                )
            }
            val hourlySteps = mutableListOf<HourlyStepsEntity>()
            val hoursArray = root.optJSONArray("hourlySteps") ?: JSONArray()
            for (i in 0 until hoursArray.length()) {
                val hour = hoursArray.getJSONObject(i)
                val hourOfDay = hour.getInt("hourOfDay")
                val steps = hour.getLong("steps")
                if (hourOfDay !in 0..23 || steps < 0L) {
                    throw IllegalArgumentException("Invalid hourly step bucket in backup")
                }
                hourlySteps += HourlyStepsEntity(
                    epochDay = hour.getLong("epochDay"),
                    hourOfDay = hourOfDay,
                    steps = steps,
                )
            }
            val workouts = mutableListOf<BackupWorkout>()
            val workoutsArray = root.optJSONArray("workouts") ?: JSONArray()
            for (i in 0 until workoutsArray.length()) {
                val w = workoutsArray.getJSONObject(i)
                val distanceMeters = w.optDouble("distanceMeters", 0.0)
                if (!distanceMeters.isFinite() || distanceMeters < 0.0) {
                    throw IllegalArgumentException("Invalid workout distance in backup")
                }
                val durationSeconds = w.optLong("durationSeconds", 0L).coerceAtLeast(0L)
                val totalDurationSeconds = w.optLong("totalDurationSeconds", 0L).coerceAtLeast(0L)
                val steps = w.optLong("steps", 0L).coerceAtLeast(0L)
                val workout = WorkoutEntity(
                    id = 0,
                    startedAtMillis = w.getLong("startedAtMillis"),
                    endedAtMillis = if (w.isNull("endedAtMillis")) null else w.getLong("endedAtMillis"),
                    distanceMeters = distanceMeters,
                    durationSeconds = durationSeconds,
                    totalDurationSeconds = totalDurationSeconds,
                    steps = steps,
                    temperatureC = optNullableFiniteFloat(w, "temperatureC"),
                    humidityPercent = if (!w.has("humidityPercent") || w.isNull("humidityPercent")) null else w.optInt("humidityPercent"),
                    windKph = optNullableFiniteFloat(w, "windKph"),
                    mode = w.optString("mode", "walk").ifBlank { "walk" },
                    title = optNullableString(w, "title"),
                    note = optNullableString(w, "note"),
                )
                val points = mutableListOf<RoutePointEntity>()
                val pointsArray = w.optJSONArray("points") ?: JSONArray()
                for (j in 0 until pointsArray.length()) {
                    val p = pointsArray.getJSONObject(j)
                    val lat = p.getDouble("latitude")
                    val lon = p.getDouble("longitude")
                    if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                        throw IllegalArgumentException("Invalid route coordinates in backup")
                    }
                    val accuracy = p.optDouble("accuracyMeters", 0.0)
                    points += RoutePointEntity(
                        id = 0,
                        workoutId = 0,
                        seq = p.optInt("seq", j),
                        latitude = lat,
                        longitude = lon,
                        recordedAtMillis = p.optLong("recordedAtMillis", 0L),
                        accuracyMeters = if (accuracy.isFinite()) accuracy.toFloat().coerceAtLeast(0f) else 0f,
                    )
                }
                val markers = mutableListOf<BreakMarkerEntity>()
                val markersArray = w.optJSONArray("markers") ?: JSONArray()
                for (j in 0 until markersArray.length()) {
                    val m = markersArray.getJSONObject(j)
                    val lat = m.getDouble("latitude")
                    val lon = m.getDouble("longitude")
                    if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                        throw IllegalArgumentException("Invalid marker coordinates in backup")
                    }
                    markers += BreakMarkerEntity(
                        id = 0,
                        workoutId = 0,
                        latitude = lat,
                        longitude = lon,
                        startedAtMillis = m.optLong("startedAtMillis", 0L),
                        endedAtMillis = if (!m.has("endedAtMillis") || m.isNull("endedAtMillis")) null else m.getLong("endedAtMillis"),
                        kind = m.optString("kind", "break").ifBlank { "break" },
                        photoPath = null,
                        note = optNullableString(m, "note"),
                    )
                }
                workouts += BackupWorkout(workout, points, markers)
            }
            return BackupData(days, workouts, hourlySteps)
        } catch (e: IllegalArgumentException) {
            throw e
        } catch (e: Exception) {
            throw IllegalArgumentException("Not a valid Ruta backup", e)
        }
    }
}
