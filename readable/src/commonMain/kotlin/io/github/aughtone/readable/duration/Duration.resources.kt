@file:Suppress("DEPRECATION")

package io.github.aughtone.readable.duration

import io.github.aughtone.readable.lookupTags
import io.github.aughtone.readable.PluralCategory
import io.github.aughtone.readable.pluralCategoryFor
import io.github.aughtone.readable.list.ListPatterns
import io.github.aughtone.readable.list.joinedWith
import io.github.aughtone.toolbox.Formatter
import io.github.aughtone.types.locale.Locale
import io.github.aughtone.readable.Locales
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit

import io.github.aughtone.readable.relative.RelativeStyle
import kotlin.concurrent.Volatile

/** Functional formatter for Durations. */
typealias DurationFormatter = (Duration, RelativeStyle) -> String

/** Writes a count of one unit as a language writes it: "5 minutes", "5 Min.", "dakika 5". */
internal typealias DurationPartFormatter = (count: Long, unit: ReadableDurationUnit) -> String

private class DurationUnitNames(val forms: Map<PluralCategory, String>) {
    // A three-form table stores its general plural under Many; languages whose rule calls that
    // form Other (Czech, Croatian, Lithuanian, …) reach it through this chain.
    fun get(category: PluralCategory): String =
        forms[category] ?: forms[PluralCategory.Other] ?: forms[PluralCategory.Many] ?: forms.values.first()
}

// ── Factories ─────────────────────────────────────────────────────────────────

private fun u2(
    s1: String, m1: String, h1: String, d1: String, w1: String, mo1: String, y1: String,
    s2: String, m2: String, h2: String, d2: String, w2: String, mo2: String, y2: String
) = mapOf(
    "second" to DurationUnitNames(mapOf(PluralCategory.One to s1, PluralCategory.Other to s2)),
    "minute" to DurationUnitNames(mapOf(PluralCategory.One to m1, PluralCategory.Other to m2)),
    "hour"   to DurationUnitNames(mapOf(PluralCategory.One to h1, PluralCategory.Other to h2)),
    "day"    to DurationUnitNames(mapOf(PluralCategory.One to d1, PluralCategory.Other to d2)),
    "week"   to DurationUnitNames(mapOf(PluralCategory.One to w1, PluralCategory.Other to w2)),
    "month"  to DurationUnitNames(mapOf(PluralCategory.One to mo1, PluralCategory.Other to mo2)),
    "year"   to DurationUnitNames(mapOf(PluralCategory.One to y1, PluralCategory.Other to y2)),
)

private fun u3(
    s1: String, m1: String, h1: String, d1: String, w1: String, mo1: String, y1: String,
    sF: String, mF: String, hF: String, dF: String, wF: String, moF: String, yF: String,
    sM: String, mM: String, hM: String, dM: String, wM: String, moM: String, yM: String
) = mapOf(
    "second" to DurationUnitNames(mapOf(PluralCategory.One to s1, PluralCategory.Few to sF, PluralCategory.Many to sM)),
    "minute" to DurationUnitNames(mapOf(PluralCategory.One to m1, PluralCategory.Few to mF, PluralCategory.Many to mM)),
    "hour"   to DurationUnitNames(mapOf(PluralCategory.One to h1, PluralCategory.Few to hF, PluralCategory.Many to hM)),
    "day"    to DurationUnitNames(mapOf(PluralCategory.One to d1, PluralCategory.Few to dF, PluralCategory.Many to dM)),
    "week"   to DurationUnitNames(mapOf(PluralCategory.One to w1, PluralCategory.Few to wF, PluralCategory.Many to wM)),
    "month"  to DurationUnitNames(mapOf(PluralCategory.One to mo1, PluralCategory.Few to moF, PluralCategory.Many to moM)),
    "year"   to DurationUnitNames(mapOf(PluralCategory.One to y1, PluralCategory.Few to yF, PluralCategory.Many to yM)),
)

private fun u4(
    s1: String, s2: String, sM: String, sO: String,
    m1: String, m2: String, mM: String, mO: String,
    h1: String, h2: String, hM: String, hO: String,
    d1: String, d2: String, dM: String, dO: String,
    w1: String, w2: String, wM: String, wO: String,
    mo1: String, mo2: String, moM: String, moO: String,
    y1: String, y2: String, yM: String, yO: String,
) = mapOf(
    "second" to DurationUnitNames(mapOf(PluralCategory.One to s1, PluralCategory.Two to s2, PluralCategory.Many to sM, PluralCategory.Other to sO)),
    "minute" to DurationUnitNames(mapOf(PluralCategory.One to m1, PluralCategory.Two to m2, PluralCategory.Many to mM, PluralCategory.Other to mO)),
    "hour"   to DurationUnitNames(mapOf(PluralCategory.One to h1, PluralCategory.Two to h2, PluralCategory.Many to hM, PluralCategory.Other to hO)),
    "day"    to DurationUnitNames(mapOf(PluralCategory.One to d1, PluralCategory.Two to d2, PluralCategory.Many to dM, PluralCategory.Other to dO)),
    "week"   to DurationUnitNames(mapOf(PluralCategory.One to w1, PluralCategory.Two to w2, PluralCategory.Many to wM, PluralCategory.Other to wO)),
    "month"  to DurationUnitNames(mapOf(PluralCategory.One to mo1, PluralCategory.Two to mo2, PluralCategory.Many to moM, PluralCategory.Other to moO)),
    "year"   to DurationUnitNames(mapOf(PluralCategory.One to y1, PluralCategory.Two to y2, PluralCategory.Many to yM, PluralCategory.Other to yO)),
)

