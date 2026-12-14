package com.omersusin.ruta.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.time.TimeRangeFilter
import com.omersusin.ruta.data.db.DailyStepsEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * One-way Health Connect export (P5b): Ruta WRITES daily step totals,
 * never reads. Each day uses a stable clientRecordId and is deleted
 * before re-insert, so re-sending updates instead of double-counting.
 */
object HealthConnectWriter {

    fun client(context: Context): HealthConnectClient? {
        val status = HealthConnectClient.getSdkStatus(context)
        if (status != HealthConnectClient.SDK_AVAILABLE) return null
        return try {
            HealthConnectClient.getOrCreate(context)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun hasWritePermission(context: Context): Boolean {
        val client = client(context) ?: return false
        val granted = client.permissionController.getGrantedPermissions()
        return granted.contains(HealthPermission.getWritePermission(StepsRecord::class))
    }

    /** @return number of days written (0 when unavailable/ungranted). */
    suspend fun writeRecentDays(
        context: Context,
        days: List<DailyStepsEntity>,
        maxDays: Int = 30,
    ): Int {
        val client = client(context) ?: return 0
        if (!hasWritePermission(context)) return 0

        val recent = days.filter { it.steps > 0 }.takeLast(maxDays)
        if (recent.isEmpty()) return 0

        val zone = ZoneId.systemDefault()
        val recordIds = recent.map { "ruta-steps-${it.epochDay}" }
        runCatching {
            client.deleteRecords(
                recordType = StepsRecord::class,
                timeRangeFilter = TimeRangeFilter.between(Instant.MIN, Instant.MAX),
                clientRecordIds = recordIds,
            )
        }

        val records = recent.map { day ->
            val date = LocalDate.ofEpochDay(day.epochDay)
            val start = date.atStartOfDay(zone).toInstant()
            val end = date.plusDays(1).atStartOfDay(zone).toInstant()
            val offset = zone.rules.getOffset(start)
            StepsRecord(
                count = day.steps,
                startTime = start,
                endTime = end,
                startZoneOffset = offset,
                endZoneOffset = offset,
                metadata = Metadata.manualEntry(
                    clientRecordId = "ruta-steps-${day.epochDay}",
                ),
            )
        }
        client.insertRecords(records)
        return records.size
    }
}
