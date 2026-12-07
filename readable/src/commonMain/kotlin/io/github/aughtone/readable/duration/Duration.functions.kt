package io.github.aughtone.readable.duration

import io.github.aughtone.types.locale.Locale
import kotlin.time.Duration

import io.github.aughtone.readable.relative.RelativeStyle


/**
 * Formats a [Duration] into a localized human-readable string: by default scaled to its most
 * significant unit, or in several units, or held to a range of units.
 *
 * **One unit (the default).** The value is rounded to a whole number of the largest unit it
 * reaches, and a value that rounds up to a whole larger unit is shown as that unit: 59.6 seconds
 * is "1 minute", not "60 seconds". That suits a rough age or an estimate.
 *
 * **Several units.** [units] is the most units to show. The phrase starts at the largest unit the
 * duration fills and goes on with the units below it, the last one rounded: 90 seconds at
 * `units = 2` is "1 minute 30 seconds", and 3,725 seconds is "1 hour 2 minutes". A part that is
 * zero is left out ("2 hours", not "2 hours 0 minutes"), and a part that rounds up to a whole
 * larger unit carries into it ("1 hour", never "59 minutes 60 seconds"). Weeks are counted only
 * when the week is the largest unit shown ("1 week 3 days"); under a month or a year the days
 * follow directly ("1 month 10 days"). The parts are joined as the language joins a compact list
 * of measures, Unicode CLDR's narrow unit list: a space in English and French ("1 h 2 min"), a
 * comma in German ("1 Std., 2 Min."). That suits a value that has to be said as it is: a
 * setting, a wait, a running timer.
 *
 * **Bounds.** [largestUnit] caps the unit, for a value that only means something in one: with
 * [ReadableDurationUnit.Day], 10 days is "10 days" where it would be "1 week", and 200 days is
 * "200 days". [smallestUnit] is the finest unit shown, and the one a shorter duration is counted
 * in: with [ReadableDurationUnit.Millisecond], 420 milliseconds is "420 milliseconds" where it
 * would be "now".
 *
 * A week is 7 days, a month 30 days and a year 365 days. The sign is dropped, so a negative
 * duration reads as its magnitude. A duration that rounds to zero of the [smallestUnit] — under
 * half a second by default — reads as the language's word for "now" ("now", "jetzt",
 * "maintenant"). The unit word takes the plural form the language requires for the count.
 *
 * English output in the long or the short style, in one unit or several, is read back by
 * [parseReadable]; only "now" is not a length it can return exactly.
 *
 * Examples:
 * ```kotlin
 * 5.seconds.formatReadable() // "5 seconds"
 * 7.days.formatReadable()    // "1 week"
 * 11.days.formatReadable(style = RelativeStyle.Short) // "2w"
 * 5.minutes.formatReadable(style = RelativeStyle.Short, locale = Locales.German) // "5 Min."
 * 5.days.formatReadable(locale = Locales.Czech)       // "5 dní"
 * 200.milliseconds.formatReadable()                   // "now"
 *
 * 90.seconds.formatReadable(units = 2)                                 // "1 minute 30 seconds"
 * 65.seconds.formatReadable(style = RelativeStyle.Short, units = 2)    // "1m 5s"
 * 3_725.seconds.formatReadable(style = RelativeStyle.Short, units = 2) // "1h 2m"
 * 10.days.formatReadable(largestUnit = ReadableDurationUnit.Day)       // "10 days"
 * 90.minutes.formatReadable(largestUnit = ReadableDurationUnit.Minute) // "90 minutes"
 * 420.milliseconds.formatReadable(smallestUnit = ReadableDurationUnit.Millisecond) // "420 milliseconds"
 * ```
 *
 * @param style The verbosity style of the output (defaults to [RelativeStyle.Long]).
 *   [RelativeStyle.Short] abbreviates the unit: English writes "5m", other languages CLDR's short
 *   form ("5 Min.", "5 min"). Inuktitut has no short form and writes its full word.
 * @param locale The locale defining the formatting rules (defaults to [Locale.current]).
 * @param units The most units to show, largest first. Defaults to 1.
 * @param largestUnit The largest unit to count in. Defaults to [ReadableDurationUnit.Year].
 * @param smallestUnit The smallest unit to count in. Defaults to [ReadableDurationUnit.Second].
 * @return A localized human-readable duration string.
 * @throws IllegalArgumentException if [units] is less than 1, or [largestUnit] is smaller than
 *   [smallestUnit].
 * @see formatReadableClock
 */