private fun u6(
    sZ: String, s1: String, s2: String, sF: String, sM: String, sO: String,
    mZ: String, m1: String, m2: String, mF: String, mM: String, mO: String,
    hZ: String, h1: String, h2: String, hF: String, hM: String, hO: String,
    dZ: String, d1: String, d2: String, dF: String, dM: String, dO: String,
    wZ: String, w1: String, w2: String, wF: String, wM: String, wO: String,
    moZ: String, mo1: String, mo2: String, moF: String, moM: String, moO: String,
    yZ: String, y1: String, y2: String, yF: String, yM: String, yO: String,
) = mapOf(
    "second" to DurationUnitNames(mapOf(PluralCategory.Zero to sZ, PluralCategory.One to s1, PluralCategory.Two to s2, PluralCategory.Few to sF, PluralCategory.Many to sM, PluralCategory.Other to sO)),
    "minute" to DurationUnitNames(mapOf(PluralCategory.Zero to mZ, PluralCategory.One to m1, PluralCategory.Two to m2, PluralCategory.Few to mF, PluralCategory.Many to mM, PluralCategory.Other to mO)),
    "hour"   to DurationUnitNames(mapOf(PluralCategory.Zero to hZ, PluralCategory.One to h1, PluralCategory.Two to h2, PluralCategory.Few to hF, PluralCategory.Many to hM, PluralCategory.Other to hO)),
    "day"    to DurationUnitNames(mapOf(PluralCategory.Zero to dZ, PluralCategory.One to d1, PluralCategory.Two to d2, PluralCategory.Few to dF, PluralCategory.Many to dM, PluralCategory.Other to dO)),
    "week"   to DurationUnitNames(mapOf(PluralCategory.Zero to wZ, PluralCategory.One to w1, PluralCategory.Two to w2, PluralCategory.Few to wF, PluralCategory.Many to wM, PluralCategory.Other to wO)),
    "month"  to DurationUnitNames(mapOf(PluralCategory.Zero to moZ, PluralCategory.One to mo1, PluralCategory.Two to mo2, PluralCategory.Few to moF, PluralCategory.Many to moM, PluralCategory.Other to moO)),
    "year"   to DurationUnitNames(mapOf(PluralCategory.Zero to yZ, PluralCategory.One to y1, PluralCategory.Two to y2, PluralCategory.Few to yF, PluralCategory.Many to yM, PluralCategory.Other to yO)),
)

/**
 * Builds a part formatter from a unit table: the word for the unit and the plural form of the
 * count, beside the count. The table has the seven units from a second to a year.
 *
 * @param numberFirst `false` for a language that writes the unit before the count ("dakika 5").
 */
private fun buildFormatter(
    locale: Locale,
    units: Map<String, DurationUnitNames>,
    sep: String = " ",
    numberFirst: Boolean = true,
): DurationPartFormatter = { n, unit ->
    val label = units.getValue(unit.key).get(pluralCategoryFor(locale, n))
    if (numberFirst) "$n$sep$label" else "$label$sep$n"
}

/**
 * The unit [duration] is counted in when it is written in one unit, and the whole count of that
 * unit, using no unit larger than [largest] or smaller than [smallest].
 *
 * Each unit takes over half a step early — a second from 999.5 milliseconds, a minute from 59.5
 * seconds, an hour from 59.5 minutes, a day from 23.5 hours, a week from 6.5 days, a month from
 * 29.5 days, a year from 345 days (eleven and a half 30-day months) — so a value that rounds up
 * to a whole larger unit is shown as that unit ("1 minute") and never as "60 seconds". Weeks stop
 * at three: a fourth week is counted in days until the month takes over, unless [largest] is the
 * week, which then counts on. A value below the [smallest] unit is counted in it, and may round
 * to zero.
 */
