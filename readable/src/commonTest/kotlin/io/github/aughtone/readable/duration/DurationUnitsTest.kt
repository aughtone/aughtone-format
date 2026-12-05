package io.github.aughtone.readable.duration

import io.github.aughtone.readable.Locales
import io.github.aughtone.readable.relative.RelativeStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Durations in more than one unit, held between a largest and a smallest unit, and as a clock. */
class DurationUnitsTest {

    private val english = Locales.English

    private fun long(duration: Duration, units: Int) = duration.formatReadable(locale = english, units = units)
    private fun short(duration: Duration, units: Int) = duration.formatReadable(RelativeStyle.Short, english, units)

    @Test
    fun severalUnitsStartAtTheLargestAndGoDown() {
        assertEquals("1 minute 30 seconds", long(90.seconds, 2))
        assertEquals("2 hours 15 minutes", long(2.hours + 15.minutes, 2))
        assertEquals("1 hour 2 minutes 5 seconds", long(3_725.seconds, 3))
        assertEquals("1m 5s", short(65.seconds, 2))
        assertEquals("1h 2m", short(3_725.seconds, 2))
        assertEquals("1h 2m 5s", short(3_725.seconds, 3))
        assertEquals("3 days 4 hours", long(3.days + 4.hours + 20.minutes, 2))
    }

    @Test
    fun askingForMoreUnitsThanThereAreShowsThoseThereAre() {
        assertEquals("1 minute 30 seconds", long(90.seconds, 5))
        assertEquals("5 seconds", long(5.seconds, 3))
    }

    @Test
    fun aPartThatIsZeroIsLeftOut() {
        assertEquals("2 hours", long(2.hours, 2))
        assertEquals("2 hours", long(2.hours, 3))
        assertEquals("1 hour 5 seconds", long(1.hours + 5.seconds, 3))
        assertEquals("1h 5s", short(1.hours + 5.seconds, 3))
        assertEquals("1 day", long(1.days + 20.seconds, 2))
    }

    @Test
    fun theLastUnitShownIsRounded() {
        assertEquals("1 hour 2 minutes", long(3_725.seconds, 2))
        assertEquals("1 hour 3 minutes", long(3_750.seconds, 2))
        assertEquals("1 minute 31 seconds", long(90_500.milliseconds, 2))
        assertEquals("1 minute 30 seconds", long(90_499.milliseconds, 2))
    }

    @Test
    fun aPartThatRoundsUpToAWholeLargerUnitCarriesIntoIt() {
        assertEquals("1 minute", long(59_600.milliseconds, 2))
        assertEquals("1 hour", long(59.minutes + 59_600.milliseconds, 2))
        assertEquals("59 minutes 59 seconds", long(3_599.seconds, 2))
        assertEquals("1 day", long(23.hours + 59.minutes + 40.seconds, 2))
        assertEquals("2 hours", long(1.hours + 59.minutes + 59_700.milliseconds, 3))
        assertEquals("1 week", long(6.days + 23.hours + 40.minutes, 2))
    }

    @Test
    fun weeksAreCountedOnlyWhenTheWeekComesFirst() {
        assertEquals("1 week 3 days", long(10.days, 2))
        assertEquals("4 weeks", long(28.days, 2))
        assertEquals("4 weeks 1 day", long(29.days, 2))
        assertEquals("1 month", long(30.days, 2))
        assertEquals("1 month 10 days", long(40.days, 2))
        assertEquals("1 year 1 month", long(400.days, 2))
        assertEquals("1 year 1 month 5 days", long(400.days, 3))
        assertEquals("1w 3d", short(10.days, 2))
        assertEquals("1y 1mo 5d", short(400.days, 3))
    }

    @Test
    fun twelveThirtyDayMonthsAreWrittenAsTheYear() {
        assertEquals("11 months 29 days", long(359.days, 2))
        assertEquals("1 year", long(362.days, 2))
        assertEquals("1 year", long(365.days, 2))
        assertEquals("1 year", long(366.days, 2))
        assertEquals("1 year 1 day", long(366.days, 3))
        assertEquals("1 year 11 months 29 days", long(724.days, 3))
        assertEquals("2 years", long(727.days, 3))
    }

