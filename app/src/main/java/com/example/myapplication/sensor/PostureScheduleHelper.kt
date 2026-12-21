package com.prashantsachan.postureguard.sensor

import java.util.Calendar

object PostureScheduleHelper {
    const val DEFAULT_GRACE_PERIOD_SECONDS = 3
    const val MAX_GRACE_PERIOD_SECONDS = 5
    const val DEFAULT_QUIET_START_HOUR = 23
    const val DEFAULT_QUIET_END_HOUR = 7
    const val DEFAULT_DAILY_GOAL = 5
    const val EVENING_SUMMARY_HOUR = 20

    /**
     * Returns true when [currentHour] (0..23) falls inside [startHour, endHour).
     * Properly handles overnight ranges such as 23 -> 7.
     */
    fun isInQuietHours(currentHour: Int, startHour: Int, endHour: Int): Boolean {
        val h = currentHour.coerceIn(0, 23)
        val start = startHour.coerceIn(0, 23)
        val end = endHour.coerceIn(0, 23)
        if (start == end) return false
        return if (start < end) {
            h in start until end
        } else {
            h >= start || h < end
        }
    }

    /**
     * Returns milliseconds until the next quiet-hours end boundary (at top of [endHour]:00).
     */
    fun millisUntilQuietHoursEnd(nowMillis: Long, endHour: Int): Long {
        val target = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, endHour.coerceIn(0, 23))
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 5)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return (target.timeInMillis - nowMillis).coerceAtLeast(1_000L)
    }

    /**
     * Returns remaining pause minutes (rounded up), or 0 if not paused.
     */
    fun remainingPauseMinutes(pausedUntilMillis: Long, nowMillis: Long): Int {
        val diff = pausedUntilMillis - nowMillis
        if (diff <= 0L) return 0
        return ((diff + 59_999L) / 60_000L).toInt()
    }

    fun isPaused(pausedUntilMillis: Long, nowMillis: Long): Boolean {
        return pausedUntilMillis > nowMillis
    }

    /**
     * Returns epoch millis for the next evening summary trigger (20:00 local time).
     */
    fun nextEveningSummaryMillis(nowMillis: Long, hour: Int = EVENING_SUMMARY_HOUR): Long {
        val target = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return target.timeInMillis
    }

    fun formatHour(hour: Int): String {
        val h = hour.coerceIn(0, 23)
        return when (h) {
            0 -> "12 AM"
            12 -> "12 PM"
            in 1..11 -> "$h AM"
            else -> "${h - 12} PM"
        }
    }
}
