package com.cuotiben.domain.review

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Sm2Test {

    private val now = 1_700_000_000_000L
    private val day = Sm2.DAY_MS

    @Test
    fun firstSuccessfulReviewSchedulesTomorrow() {
        val out = Sm2.apply(Sm2.State(), rating = 5, now = now)
        assertEquals(1, out.state.repetitions)
        assertEquals(1, out.state.intervalDays)
        assertEquals(now + day, out.dueAt)
        assertTrue(out.state.easeFactor > 2.5f)
    }

    @Test
    fun secondSuccessfulReviewSchedulesSixDays() {
        val first = Sm2.apply(Sm2.State(), 5, now)
        val second = Sm2.apply(first.state, 5, first.dueAt)
        assertEquals(2, second.state.repetitions)
        assertEquals(6, second.state.intervalDays)
        assertEquals(first.dueAt + 6 * day, second.dueAt)
    }

    @Test
    fun thirdReviewMultipliesByEaseFactor() {
        var state = Sm2.State()
        var at = now
        repeat(2) {
            val out = Sm2.apply(state, 5, at)
            state = out.state
            at = out.dueAt
        }
        val third = Sm2.apply(state, 5, at)
        assertEquals(3, third.state.repetitions)
        assertEquals(kotlin.math.round(6 * third.state.easeFactor).toInt(), third.state.intervalDays)
        assertTrue(third.state.intervalDays in 16..17)
    }

    @Test
    fun failedReviewResetsAndCountsLapse() {
        var state = Sm2.State()
        var at = now
        repeat(3) {
            val out = Sm2.apply(state, 5, at)
            state = out.state
            at = out.dueAt
        }
        val failed = Sm2.apply(state, 0, at)
        assertEquals(0, failed.state.repetitions)
        assertEquals(1, failed.state.intervalDays)
        assertEquals(1, failed.state.lapses)
        assertEquals(at + day, failed.dueAt)
    }

    @Test
    fun easeFactorNeverDropsBelowFloor() {
        var state = Sm2.State()
        repeat(5) {
            state = Sm2.apply(state, 0, now).state
        }
        assertEquals(1.3f, state.easeFactor, 0.001f)
    }

    @Test
    fun easeFactorNeverExceedsCap() {
        var state = Sm2.State()
        repeat(6) {
            state = Sm2.apply(state, 5, now).state
        }
        assertEquals(2.8f, state.easeFactor, 0.001f)
    }

    @Test
    fun masteryGrowsWithRepetitionsAndDropsWithLapses() {
        var state = Sm2.State()
        var mastery = 0
        repeat(4) {
            val out = Sm2.apply(state, 5, now)
            state = out.state
            mastery = out.mastery
        }
        assertEquals(100, mastery)

        val failed = Sm2.apply(state, 0, now)
        assertTrue(failed.mastery < mastery)
        assertEquals(0, failed.mastery)
    }

    @Test
    fun vagueRatingCountsAsSuccessAtIntervalTwo() {
        val first = Sm2.apply(Sm2.State(), 5, now)
        val second = Sm2.apply(first.state, 3, first.dueAt)
        assertEquals(2, second.state.repetitions)
        assertEquals(6, second.state.intervalDays)
        assertTrue(second.state.easeFactor < first.state.easeFactor)
    }

    @Test
    fun dueAtIsStrictlyByWholeDays() {
        val out = Sm2.apply(Sm2.State(), 5, now)
        assertEquals(0L, (out.dueAt - now) % day)
    }
}