private fun durationUnitFor(
    duration: Duration,
    largest: ReadableDurationUnit = ReadableDurationUnit.Year,
    smallest: ReadableDurationUnit = ReadableDurationUnit.Second,
): Pair<Long, ReadableDurationUnit> {
    val totalSeconds = abs(duration.toDouble(DurationUnit.SECONDS))
    fun allowed(unit: ReadableDurationUnit) = unit.milliseconds in smallest.milliseconds..largest.milliseconds
    fun reached(unit: ReadableDurationUnit, fromSeconds: Double) =
        allowed(unit) && (unit == smallest || totalSeconds >= fromSeconds)
    val weeks = totalSeconds / 604800.0
    val (value, unit) = when {
        reached(ReadableDurationUnit.Year, 29808000.0) ->
            (totalSeconds / 31536000.0).let { if (totalSeconds >= 29808000.0) it.coerceAtLeast(1.0) else it } to ReadableDurationUnit.Year
        reached(ReadableDurationUnit.Month, 2548800.0) -> (totalSeconds / 2592000.0) to ReadableDurationUnit.Month
        allowed(ReadableDurationUnit.Week) && (
            smallest == ReadableDurationUnit.Week ||
                (totalSeconds >= 561600 && (largest == ReadableDurationUnit.Week || weeks.roundToLong() <= 3))
            ) -> weeks to ReadableDurationUnit.Week
        reached(ReadableDurationUnit.Day, 84600.0) -> (totalSeconds / 86400.0) to ReadableDurationUnit.Day
        reached(ReadableDurationUnit.Hour, 3570.0) -> (totalSeconds / 3600.0) to ReadableDurationUnit.Hour
        reached(ReadableDurationUnit.Minute, 59.5) -> (totalSeconds / 60.0) to ReadableDurationUnit.Minute
        reached(ReadableDurationUnit.Second, 0.9995) -> totalSeconds to ReadableDurationUnit.Second
        else -> abs(duration.toDouble(DurationUnit.MILLISECONDS)) to ReadableDurationUnit.Millisecond
    }
    return value.roundToLong() to unit
}

/** Every unit, largest first. */
private val UNITS_LARGEST_FIRST = listOf(
    ReadableDurationUnit.Year, ReadableDurationUnit.Month, ReadableDurationUnit.Week, ReadableDurationUnit.Day,
    ReadableDurationUnit.Hour, ReadableDurationUnit.Minute, ReadableDurationUnit.Second, ReadableDurationUnit.Millisecond,
)

/**
 * The parts of [duration] written in up to [units] units, largest first, each with its whole
 * count; a part that would be zero is left out, so the list is empty for a duration that rounds
 * to nothing.
 *
 * The first part is the largest unit between [largest] and [smallest] that the duration fills at
 * least once, and the parts after it are the next units down. Weeks are counted only when the
 * week is that first unit ("1 week 3 days"); under a month or a year the days follow directly
 * ("1 month 10 days"). The last part is rounded half up, and a part that reaches a whole larger
 * unit carries into it, so 59 minutes 59.6 seconds is one hour and never "59 minutes 60 seconds".
 * Twelve 30-day months are five days short of a 365-day year; they are written as the year.
 */
private fun durationPartsFor(
    duration: Duration,
    units: Int,
    largest: ReadableDurationUnit,
    smallest: ReadableDurationUnit,
): List<Pair<Long, ReadableDurationUnit>> {
    val magnitude = duration.absoluteValue
    var total = magnitude.inWholeMilliseconds
    // What inWholeMilliseconds dropped, which only rounding to the millisecond reads.
    var belowMillisecond = if (magnitude.isFinite()) (magnitude - total.milliseconds).inWholeNanoseconds else 0L
    val allowed = UNITS_LARGEST_FIRST.filter { it.milliseconds in smallest.milliseconds..largest.milliseconds }
    while (true) {
        val top = allowed.firstOrNull { total >= it.milliseconds } ?: smallest
        val shown = allowed
            .filter { it.milliseconds <= top.milliseconds && (it != ReadableDurationUnit.Week || top == ReadableDurationUnit.Week) }
            .take(units)
        val counts = LongArray(shown.size)
        var rest = total
        for (index in shown.indices) {
            val size = shown[index].milliseconds
            counts[index] = rest / size
            rest %= size
        }
        val lastSize = shown.last().milliseconds
        if (if (lastSize == 1L) belowMillisecond >= 500_000 else rest * 2 >= lastSize) counts[counts.lastIndex]++
        // A part that has reached a whole unit of the part above it becomes one more of that unit.
        for (index in shown.lastIndex downTo 1) {
            val perLarger = (shown[index - 1].milliseconds + shown[index].milliseconds / 2) / shown[index].milliseconds
            if (counts[index] >= perLarger) {
                counts[index - 1]++
                for (lower in index..shown.lastIndex) counts[lower] = 0
            }
        }
        // The same for the first part, which then starts the phrase one unit higher.
        val above = allowed.lastOrNull { it.milliseconds > top.milliseconds }
        if (above != null) {
            val rounded = shown.indices.sumOf { counts[it] * shown[it].milliseconds }
            val twelveMonths = top == ReadableDurationUnit.Month && counts[0] >= 12
            if (rounded >= above.milliseconds || twelveMonths) {
                total = max(rounded, above.milliseconds)
                belowMillisecond = 0L
                continue
            }
        }
        return shown.indices.filter { counts[it] > 0 }.map { counts[it] to shown[it] }
    }
}

