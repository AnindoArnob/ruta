package com.omersusin.ruta

import com.omersusin.ruta.data.AiInsightsClient
import com.omersusin.ruta.data.db.DailyStepsEntity
import com.omersusin.ruta.data.db.WorkoutEntity
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiInsightsClientTest {

    @Test
    fun numbersGrounded_acceptsEnglishDecimalsAndThousands() {
        val payload = """{"avgStepsLast28":8412.5,"distanceKm":1.5,"goalSteps":10000}"""
        assertTrue(
            AiInsightsClient.numbersGrounded(
                "You averaged 8,412.5 steps and walked 1.5 km toward your 10,000 goal.",
                payload,
            ),
        )
    }

    @Test
    fun numbersGrounded_acceptsDecimalCommaFormatting() {
        val payload = """{"avgStepsLast28":8412.5,"goalSteps":10000}"""
        assertTrue(
            AiInsightsClient.numbersGrounded(
                "Average 8.412,5 steps toward 10.000 goal.",
                payload,
            ),
        )
    }

    @Test
    fun numbersGrounded_rejectsInventedLargeNumber() {
        val payload = """{"avgStepsLast28":8412.5,"goalSteps":10000}"""
        assertFalse(
            AiInsightsClient.numbersGrounded(
                "You hit 14,500 steps yesterday.",
                payload,
            ),
        )
    }

    @Test
    fun buildPayloadJson_respectsZoneFor90DayCutoff() {
        val zone = ZoneId.of("Asia/Dhaka")
        val today = LocalDate.of(2026, 12, 23)
        val inside = today.minusDays(90).atStartOfDay(zone).toInstant().toEpochMilli() + 1_000L
        val outside = today.minusDays(90).atStartOfDay(zone).toInstant().toEpochMilli() - 1_000L
        val workouts = listOf(
            WorkoutEntity(
                id = 1, startedAtMillis = inside, endedAtMillis = inside + 60_000L,
                distanceMeters = 1000.0, durationSeconds = 600, steps = 1300,
            ),
            WorkoutEntity(
                id = 2, startedAtMillis = outside, endedAtMillis = outside + 60_000L,
                distanceMeters = 1000.0, durationSeconds = 600, steps = 1300,
            ),
        )
        val json = AiInsightsClient.buildPayloadJson(
            days = listOf(DailyStepsEntity(today.toEpochDay(), 5000, 0L)),
            workouts = workouts,
            goalSteps = 10_000,
            today = today,
            useKm = true,
            zone = zone,
        )
        assertTrue(json.contains("\"workoutCount90d\":1"))
    }
}
