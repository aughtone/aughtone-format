package io.github.aughtone.readable.duration

/**
 * A unit a duration is written in, from a millisecond to a year. Bounds the units
 * [formatReadable] may use: nothing larger than its `largestUnit`, nothing smaller than its
 * `smallestUnit`.
 *
 * These are the formatter's own units and not `kotlin.time.DurationUnit`, which has no week,
 * month or year. A week is 7 days, a month 30 days and a year 365 days, as they are throughout
 * this package: a [kotlin.time.Duration] is a length of time and knows no calendar.
 *
 * @see formatReadable
 */
enum class ReadableDurationUnit(internal val key: String, internal val milliseconds: Long) {
    /** A thousandth of a second: `"420 milliseconds"`, `"420ms"`. */
    Millisecond("millisecond", 1L),

    /** A second: `"5 seconds"`, `"5s"`. The smallest unit used unless a call asks for milliseconds. */
    Second("second", 1_000L),

    /** A minute, 60 seconds: `"5 minutes"`, `"5m"`. */
    Minute("minute", 60_000L),

    /** An hour, 60 minutes: `"5 hours"`, `"5h"`. */
    Hour("hour", 3_600_000L),

    /** A day, 24 hours: `"5 days"`, `"5d"`. */
    Day("day", 86_400_000L),

    /** A week, 7 days: `"2 weeks"`, `"2w"`. */
    Week("week", 604_800_000L),

    /** A month, counted as 30 days: `"5 months"`, `"5mo"`. */
    Month("month", 2_592_000_000L),

    /** A year, counted as 365 days: `"5 years"`, `"5y"`. The largest unit used unless a call caps it. */
    Year("year", 31_536_000_000L),
}