private val DURATION_UNITS = listOf("second", "minute", "hour", "day", "week", "month", "year")

/** The pattern of [byCategory] for the plural form of [n] among [categories], with [n] written into its `{0}`. */
private fun fillPattern(locale: Locale, categories: List<PluralCategory>, byCategory: List<String>, n: Long): String {
    // A plural form the language only uses for fractions has no pattern of its own; the last
    // entry is the general form.
    val index = categories.indexOf(pluralCategoryFor(locale, n)).takeIf { it >= 0 } ?: byCategory.lastIndex
    return byCategory[index].replace("{0}", n.toString())
}

/**
 * A part formatter that takes each phrase whole from [patterns]: the pattern for the unit and the
 * plural form of the count, with the count written into its `{0}`. It has the seven units from a
 * second to a year.
 */
private fun patternFormatter(locale: Locale, patterns: DurationPatterns): DurationPartFormatter = { n, unit ->
    fillPattern(locale, patterns.categories, patterns.units[DURATION_UNITS.indexOf(unit.key)], n)
}

/**
 * [formatter], which has no millisecond, with the millisecond phrase of [tag] at [style] beside
 * it. English writes its own short form ("420ms"), as it does for the other units; every other
 * language takes Unicode CLDR's phrase, long or short. Inuktitut, which CLDR has no data for,
 * writes the count and the SI symbol.
 */
private fun withMilliseconds(formatter: DurationPartFormatter, tag: String, locale: Locale, style: RelativeStyle): DurationPartFormatter {
    val patterns = cldrMillisecondPatterns[cldrIdFor(tag)]
    val short = style == RelativeStyle.Short
    val milliseconds: (Long) -> String = when {
        patterns == null -> { n -> "$n ms" }
        short && tag == "en" -> { n -> "${n}ms" }
        else -> { n -> fillPattern(locale, patterns.categories, if (short) patterns.short else patterns.long, n) }
    }
    return { n, unit -> if (unit == ReadableDurationUnit.Millisecond) milliseconds(n) else formatter(n, unit) }
}

/**
 * Everything one language needs to write a duration at one style: its unit phrases, its word for
 * "now", how it joins the parts of a duration in more than one unit, and how it separates the
 * fields of the clock form.
 */
internal class DurationWriter(
    private val part: DurationPartFormatter,
    private val now: String,
    private val list: ListPatterns,
    val clockSeparator: Char,
) {
    /** This writer as a [DurationFormatter]: one unit, a second to a year. */
    val formatter: DurationFormatter = { duration, _ ->
        write(duration, 1, ReadableDurationUnit.Year, ReadableDurationUnit.Second)
    }

    /**
     * [duration] in up to [units] units between [largest] and [smallest], or the language's word
     * for "now" when it rounds to nothing.
     */
    fun write(duration: Duration, units: Int, largest: ReadableDurationUnit, smallest: ReadableDurationUnit): String {
        if (units == 1) {
            val (count, unit) = durationUnitFor(duration, largest, smallest)
            return if (count == 0L) now else part(count, unit)
        }
        val parts = durationPartsFor(duration, units, largest, smallest)
        return if (parts.isEmpty()) now else parts.map { (count, unit) -> part(count, unit) }.joinedWith(list)
    }
}

/** The CLDR identifier the generated tables are keyed by, for a tag this file supports. */
private fun cldrIdFor(tag: String): String = when (tag) {
    "no" -> "nb"
    "zh-Hans" -> "zh"
    "zh-TW" -> "zh-Hant"
    else -> tag
}

/** Builds a unit table from one row of seven words — second, minute, hour, day, week, month, year — per plural category. */
private fun unitTable(vararg rows: Pair<PluralCategory, List<String>>): Map<String, DurationUnitNames> =
    listOf("second", "minute", "hour", "day", "week", "month", "year").withIndex().associate { (index, key) ->
        key to DurationUnitNames(rows.associate { (category, words) -> category to words[index] })
    }

// ── Constants ─────────────────────────────────────────────────────────────────

private val ENGLISH_DURATION_UNITS = u2(
    "second", "minute", "hour", "day", "week", "month", "year",
    "seconds", "minutes", "hours", "days", "weeks", "months", "years"
)

private val ENGLISH_DURATION_UNITS_SHORT = u2(
    "s", "m", "h", "d", "w", "mo", "y",
    "s", "m", "h", "d", "w", "mo", "y"
)

// ── On-demand locale factory ──────────────────────────────────────────────────