    @Test
    fun aDurationThatRoundsToNothingReadsAsNow() {
        assertEquals("now", long(Duration.ZERO, 2))
        assertEquals("now", long(420.milliseconds, 2))
        assertEquals("1 second", long(600.milliseconds, 2))
        assertEquals("jetzt", 100.milliseconds.formatReadable(locale = Locales.German, units = 3))
    }

    @Test
    fun aNegativeDurationReadsAsItsMagnitude() {
        assertEquals("1 minute 30 seconds", long((-90).seconds, 2))
        assertEquals("10 days", (-10).days.formatReadable(locale = english, largestUnit = ReadableDurationUnit.Day))
    }

    @Test
    fun millisecondsAreShownWhenTheyAreTheSmallestUnit() {
        val ms = ReadableDurationUnit.Millisecond
        assertEquals("420 milliseconds", 420.milliseconds.formatReadable(locale = english, smallestUnit = ms))
        assertEquals("1 millisecond", 1.milliseconds.formatReadable(locale = english, smallestUnit = ms))
        assertEquals("420ms", 420.milliseconds.formatReadable(RelativeStyle.Short, english, smallestUnit = ms))
        assertEquals("2 seconds", 1_500.milliseconds.formatReadable(locale = english, smallestUnit = ms))
        assertEquals("1 second 500 milliseconds", 1_500.milliseconds.formatReadable(locale = english, units = 2, smallestUnit = ms))
        assertEquals("1s 500ms", 1_500.milliseconds.formatReadable(RelativeStyle.Short, english, 2, smallestUnit = ms))
        assertEquals("1 minute 500 milliseconds", (1.minutes + 500.milliseconds).formatReadable(locale = english, units = 3, smallestUnit = ms))
    }

    @Test
    fun millisecondsRoundAndCarryLikeEveryOtherUnit() {
        val ms = ReadableDurationUnit.Millisecond
        assertEquals("now", 400.microseconds.formatReadable(locale = english, smallestUnit = ms))
        assertEquals("1 millisecond", 600.microseconds.formatReadable(locale = english, smallestUnit = ms))
        assertEquals("999 milliseconds", 999_400.microseconds.formatReadable(locale = english, smallestUnit = ms))
        assertEquals("1 second", 999_600.microseconds.formatReadable(locale = english, smallestUnit = ms))
        assertEquals("1 second", 999_600.microseconds.formatReadable(locale = english, units = 2, smallestUnit = ms))
        assertEquals("1 second 1 millisecond", 1_000_600.microseconds.formatReadable(locale = english, units = 2, smallestUnit = ms))
    }

    @Test
    fun theLargestUnitCapsTheUnit() {
        assertEquals("10 days", 10.days.formatReadable(locale = english, largestUnit = ReadableDurationUnit.Day))
        assertEquals("200 days", 200.days.formatReadable(locale = english, largestUnit = ReadableDurationUnit.Day))
        assertEquals("90 minutes", 90.minutes.formatReadable(locale = english, largestUnit = ReadableDurationUnit.Minute))
        assertEquals("3 hours", 3.hours.formatReadable(locale = english, largestUnit = ReadableDurationUnit.Day))
        assertEquals("7200 seconds", 2.hours.formatReadable(locale = english, largestUnit = ReadableDurationUnit.Second))
        assertEquals("200d", 200.days.formatReadable(RelativeStyle.Short, english, largestUnit = ReadableDurationUnit.Day))
    }

    @Test
    fun theCapCanBeAWeekAMonthOrAYear() {
        assertEquals("9 weeks", 60.days.formatReadable(locale = english, largestUnit = ReadableDurationUnit.Week))
        assertEquals("18 months", 540.days.formatReadable(locale = english, largestUnit = ReadableDurationUnit.Month))
        assertEquals("1 year", 540.days.formatReadable(locale = english, largestUnit = ReadableDurationUnit.Year))
        assertEquals("1 week", 10.days.formatReadable(locale = english, largestUnit = ReadableDurationUnit.Year))
    }

