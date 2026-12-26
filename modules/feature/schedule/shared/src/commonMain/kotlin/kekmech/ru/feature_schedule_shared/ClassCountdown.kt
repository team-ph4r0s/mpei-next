package kekmech.ru.feature_schedule_shared

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

private const val SECONDS_PER_MINUTE = 60
private const val SECONDS_PER_ROUNDING_OFFSET = 59
private const val MINUTES_PER_HOUR = 60
private const val MAX_UPCOMING_LEAD_SECONDS = 12 * 3600

public sealed interface ClassCountdown {
    public data class EndsIn(public val minutes: Int) : ClassCountdown
    public data class StartsIn(public val minutes: Int) : ClassCountdown
}

/**
 * Computes a live countdown relative to [now] for [classes] scheduled on [classDate].
 * Returns [ClassCountdown.EndsIn] during class (at least 1 minute remaining),
 * [ClassCountdown.StartsIn] on the same date within 12 hours before start (at least 1 minute),
 * or `null` otherwise.
 */
public fun computeClassCountdown(
    classes: Classes,
    classDate: LocalDate,
    now: LocalDateTime,
): ClassCountdown? {
    if (classDate != now.date) return null
    val nowSec = now.time.toSecondOfDay()
    val startSec = classes.time.start.toSecondOfDay()
    val endSec = classes.time.end.toSecondOfDay()
    if (endSec <= startSec) return null

    return when {
        nowSec in startSec until endSec -> {
            ClassCountdown.EndsIn(ceilMinutes(endSec - nowSec))
        }
        nowSec < startSec -> {
            val diffSec = startSec - nowSec
            if (diffSec > MAX_UPCOMING_LEAD_SECONDS) return null
            ClassCountdown.StartsIn(ceilMinutes(diffSec))
        }
        else -> null
    }
}

/** Splits total minutes into `(hours, remainingMinutes)`. */
public fun formatCountdownMinutes(totalMinutes: Int): Pair<Int, Int> {
    val safe = totalMinutes.coerceAtLeast(0)
    return (safe / MINUTES_PER_HOUR) to (safe % MINUTES_PER_HOUR)
}

private fun ceilMinutes(seconds: Int): Int =
    ((seconds + SECONDS_PER_ROUNDING_OFFSET) / SECONDS_PER_MINUTE).coerceAtLeast(1)