private fun isDurationTagSupported(tag: String): Boolean = when (tag) {
    "en", "af", "nl", "id", "ms", "sw", "de", "da", "nb", "no", "nn", "sv", "is",
    "et", "fi", "vi", "el", "hu", "ro", "tr", "ru", "uk", "be", "pl", "cs", "sk",
    "sl", "hr", "sr", "bg", "mk", "fr", "it", "es", "pt", "ca", "gl", "hi", "bn",
    "gu", "kn", "ml", "mr", "pa", "ta", "te", "ar", "he", "fa", "ur", "id", "ms",
    "th", "ko", "ja", "zh-Hans", "zh", "zh-Hant", "zh-TW", "zh-HK",
    "az", "eu", "hy", "ka", "kk", "lt", "lv", "sq", "uz", "iu" -> true
    else -> false
}

/**
 * Builds the [DurationFormatter] for the language data keyed [tag], counting plurals as [locale]
 * does: a duration scaled to its most significant unit, a second to a year.
 */
fun buildDurationFormatter(tag: String, locale: Locale, style: RelativeStyle = RelativeStyle.Long): DurationFormatter =
    buildDurationWriter(tag, locale, style).formatter

/** Builds the [DurationWriter] for the language data keyed [tag], counting plurals as [locale] does. */
internal fun buildDurationWriter(tag: String, locale: Locale, style: RelativeStyle): DurationWriter {
    val id = cldrIdFor(tag)
    val now = cldrDurationNow[id] ?: cldrDurationNow.getValue("en")
    val short = style == RelativeStyle.Short
    val long = cldrDurationPatterns[tag]?.let { patternFormatter(locale, it) }
        ?: buildWrittenDurationFormatter(tag, locale, RelativeStyle.Long)
    val longParts = withMilliseconds(long, tag, locale, RelativeStyle.Long)
    val parts = when {
        !short -> longParts
        tag == "en" -> withMilliseconds(buildWrittenDurationFormatter(tag, locale, style), tag, locale, style)
        // English writes its own short form ("5m"); every other language with CLDR data takes CLDR's
        // short phrases ("5 Min."), except where that is no shorter than the long phrase.
        else -> cldrShortDurationPatterns[id]
            ?.let { shorterOf(withMilliseconds(patternFormatter(locale, it), tag, locale, style), longParts) }
            ?: longParts
    }
    return DurationWriter(
        part = parts,
        now = now,
        list = cldrDurationListPatterns[id] ?: cldrDurationListPatterns.getValue("en"),
        clockSeparator = cldrClockSeparators[id] ?: ':',
    )
}

/**
 * [short], or [long] for a part that [short] would write at greater length. CLDR's short
 * phrase is sometimes longer than this library's everyday one — Korean "2개월" against "2달" —
 * and a short style is never longer than the long one.
 */
private fun shorterOf(short: DurationPartFormatter, long: DurationPartFormatter): DurationPartFormatter = { n, unit ->
    val shortText = short(n, unit)
    val longText = long(n, unit)
    if (visibleLength(shortText) > visibleLength(longText)) longText else shortText
}

/**
 * The length of [text] without its spaces. The short and long phrases are compared by what they
 * say, so a space the language writes before its unit never counts against a phrase.
 */
internal fun visibleLength(text: String): Int = text.count { !it.isWhitespace() }

