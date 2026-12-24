package com.omersusin.ruta

import com.omersusin.ruta.service.HourlyReminderScheduler
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class BatteryPolicyTest {

    private val utc = ZoneOffset.UTC

    private fun triggerTime(now: LocalDateTime): LocalDateTime =
        LocalDateTime.ofInstant(
            Instant.ofEpochMilli(HourlyReminderScheduler.computeNextTriggerMillis(now, utc)),
            utc,
        )

    @Test
    fun beforeActiveWindowSchedulesFirstDaytimeHour() {
        val now = LocalDateTime.of(2026, 12, 24, 6, 30)
        assertEquals(LocalDateTime.of(2026, 12, 24, 10, 2), triggerTime(now))
    }

    @Test
    fun insideActiveWindowBeforeMinuteTwoUsesCurrentHour() {
        val now = LocalDateTime.of(2026, 12, 24, 14, 0)
        assertEquals(LocalDateTime.of(2026, 12, 24, 14, 2), triggerTime(now))
    }

    @Test
    fun insideActiveWindowAfterMinuteTwoUsesNextHour() {
        val now = LocalDateTime.of(2026, 12, 24, 14, 5)
        assertEquals(LocalDateTime.of(2026, 12, 24, 15, 2), triggerTime(now))
    }

    @Test
    fun lastTriggerHourBeforeMinuteTwoStillFiresToday() {
        val now = LocalDateTime.of(2026, 12, 24, 21, 1)
        assertEquals(LocalDateTime.of(2026, 12, 24, 21, 2), triggerTime(now))
    }

    @Test
    fun afterLastTriggerHourSkipsOvernightToNextMorning() {
        val atCutoff = LocalDateTime.of(2026, 12, 24, 21, 2)
        val lateNight = LocalDateTime.of(2026, 12, 24, 23, 45)
        assertEquals(LocalDateTime.of(2026, 12, 25, 10, 2), triggerTime(atCutoff))
        assertEquals(LocalDateTime.of(2026, 12, 25, 10, 2), triggerTime(lateNight))
    }
}
