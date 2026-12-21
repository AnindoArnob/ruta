package com.omersusin.ruta.data.export

import com.omersusin.ruta.data.db.DailyStepsEntity
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import kotlin.math.roundToLong

/**
 * Reads daily step totals from a Google Takeout export of Google Fit.
 *
 * Takeout ships a zip containing "Fit/Daily Activity Metrics/Daily
 * Activity Metrics.csv" (Date, Steps, Distance, ...). Both the CSV on
 * its own and the untouched Takeout zip are accepted. Only the Date
 * and Steps columns are used; rows without a readable ISO date or a
 * non-negative step count are skipped, and duplicate dates keep the
 * highest value.
 *
 * ponytail: Google Fit daily activity CSV only. Add other Takeout
 * health exports (sleep, weight, workouts) if the owner wants them.
 */
object GoogleTakeout {

    // A century of daily rows is a few KB; the cap keeps a hostile zip
    // entry from pulling an unbounded CSV into memory.
    private const val MAX_CSV_BYTES = 16 * 1024 * 1024
    private const val MAX_CSV_ENTRIES = 500

    fun parseDailyActivityCsv(
        text: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<DailyStepsEntity> {
        val rows = parseCsv(text)
        val headerIndex = rows.indexOfFirst { row ->
            row.any(::isDateHeader) && row.any(::isStepsHeader)
        }
        if (headerIndex < 0) {
            throw IllegalArgumentException(
                "Not a Google Fit daily activity file: no Date and Steps columns",
            )
        }
        val header = rows[headerIndex]
        val dateCol = header.indexOfFirst(::isDateHeader)
        val stepsCol = header.indexOfFirst(::isStepsHeader)
        val days = sortedMapOf<Long, DailyStepsEntity>()
        for (row in rows.subList(headerIndex + 1, rows.size)) {
            val rawDate = row.getOrNull(dateCol)?.trim().orEmpty()
            if (rawDate.length < 10) continue
            val date = try {
                LocalDate.parse(rawDate.substring(0, 10))
            } catch (error: DateTimeParseException) {
                continue
            }
            if (date.year !in 2000..2100) continue
            val rawSteps = row.getOrNull(stepsCol)?.trim().orEmpty()
                .replace(",", "").replace(" ", "")
            val steps = rawSteps.toLongOrNull()
                ?: rawSteps.toDoubleOrNull()?.takeIf { it.isFinite() }?.roundToLong()
            if (steps == null || steps < 0L) continue
            keepHigher(
                days,
                DailyStepsEntity(
                    epochDay = date.toEpochDay(),
                    steps = steps,
                    updatedAtMillis = nowMillis,
                ),
            )
        }
        if (days.isEmpty()) {
            throw IllegalArgumentException("No daily steps found in this Google Takeout export")
        }
        return days.values.toList()
    }

    /**
     * Scans every CSV entry in a Takeout zip and keeps the days found in
     * those that have Date and Steps columns. Other Takeout files are
     * ignored.
     */
    fun parseTakeoutZip(
        file: File,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<DailyStepsEntity> {
        val days = sortedMapOf<Long, DailyStepsEntity>()
        ZipFile(file).use { zip ->
            var scanned = 0
            val entries = zip.entries()
            while (entries.hasMoreElements() && scanned < MAX_CSV_ENTRIES) {
                val entry = entries.nextElement()
                if (entry.isDirectory || !entry.name.lowercase().endsWith(".csv")) continue
                scanned++
                val text = readBounded(zip, entry) ?: continue
                val parsed = try {
                    parseDailyActivityCsv(text, nowMillis)
                } catch (error: IllegalArgumentException) {
                    continue
                }
                parsed.forEach { keepHigher(days, it) }
            }
        }
        if (days.isEmpty()) {
            throw IllegalArgumentException(
                "No Google Fit daily activity CSV with Date and Steps columns found in this zip",
            )
        }
        return days.values.toList()
    }

    /**
     * Adds Takeout days to existing Ruta days without ever lowering a
     * day: missing days are added, higher Takeout counts replace lower
     * ones, and manual-correction flags on existing days are kept.
     */
    fun mergeDailySteps(
        existing: List<DailyStepsEntity>,
        imported: List<DailyStepsEntity>,
    ): List<DailyStepsEntity> {
        val byDay = existing.associateBy { it.epochDay }.toMutableMap()
        imported.forEach { incoming ->
            val current = byDay[incoming.epochDay]
            if (current == null) {
                byDay[incoming.epochDay] = incoming
            } else if (incoming.steps > current.steps) {
                byDay[incoming.epochDay] = current.copy(
                    steps = incoming.steps,
                    updatedAtMillis = incoming.updatedAtMillis,
                )
            }
        }
        return byDay.values.sortedBy { it.epochDay }
    }

    private fun keepHigher(days: MutableMap<Long, DailyStepsEntity>, day: DailyStepsEntity) {
        val current = days[day.epochDay]
        if (current == null || day.steps > current.steps) days[day.epochDay] = day
    }

    private fun readBounded(zip: ZipFile, entry: ZipEntry): String? {
        zip.getInputStream(entry).use { input ->
            val bytes = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                bytes.write(buffer, 0, read)
                if (bytes.size() > MAX_CSV_BYTES) return null
            }
            return bytes.toString(Charsets.UTF_8.name())
        }
    }

    private fun isDateHeader(cell: String): Boolean {
        val header = normalizeHeader(cell)
        return header == "date" || header == "day"
    }

    private fun isStepsHeader(cell: String): Boolean {
        val header = normalizeHeader(cell)
        return header == "steps" || header == "step count" || header == "steps count" ||
            header == "total steps"
    }

    private fun normalizeHeader(cell: String): String =
        cell.trim().lowercase().replace(Regex("[\\s_]+"), " ")

    /** Plain RFC 4180 reader: quoted fields, doubled quotes, CRLF or LF. */
    private fun parseCsv(text: String): List<List<String>> {
        val source = text.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var index = 0
        while (index < source.length) {
            val char = source[index]
            when {
                inQuotes && char == '"' && index + 1 < source.length && source[index + 1] == '"' -> {
                    field.append('"')
                    index++
                }
                inQuotes && char == '"' -> inQuotes = false
                inQuotes -> field.append(char)
                char == '"' -> inQuotes = true
                char == ',' -> {
                    row.add(field.toString())
                    field.clear()
                }
                char == '\n' || char == '\r' -> {
                    if (char == '\r' && index + 1 < source.length && source[index + 1] == '\n') index++
                    row.add(field.toString())
                    field.clear()
                    if (row.any { it.isNotBlank() }) rows.add(row)
                    row = mutableListOf()
                }
                else -> field.append(char)
            }
            index++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            if (row.any { it.isNotBlank() }) rows.add(row)
        }
        return rows
    }
}
