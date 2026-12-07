package io.github.aughtone.readable.duration

import io.github.aughtone.readable.list.joinedWith
import io.github.aughtone.readable.localeOfTag
import io.github.aughtone.readable.relative.RelativeStyle
import io.github.aughtone.types.locale.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Duration phrases checked against what Unicode CLDR says, through the generated fixtures. */
class DurationCldrTest {

    private fun durationOf(unit: String, count: Int): Duration = when (unit) {
        "second" -> count.seconds
        "minute" -> count.minutes
        "hour" -> count.hours
        "day" -> count.days
        "week" -> (count * 7).days
        "month" -> (count * 30).days
        "year" -> (count * 365).days
        else -> error("unknown unit $unit")
    }

    /** A locale for a CLDR identifier, as the library would be given it. */
    private fun localeOf(id: String): Locale = when (id) {
        "nb" -> Locale(languageCode = "nb", displayName = id)
        else -> localeOfTag(id)
    }

    /**
     * Checks each case of [fixture] at [style]. A short phrase is CLDR's unless CLDR's is longer
     * than the library's long phrase, which is then used instead.
     */
    private fun check(fixture: Map<String, String>, style: RelativeStyle) {
        assertTrue(fixture.isNotEmpty())
        var cldrPhrases = 0
        for ((language, cases) in fixture) {
            val locale = localeOf(language)
            for (line in cases.trim().lines()) {
                val (unit, count, phrase) = line.split('|')
                val duration = durationOf(unit, count.toInt())
                val long = duration.formatReadable(RelativeStyle.Long, locale)
                val expected = if (style == RelativeStyle.Short && visibleLength(phrase) > visibleLength(long)) long else phrase
                // Zero seconds reads as "now", which the fixture does not sample.
                assertEquals(expected, duration.formatReadable(style, locale), "$language $style: $count $unit")
                if (expected == phrase) cldrPhrases++
            }
        }
        assertTrue(cldrPhrases > 0, "no phrase came from CLDR")
    }

    @Test
    fun longPhrasesMatchCldr() = check(durationCldrFixture, RelativeStyle.Long)

    @Test
    fun shortPhrasesMatchCldr() = check(shortDurationCldrFixture, RelativeStyle.Short)

    @Test
    fun millisecondPhrasesMatchCldr() {
        assertTrue(millisecondCldrFixture.size > 60)
        for ((language, cases) in millisecondCldrFixture) {
            val locale = localeOf(language)
            for (line in cases.trim().lines()) {
                val (count, long, short) = line.split('|')
                val duration = count.toInt().milliseconds
                val ms = ReadableDurationUnit.Millisecond
                assertEquals(long, duration.formatReadable(RelativeStyle.Long, locale, smallestUnit = ms), "$language long: $count")
                // English writes its own short form; elsewhere a short phrase is CLDR's unless
                // CLDR's is longer than the long phrase.
                val expected = when {
                    language == "en" -> "${count}ms"
                    visibleLength(short) > visibleLength(long) -> long
                    else -> short
                }
                assertEquals(expected, duration.formatReadable(RelativeStyle.Short, locale, smallestUnit = ms), "$language short: $count")
            }
        }
    }

    @Test
    fun partsAreJoinedAsCldrJoinsAUnitList() {
        assertTrue(durationListCldrFixture.size > 60)
        for ((language, cases) in durationListCldrFixture) {
            val patterns = cldrDurationListPatterns.getValue(language)
            val elements = listOf("A", "B", "C", "D", "E")
            for ((index, expected) in cases.trim().lines().withIndex()) {
                assertEquals(expected, elements.take(index + 2).joinedWith(patterns), "$language: ${index + 2} elements")
            }
        }
    }

    @Test
    fun theJoiningReachesTheFormatterInEveryLanguage() {
        for ((language, cases) in durationListCldrFixture) {
            val locale = localeOf(language)
            val two = cases.trim().lines().first()
            val parts = listOf(1.hours, 2.minutes).map { it.formatReadable(RelativeStyle.Long, locale) }
            val expected = two.replace("A", "\u0000").replace("B", parts[1]).replace("\u0000", parts[0])
            assertEquals(expected, (1.hours + 2.minutes).formatReadable(RelativeStyle.Long, locale, units = 2), language)
        }
    }

    @Test
    fun theClockFormMatchesCldr() {
        assertTrue(clockCldrFixture.size > 60)
        for ((language, expected) in clockCldrFixture) {
            assertEquals(expected, 3_725.seconds.formatReadableClock(localeOf(language)), language)
        }
    }
}