    @Test
    fun withoutACapTheUnitIsChosenAsItAlwaysWas() {
        assertEquals("1 week", 10.days.formatReadable(locale = english))
        assertEquals("25 days", 25.days.formatReadable(locale = english))
        assertEquals("7 months", 200.days.formatReadable(locale = english))
        assertEquals("2 minutes", 90.seconds.formatReadable(locale = english))
        assertEquals("1 minute", 65.seconds.formatReadable(locale = english))
        assertEquals("now", 420.milliseconds.formatReadable(locale = english))
    }

    @Test
    fun theSmallestUnitIsTheOneAShorterDurationIsCountedIn() {
        val minute = ReadableDurationUnit.Minute
        assertEquals("now", 20.seconds.formatReadable(locale = english, smallestUnit = minute))
        assertEquals("1 minute", 40.seconds.formatReadable(locale = english, smallestUnit = minute))
        assertEquals("2 minutes", 90.seconds.formatReadable(locale = english, units = 2, smallestUnit = minute))
        assertEquals("1 hour 2 minutes", 3_725.seconds.formatReadable(locale = english, units = 3, smallestUnit = minute))
        assertEquals("4 weeks", 25.days.formatReadable(locale = english, smallestUnit = ReadableDurationUnit.Week))
    }

    @Test
    fun theBoundsWorkWithSeveralUnits() {
        val day = ReadableDurationUnit.Day
        val hour = ReadableDurationUnit.Hour
        assertEquals("10 days", 10.days.formatReadable(locale = english, units = 2, largestUnit = day))
        assertEquals("10 days 12 hours", (10.days + 12.hours).formatReadable(locale = english, units = 2, largestUnit = day))
        assertEquals("100 hours 30 minutes", (100.hours + 30.minutes).formatReadable(locale = english, units = 2, largestUnit = hour))
        assertEquals("9 weeks 4 days", 67.days.formatReadable(locale = english, units = 2, largestUnit = ReadableDurationUnit.Week))
        assertEquals("14 months 3 days", 423.days.formatReadable(locale = english, units = 2, largestUnit = ReadableDurationUnit.Month))
        assertEquals("36 hours", 36.hours.formatReadable(locale = english, units = 2, largestUnit = hour, smallestUnit = hour))
        assertEquals("37 hours", (36.hours + 40.minutes).formatReadable(locale = english, units = 2, largestUnit = hour, smallestUnit = hour))
    }

    @Test
    fun boundsThatCannotHoldAreRejected() {
        assertFailsWith<IllegalArgumentException> { 5.seconds.formatReadable(locale = english, units = 0) }
        assertFailsWith<IllegalArgumentException> { 5.seconds.formatReadable(locale = english, units = -1) }
        assertFailsWith<IllegalArgumentException> {
            5.seconds.formatReadable(locale = english, largestUnit = ReadableDurationUnit.Second, smallestUnit = ReadableDurationUnit.Minute)
        }
    }

    @Test
    fun anInfiniteDurationIsWrittenAndDoesNotFail() {
        assertTrue(Duration.INFINITE.formatReadable(locale = english, units = 3).endsWith(" days"))
        assertTrue(Duration.INFINITE.formatReadable(locale = english, largestUnit = ReadableDurationUnit.Day).endsWith(" days"))
        assertTrue((-Duration.INFINITE).formatReadable(locale = english, units = 2).contains(" years"))
        assertTrue(Duration.INFINITE.formatReadableClock(english).isNotEmpty())
    }