fun Duration.formatReadable(
    style: RelativeStyle = RelativeStyle.Long,
    locale: Locale = Locale.current,
    units: Int = 1,
    largestUnit: ReadableDurationUnit = ReadableDurationUnit.Year,
    smallestUnit: ReadableDurationUnit = ReadableDurationUnit.Second,
): String {
    require(units >= 1) { "units must be at least 1, was $units" }
    require(largestUnit.milliseconds >= smallestUnit.milliseconds) {
        "largestUnit ($largestUnit) is smaller than smallestUnit ($smallestUnit)"
    }
    return durationWriterFor(locale, style).write(this, units, largestUnit, smallestUnit)
}

@Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
fun Duration.formatReadable(
    style: RelativeStyle = RelativeStyle.Long,
    locale: Locale = Locale.current,
): String = formatReadable(style, locale, 1, ReadableDurationUnit.Year, ReadableDurationUnit.Second)

/**
 * Formats a [Duration] as a clock reads it: minutes and seconds, "1:05", with hours in front once
 * there is one, "1:02:03". For a running timer, a track length, a countdown.
 *
 * The first field is written as it is and the others in two digits. Hours are not rolled into
 * days: 25 hours and 3 seconds is "25:00:03". The duration is cut to the whole second and not
 * rounded, as a stopwatch shows it, so 59.9 seconds is "0:59". The sign is dropped, so a negative
 * duration reads as its magnitude, and zero is "0:00". The digits are ASCII in every language.
 *
 * The separator is the locale's: a colon almost everywhere, a full stop in Danish, Finnish and
 * Indonesian ("1.02.03").
 *
 * Examples:
 * ```kotlin
 * 65.seconds.formatReadableClock()    // "1:05"
 * 3_723.seconds.formatReadableClock() // "1:02:03"
 * 5.seconds.formatReadableClock()     // "0:05"
 * 3_723.seconds.formatReadableClock(Locales.Finnish) // "1.02.03"
 * ```
 *
 * @param locale The locale whose separator to use (defaults to [Locale.current]).
 * @return The duration as `m:ss`, or `h:mm:ss` from one hour.
 * @see formatReadable
 */
fun Duration.formatReadableClock(locale: Locale = Locale.current): String {
    val separator = durationWriterFor(locale, RelativeStyle.Long).clockSeparator
    val totalSeconds = absoluteValue.inWholeSeconds
    val hours = totalSeconds / 3600
    val minutes = totalSeconds % 3600 / 60
    val seconds = totalSeconds % 60
    fun twoDigits(value: Long) = value.toString().padStart(2, '0')
    return if (hours > 0) {
        "$hours$separator${twoDigits(minutes)}$separator${twoDigits(seconds)}"
    } else {
        "$minutes$separator${twoDigits(seconds)}"
    }
}

/**
 * Formats a [Duration] into a localized human-readable string by scaling to the most significant unit.
 *
 * Examples:
 * ```kotlin
 * 5.seconds.toReadableString() // "5 seconds"
 * 7.days.toReadableString()    // "1 week"
 * 11.days.toReadableString(style = RelativeStyle.Short) // "2w"
 * ```
 *
 * @param locale The locale defining the formatting rules (defaults to [Locale.current]).
 * @param style The verbosity style of the output (defaults to [RelativeStyle.Long]).
 * @return A localized human-readable duration string.
 */
@Deprecated(
    message = "Use formatReadable instead",
    replaceWith = ReplaceWith("formatReadable(style, locale)")
)
fun Duration.toReadableString(
    locale: Locale = Locale.current,
    style: RelativeStyle = RelativeStyle.Long,
): String = formatReadable(style = style, locale = locale)