/** The hand-written unit phrases for [tag], a second to a year. */
private fun buildWrittenDurationFormatter(tag: String, locale: Locale, style: RelativeStyle): DurationPartFormatter {
    val sep = " "
    return when (tag) {
        "en" -> if (style == RelativeStyle.Short) buildFormatter(locale, ENGLISH_DURATION_UNITS_SHORT, "") else buildFormatter(locale, ENGLISH_DURATION_UNITS, sep)
        "af" ->
            buildFormatter(locale, u2("sekonde","minuut","uur","dag","week","maand","jaar",
                             "sekondes","minute","uur","dae","weke","maande","jaar"), sep)
        "nl" ->
            buildFormatter(locale, u2("seconde","minuut","uur","dag","week","maand","jaar",
                             "seconden","minuten","uur","dagen","weken","maanden","jaar"), sep)
        "id" ->
            buildFormatter(locale, u2("detik","menit","jam","hari","minggu","bulan","tahun",
                             "detik","menit","jam","hari","minggu","bulan","tahun"), sep)
        "ms" ->
            buildFormatter(locale, u2("saat","minit","jam","hari","minggu","bulan","tahun",
                             "saat","minit","jam","hari","minggu","bulan","tahun"), sep)
        // Swahili writes the unit before the count: "dakika 5".
        "sw" ->
            buildFormatter(locale, u2("sekunde","dakika","saa","siku","wiki","mwezi","mwaka",
                             "sekunde","dakika","saa","siku","wiki","miezi","miaka"), sep, numberFirst = false)
        "de" ->
            buildFormatter(locale, u2("Sekunde","Minute","Stunde","Tag","Woche","Monat","Jahr",
                             "Sekunden","Minuten","Stunden","Tage","Wochen","Monate","Jahre"), sep)
        "da" ->
            buildFormatter(locale, u2("sekund","minut","time","dag","uge","måned","år",
                             "sekunder","minutter","timer","dage","uger","måneder","år"), sep)
        "nb", "no" ->
            buildFormatter(locale, u2("sekund","minutt","time","dag","uke","måned","år",
                             "sekunder","minutter","timer","dager","uker","måneder","år"), sep)
        "nn" ->
            buildFormatter(locale, u2("sekund","minutt","time","dag","veke","månad","år",
                             "sekund","minutt","timar","dagar","veker","månadar","år"), sep)
        "sv" ->
            buildFormatter(locale, u2("sekund","minut","timme","dag","vecka","månad","år",
                             "sekunder","minuter","timmar","dagar","veckor","månader","år"), sep)
        "is" ->
            buildFormatter(locale, u2("sekúnda","mínúta","klukkustund","dagur","vika","mánuður","ár",
                             "sekúndur","mínútur","klukkustundir","dagar","vikur","mánuðir","ár"), sep)

        "fr" ->
            buildFormatter(locale, u2("seconde","minute","heure","jour","semaine","mois","an",
                             "secondes","minutes","heures","jours","semaines","mois","ans"), sep)
        "es" ->
            buildFormatter(locale, u2("segundo","minuto","hora","día","semana","mes","año",
                             "segundos","minutos","horas","días","semanas","meses","años"), sep)
        "gl" ->
            buildFormatter(locale, u2("segundo","minuto","hora","día","semana","mes","ano",
                             "segundos","minutos","horas","días","semanas","meses","anos"), sep)
        "it" ->
            buildFormatter(locale, u2("secondo","minuto","ora","giorno","settimana","mese","anno",
                             "secondi","minuti","ore","giorni","settimane","mesi","anni"), sep)
        "pt" ->
            buildFormatter(locale, u2("segundo","minuto","hora","dia","semana","mês","ano",
                             "segundos","minutos","horas","dias","semanas","meses","anos"), sep)
        "ca" ->
            buildFormatter(locale, u2("segon","minut","hora","dia","setmana","mes","any",
                             "segons","minuts","hores","dies","setmanes","mesos","anys"), sep)
        // Romanian joins the count to the unit with "de" from twenty onwards.
        "ro" ->
            buildFormatter(locale, unitTable(
                PluralCategory.One to listOf("secundă","minut","oră","zi","săptămână","lună","an"),
                PluralCategory.Few to listOf("secunde","minute","ore","zile","săptămâni","luni","ani"),
                PluralCategory.Other to listOf("de secunde","de minute","de ore","de zile","de săptămâni","de luni","de ani"),
            ), sep)

        "ru" -> buildFormatter(locale, u3("секунда","минута","час","день","неделя","месяц","год",
                                   "секунды","минуты","часа","дня","недели","месяца","года",
                                   "секунд","минут","часов","дней","недель","месяцев","лет"), sep)
        "uk" -> buildFormatter(locale, u3("секунда","хвилина","година","день","тиждень","місяць","рік",
                                   "секунди","хвилини","години","дні","тижні","місяці","роки",
                                   "секунд","хвилин","годин","днів","тижнів","місяців","років"), sep)
        "be" -> buildFormatter(locale, u3("секунда","хвіліна","гадзіна","дзень","тыдзень","месяц","год",
                                   "секунды","хвіліны","гадзіны","дні","тыдні","месяцы","гады",
                                   "секунд","хвілін","гадзін","дзён","тыдняў","месяцаў","гадоў"), sep)
        "bg" -> buildFormatter(locale, u2("секунда","минута","час","ден","седмица","месец","година",
                                   "секунди","минути","часа","дни","седмици","месеца","години"), sep)
        "pl" -> buildFormatter(locale, u3("sekunda","minuta","godzina","dzień","tydzień","miesiąc","rok",
                                   "sekundy","minuty","godziny","dni","tygodnie","miesiące","lata",
                                   "sekund","minut","godzin","dni","tygodni","miesięcy","lat"), sep)
        "cs" -> buildFormatter(locale, u3("sekunda","minuta","hodina","den","týden","měsíc","rok",
                                   "sekundy","minuty","hodiny","dny","týdny","měsíce","roky",
                                   "sekund","minut","hodin","dní","týdnů","měsíců","let"), sep)
        "sk" -> buildFormatter(locale, u3("sekunda","minúta","hodina","deň","týždeň","mesiac","rok",
                                   "sekundy","minúty","hodiny","dni","týždne","mesiace","roky",
                                   "sekúnd","minút","hodín","dní","týždňov","mesiacov","rokov"), sep)
        "hr" -> buildFormatter(locale, u3("sekunda","minuta","sat","dan","tjedan","mjesec","godina",
                                   "sekunde","minute","sata","dana","tjedna","mjeseca","godine",
                                   "sekundi","minuta","sati","dana","tjedana","mjeseci","godina"), sep)
        "sr" -> buildFormatter(locale, u3("секунда","минут","сат","дан","недеља","месец","година",
                                   "секунде","минута","сата","дана","недеље","месеца","године",
                                   "секунди","минута","сати","дана","недеља","месеци","година"), sep)
        // After a number a masculine noun takes its count form: "2 часа", not "2 часови".
        "mk" -> buildFormatter(locale, u2("секунда","минута","час","ден","недела","месец","година",
                                   "секунди","минути","часа","дена","недели","месеци","години"), sep)
        "sl" -> buildFormatter(locale, unitTable(
            PluralCategory.One to listOf("sekunda","minuta","ura","dan","teden","mesec","leto"),
            PluralCategory.Two to listOf("sekundi","minuti","uri","dneva","tedna","meseca","leti"),
            PluralCategory.Few to listOf("sekunde","minute","ure","dni","tedni","meseci","leta"),
            PluralCategory.Other to listOf("sekund","minut","ur","dni","tednov","mesecev","let"),
        ), sep)
        "lt" -> buildFormatter(locale, u3("sekundė","minutė","valanda","diena","savaitė","mėnuo","metai",
                                   "sekundės","minutės","valandos","dienos","savaitės","mėnesiai","metai",
                                   "sekundžių","minučių","valandų","dienų","savaičių","mėnesių","metų"), sep)
        "lv" -> buildFormatter(locale, unitTable(
            PluralCategory.Zero to listOf("sekunžu","minūšu","stundu","dienu","nedēļu","mēnešu","gadu"),
            PluralCategory.One to listOf("sekunde","minūte","stunda","diena","nedēļa","mēnesis","gads"),
            PluralCategory.Other to listOf("sekundes","minūtes","stundas","dienas","nedēļas","mēneši","gadi"),
        ), sep)
        "sq" -> buildFormatter(locale, u2("sekondë","minutë","orë","ditë","javë","muaj","vit",
                                   "sekonda","minuta","orë","ditë","javë","muaj","vjet"), sep)

        // Japanese, Traditional Chinese and Thai put a space between the count and the unit, as
        // CLDR writes them ("5 分"); Simplified Chinese and Korean do not.
        "ja" -> buildFormatter(locale, u2("秒","分","時間","日","週間","ヶ月","年",
                                   "秒","分","時間","日","週間","ヶ月","年"), " ")
        "ko" -> buildFormatter(locale, u2("초","분","시간","일","주","달","년",
                                   "초","분","시간","일","주","달","년"), "")
        // A bare 月 after a count would name a month of the year ("2月" is February).
        "zh-Hant", "zh-TW", "zh-HK" -> buildFormatter(locale, u2("秒","分鐘","小時","天","週","個月","年",
                                               "秒","分鐘","小時","天","週","個月","年"), " ")
        "zh", "zh-Hans" -> buildFormatter(locale, u2("秒","分钟","小时","天","周","个月","年",
                                   "秒","分钟","小时","天","周","个月","年"), "")
        "th" -> buildFormatter(locale, u2("วินาที","นาที","ชั่วโมง","วัน","สัปดาห์","เดือน","ปี",
                                   "วินาที","นาที","ชั่วโมง","วัน","สัปดาห์","เดือน","ปี"), " ")
        // "tiếng" is an hour as a length of time; "giờ" is the hour on a clock.
        "vi" -> buildFormatter(locale, u2("giây","phút","tiếng","ngày","tuần","tháng","năm",
                                   "giây","phút","tiếng","ngày","tuần","tháng","năm"), " ")
        "iu" -> buildFormatter(locale, u4("ᓯᑲᓐᑎ","ᓯᑲᓐᑎᒃ","ᓯᑲᓐᑎᑦ","ᓯᑲᓐᑎᑦ",
                                   "ᒥᓂᑎ","ᒥᓂᑎᒃ","ᒥᓂᑎᑦ","ᒥᓂᑎᑦ",
                                   "ᐃᑲᕐᕋᖅ","ᐃᑲᕐᕋᒃ","ᐃᑲᕐᕋᐃᑦ","ᐃᑲᕐᕋᐃᑦ",
                                   "ᐅᓪᓗᖅ","ᐅᓪᓗᒃ","ᐅᓪᓗᐃᑦ","ᐅᓪᓗᐃᑦ",
                                   "ᐱᓇᓱᐊᕈᓯᖅ","ᐱᓇᓱᐊᕈᓯᒃ","ᐱᓇᓱᐊᕈᓰᑦ","ᐱᓇᓱᐊᕈᓰᑦ",
                                   "ᑕᖅᑭᖅ","ᑕᖅᑭᒃ","ᑕᖅᑮᑦ","ᑕᖅᑮᑦ",
                                   "ᐊᕐᕌᒍ","ᐊᕐᕌᒍᒃ","ᐊᕐᕌᒍᐃᑦ","ᐊᕐᕌᒍᐃᑦ"), " ")

        "hi" -> buildFormatter(locale, u2("सेकंड","मिनट","घंटा","दिन","सप्ताह","महीना","वर्ष",
                                   "सेकंड","मिनट","घंटे","दिन","सप्ताह","महीने","वर्ष"), " ")
        "fa" -> buildFormatter(locale, u2("ثانیه","دقیقه","ساعت","روز","هفته","ماه","سال",
                                   "ثانیه","دقیقه","ساعت","روز","هفته","ماه","سال"), " ")
        // Two takes the plural with its numeral ("2 דקות"); the dual words carry no numeral.
        "he" -> buildFormatter(locale, u2("שנייה","דקה","שעה","יום","שבוע","חודש","שנה",
                                   "שניות","דקות","שעות","ימים","שבועות","חודשים","שנים"), " ")

        "tr" -> buildFormatter(locale, u2("saniye","dakika","saat","gün","hafta","ay","yıl",
                                   "saniye","dakika","saat","gün","hafta","ay","yıl"), " ")
        "az" -> buildFormatter(locale, u2("saniyə","dəqiqə","saat","gün","həftə","ay","il",
                                   "saniyə","dəqiqə","saat","gün","həftə","ay","il"), " ")
        "uz" -> buildFormatter(locale, u2("soniya","daqiqa","soat","kun","hafta","oy","yil",
                                   "soniya","daqiqa","soat","kun","hafta","oy","yil"), " ")
        "kk" -> buildFormatter(locale, u2("секунд","минут","сағат","күн","апта","ай","жыл",
                                   "секунд","минут","сағат","күн","апта","ай","жыл"))

        "fi" -> buildFormatter(locale, u2("sekunti","minuutti","tunti","päivä","viikko","kuukausi","vuosi",
                                   "sekuntia","minuuttia","tuntia","päivää","viikkoa","kuukautta","vuotta"))
        "et" -> buildFormatter(locale, u2("sekund","minut","tund","päev","nädal","kuu","aasta",
                                   "sekundit","minutit","tundi","päeva","nädalat","kuud","aastat"))
        "hu" -> buildFormatter(locale, u2("másodperc","perc","óra","nap","hét","hónap","év",
                                   "másodperc","perc","óra","nap","hét","hónap","év"))
        "el" -> buildFormatter(locale, u2("δευτερόλεπτο","λεπτό","ώρα","ημέρα","εβδομάδα","μήνας","έτος",
                                   "δευτερόλεπτα","λεπτά","ώρες","ημέρες","εβδομάδες","μήνες","έτη"))
        "eu" -> buildFormatter(locale, u2("segundo","minutu","ordu","egun","aste","hilabete","urte",
                                   "segundo","minutu","ordu","egun","aste","hilabete","urte"))
        "hy" -> buildFormatter(locale, u2("վայրկյան","րոպե","ժամ","օր","շաբաթ","ամիս","տարի",
                                   "վայրկյան","րոպե","ժամ","օր","շաբաթ","ամիս","տարի"))
        "ka" -> buildFormatter(locale, u2("წამი","წუთი","საათი","დღე","კვირა","თვე","წელი",
                                   "წამი","წუთი","საათი","დღე","კვირა","თვე","წელი"))

        else -> if (tag == "en") buildFormatter(locale, ENGLISH_DURATION_UNITS) else buildWrittenDurationFormatter("en", locale, style)
    }
}

