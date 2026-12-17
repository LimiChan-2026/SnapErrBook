package com.cuotiben.domain.review

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * SM-2 简化实现（执行书 §9.4）。三档自评：不会=0，模糊=3，会=5。
 */
object Sm2 {

    const val DAY_MS = 86_400_000L

    data class State(
        val repetitions: Int = 0,
        val intervalDays: Int = 0,
        val easeFactor: Float = 2.5f,
        val lapses: Int = 0,
    )

    data class Outcome(
        val state: State,
        val dueAt: Long,
        val mastery: Int,
    )

    fun apply(
        state: State,
        rating: Int,
        now: Long,
        dayMs: Long = DAY_MS,
    ): Outcome {
        val q = rating.coerceIn(0, 5)

        var ef = state.easeFactor +
            (0.1f - (5 - q) * (0.08f + (5 - q) * 0.02f)).coerceIn(-0.8f, 0.8f)
        ef = ef.coerceIn(1.3f, 2.8f)

        val lapses = if (q < 3) state.lapses + 1 else state.lapses

        val reps: Int
        val interval: Int
        when {
            q < 3 -> {
                reps = 0
                interval = 1
            }
            state.repetitions == 0 -> {
                reps = 1
                interval = 1
            }
            state.repetitions == 1 -> {
                reps = 2
                interval = 6
            }
            else -> {
                reps = state.repetitions + 1
                interval = (state.intervalDays * ef).roundToInt().coerceAtLeast(1)
            }
        }

        val mastery = min(100, reps * 25 - lapses * 10).coerceAtLeast(0)
        return Outcome(
            state = State(repetitions = reps, intervalDays = interval, easeFactor = ef, lapses = lapses),
            dueAt = now + interval * dayMs,
            mastery = mastery,
        )
    }
}