    @Test
    fun thePartsAreJoinedAsTheLanguageJoinsMeasures() {
        val hms = 3_725.seconds
        assertEquals("1 Minute, 30 Sekunden", 90.seconds.formatReadable(locale = Locales.German, units = 2))
        assertEquals("1 Stunde, 2 Minuten und 5 Sekunden", hms.formatReadable(locale = Locales.German, units = 3))
        assertEquals("1 Std., 2 Min.", hms.formatReadable(RelativeStyle.Short, Locales.German, 2))
        assertEquals("1 minute 30 secondes", 90.seconds.formatReadable(locale = Locales.French, units = 2))
        assertEquals("1 h 2 min", hms.formatReadable(RelativeStyle.Short, Locales.French, 2))
        assertEquals("1 минута 30 секунд", 90.seconds.formatReadable(locale = Locales.Russian, units = 2))
        assertEquals("1 hora 2 minutos", hms.formatReadable(locale = Locales.Spanish, units = 2))
        assertEquals("dakika 1 na sekunde 30", 90.seconds.formatReadable(locale = Locales.Swahili, units = 2))
    }

    @Test
    fun languagesThatSpaceTheUnitSpaceTheParts() {
        val hms = 3_725.seconds
        assertEquals("1 時間 2 分 5 秒", hms.formatReadable(locale = Locales.Japanese, units = 3))
        assertEquals("1 小時 2 分鐘 5 秒", hms.formatReadable(locale = Locales.TraditionalChinese, units = 3))
        assertEquals("1小时2分钟5秒", hms.formatReadable(locale = Locales.Chinese, units = 3))
        assertEquals("1시간 2분 5초", hms.formatReadable(locale = Locales.Korean, units = 3))
    }

    @Test
    fun eachPartTakesThePluralFormOfItsOwnCount() {
        assertEquals("2 минуты 5 секунд", 125.seconds.formatReadable(locale = Locales.Russian, units = 2))
        assertEquals("5 минут 1 секунда", 301.seconds.formatReadable(locale = Locales.Russian, units = 2))
        assertEquals("1 hodina 2 minuty", 3_725.seconds.formatReadable(locale = Locales.Czech, units = 2))
    }

    @Test
    fun englishOutputIsReadBackByTheParser() {
        val ms = ReadableDurationUnit.Millisecond
        val cases = listOf(90.seconds, 3_720.seconds, 10.days, 40.days, 400.days, 2.hours, 1_500.milliseconds, 59.seconds)
        for (duration in cases) {
            for (style in listOf(RelativeStyle.Long, RelativeStyle.Short)) {
                val text = duration.formatReadable(style, english, units = 4, smallestUnit = ms)
                assertEquals(duration, Duration.parseReadable(text), "$style \"$text\"")
            }
        }
    }

    @Test
    fun theClockFormCountsMinutesAndSecondsAndThenHours() {
        assertEquals("1:05", 65.seconds.formatReadableClock(english))
        assertEquals("0:05", 5.seconds.formatReadableClock(english))
        assertEquals("0:00", Duration.ZERO.formatReadableClock(english))
        assertEquals("59:59", 3_599.seconds.formatReadableClock(english))
        assertEquals("1:00:00", 3_600.seconds.formatReadableClock(english))
        assertEquals("1:02:03", 3_723.seconds.formatReadableClock(english))
        assertEquals("25:00:03", (25.hours + 3.seconds).formatReadableClock(english))
        assertEquals("100:00:00", 100.hours.formatReadableClock(english))
    }

    @Test
    fun theClockFormCutsToTheSecondAndDropsTheSign() {
        assertEquals("0:59", 59_900.milliseconds.formatReadableClock(english))
        assertEquals("0:00", 999.milliseconds.formatReadableClock(english))
        assertEquals("1:05", (-65).seconds.formatReadableClock(english))
    }

    @Test
    fun theClockFormUsesTheLocalesSeparator() {
        assertEquals("1.02.03", 3_723.seconds.formatReadableClock(Locales.Finnish))
        assertEquals("1.05", 65.seconds.formatReadableClock(Locales.Danish))
        assertEquals("1.02.03", 3_723.seconds.formatReadableClock(Locales.Indonesian))
        assertEquals("1:02:03", 3_723.seconds.formatReadableClock(Locales.German))
        assertEquals("1:02:03", 3_723.seconds.formatReadableClock(Locales.Arabic))
    }
}