// ── Lazy cache ────────────────────────────────────────────────────────────────

@Volatile private var durationCache = emptyMap<Pair<String, RelativeStyle>, DurationWriter>()

/**
 * Retrieves the [DurationFormatter] for a given [Locale], building and caching it on first use.
 * Falls back from the most specific data the locale's script and region have to its language, then
 * to English: "de-CH" → "de", "zh-Hant-US" → "zh-Hant". The script decides before the region, so
 * `zh-Hant` reads Traditional Chinese whatever its region, and a locale that names no script reads
 * the one its region implies ("zh-TW" and "zh-MO" are Traditional, "zh-SG" Simplified).
 *
 * The formatter scales a duration to its most significant unit, a second to a year, as
 * [formatReadable] does when it is given no bounds.
 */
fun durationFormatterFor(locale: Locale, style: RelativeStyle = RelativeStyle.Long): DurationFormatter =
    durationWriterFor(locale, style).formatter

/** Retrieves the [DurationWriter] for [locale], resolved and cached as [durationFormatterFor] describes. */
internal fun durationWriterFor(locale: Locale, style: RelativeStyle): DurationWriter {
    for (currentTag in lookupTags(locale)) {
        val key = currentTag to style
        val cached = durationCache[key]
        if (cached != null) return cached
        if (isDurationTagSupported(currentTag)) return cacheWriter(key, buildDurationWriter(currentTag, locale, style))
    }
    val defaultKey = "en" to style
    return durationCache[defaultKey] ?: cacheWriter(defaultKey, buildDurationWriter("en", Locales.English, style))
}

private fun cacheWriter(key: Pair<String, RelativeStyle>, built: DurationWriter): DurationWriter {
    val oldCache = durationCache
    if (!oldCache.containsKey(key)) {
        durationCache = if (oldCache.size >= 150) mapOf(key to built) else oldCache + (key to built)
    }
    return built
}
