package com.omersusin.ruta

import com.omersusin.ruta.data.db.DailyStepsEntity
import com.omersusin.ruta.data.export.GoogleTakeout
import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GoogleTakeoutTest {

    private val now = 1_700_000_000_000L

    private fun day(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).toEpochDay()

    @Test
    fun readsDailyActivityCsvWithBomQuotesAndDuplicates() {
        val csv = "\uFEFFDate,Steps,Distance (m),Calories (kcal)\r\n" +
            "2026-12-14,8412,6200.5,310.2\r\n" +
            "2026-12-15,\"1,234\",900,40\r\n" +
            "2026-12-15,1500,950,45\r\n" +
            "2026-12-16,0,0,0\r\n" +
            "2026-12-17,,,0\r\n" +
            "not-a-date,500,0,0\r\n" +
            "2026-12-18,-20,0,0\r\n"
        val days = GoogleTakeout.parseDailyActivityCsv(csv, now)
        assertEquals(
            listOf(
                DailyStepsEntity(day(2026, 12, 14), 8412, now),
                DailyStepsEntity(day(2026, 12, 15), 1500, now),
                DailyStepsEntity(day(2026, 12, 16), 0, now),
            ),
            days,
        )
    }

    @Test
    fun findsColumnsByHeaderNameNotPosition() {
        val csv = "Steps,Date\n321,2026-01-02\n"
        val days = GoogleTakeout.parseDailyActivityCsv(csv, now)
        assertEquals(listOf(DailyStepsEntity(day(2026, 1, 2), 321, now)), days)
    }

    @Test
    fun rejectsCsvWithoutDateAndStepsColumns() {
        assertThrows(IllegalArgumentException::class.java) {
            GoogleTakeout.parseDailyActivityCsv("name,value\nfoo,1\n", now)
        }
        assertThrows(IllegalArgumentException::class.java) {
            GoogleTakeout.parseDailyActivityCsv("Date,Steps\n", now)
        }
    }

    @Test
    fun readsTakeoutZipAndIgnoresOtherEntries() {
        val dir = Files.createTempDirectory("takeout-zip").toFile()
        val zip = File(dir, "takeout.zip")
        ZipOutputStream(zip.outputStream()).use { out ->
            out.putNextEntry(ZipEntry("Takeout/Fit/All Data/notes.csv"))
            out.write("name,value\nfoo,1\n".toByteArray())
            out.closeEntry()
            out.putNextEntry(ZipEntry("Takeout/Fit/Daily Activity Metrics/Daily Activity Metrics.csv"))
            out.write(
                ("Date,Steps,Distance (m)\n" +
                    "2026-03-01,4100,3000\n" +
                    "2026-03-02,5200,3900\n").toByteArray(),
            )
            out.closeEntry()
            out.putNextEntry(ZipEntry("Takeout/Fit/readme.txt"))
            out.write("hello".toByteArray())
            out.closeEntry()
        }
        val days = GoogleTakeout.parseTakeoutZip(zip, now)
        assertEquals(
            listOf(
                DailyStepsEntity(day(2026, 3, 1), 4100, now),
                DailyStepsEntity(day(2026, 3, 2), 5200, now),
            ),
            days,
        )
    }

    @Test
    fun zipWithoutGoogleFitCsvIsRejected() {
        val dir = Files.createTempDirectory("takeout-zip-empty").toFile()
        val zip = File(dir, "takeout.zip")
        ZipOutputStream(zip.outputStream()).use { out ->
            out.putNextEntry(ZipEntry("Takeout/Chrome/History.json"))
            out.write("{}".toByteArray())
            out.closeEntry()
        }
        assertThrows(IllegalArgumentException::class.java) {
            GoogleTakeout.parseTakeoutZip(zip, now)
        }
    }

    @Test
    fun mergeNeverLowersAnExistingDayAndKeepsManualFlag() {
        val existing = listOf(
            DailyStepsEntity(day(2026, 3, 1), 9000, 111L, manuallyCorrected = true),
            DailyStepsEntity(day(2026, 3, 2), 1000, 222L),
        )
        val imported = listOf(
            DailyStepsEntity(day(2026, 3, 1), 4100, now),
            DailyStepsEntity(day(2026, 3, 2), 5200, now),
            DailyStepsEntity(day(2026, 3, 3), 300, now),
        )
        val merged = GoogleTakeout.mergeDailySteps(existing, imported)
        assertEquals(
            listOf(
                DailyStepsEntity(day(2026, 3, 1), 9000, 111L, manuallyCorrected = true),
                DailyStepsEntity(day(2026, 3, 2), 5200, now),
                DailyStepsEntity(day(2026, 3, 3), 300, now),
            ),
            merged,
        )
    }
}
