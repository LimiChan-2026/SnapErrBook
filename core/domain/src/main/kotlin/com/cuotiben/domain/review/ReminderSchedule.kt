package com.cuotiben.domain.review

import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/**
 * 计算到下一次本地 hour:00 的延迟（毫秒）。纯函数，便于单测。
 */
object ReminderSchedule {

    fun delayToNext(
        hour: Int,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val nowZoned = Instant.ofEpochMilli(now).atZone(zone)
        var next = nowZoned.withHour(hour.coerceIn(0, 23)).withMinute(0).withSecond(0).withNano(0)
        if (!next.isAfter(nowZoned)) {
            next = next.plusDays(1)
        }
        return Duration.between(nowZoned, next).toMillis()
    }
}
