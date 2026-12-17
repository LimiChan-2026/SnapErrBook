package com.cuotiben.domain.review

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderScheduleTest {

    private val zone = ZoneId.of("Asia/Shanghai")
    private val hourMs = 3_600_000L

    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0): Long =
        ZonedDateTime.of(y, m, d, h, min, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun beforeReminderHourDelaysToToday() {
        val now = at(2026, 1, 10, 7, 0)
        assertEquals(hourMs, ReminderSchedule.delayToNext(8, now, zone))
    }

    @Test
    fun afterReminderHourDelaysToTomorrow() {
        val now = at(2026, 1, 10, 9, 0)
        assertEquals(23 * hourMs, ReminderSchedule.delayToNext(8, now, zone))
    }

    @Test
    fun exactlyAtReminderHourWaitsFullDay() {
        val now = at(2026, 1, 10, 8, 0)
        assertEquals(24 * hourMs, ReminderSchedule.delayToNext(8, now, zone))
    }

    @Test
    fun minutesAreRespected() {
        val now = at(2026, 1, 10, 7, 30)
        assertEquals(hourMs / 2, ReminderSchedule.delayToNext(8, now, zone))
    }

    @Test
    fun hourIsClamped() {
        val now = at(2026, 1, 10, 22, 0)
        assertEquals(hourMs, ReminderSchedule.delayToNext(99, now, zone))
    }
}
