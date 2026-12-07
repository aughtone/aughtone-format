package io.github.aughtone.readable.skill

import io.github.aughtone.readable.Locales
import io.github.aughtone.readable.duration.ReadableDurationUnit
import io.github.aughtone.readable.duration.formatReadable
import io.github.aughtone.readable.duration.formatReadableClock
import io.github.aughtone.readable.duration.parseReadableOrNull
import io.github.aughtone.readable.financial.CurrencySymbol
import io.github.aughtone.readable.financial.formatReadable
import io.github.aughtone.readable.list.formatReadableList
import io.github.aughtone.readable.metrics.DataSizeScale
import io.github.aughtone.readable.metrics.formatReadable
import io.github.aughtone.readable.metrics.formatReadableDataSize
import io.github.aughtone.readable.number.formatReadable
import io.github.aughtone.readable.number.formatReadableAbbreviated
import io.github.aughtone.readable.number.formatReadablePercent
import io.github.aughtone.readable.ordinality.formatReadableOrdinal
import io.github.aughtone.readable.relative.formatReadableRelative
import io.github.aughtone.types.financial.Currency
import io.github.aughtone.types.financial.Money
import io.github.aughtone.types.quantitative.Distance
import io.github.aughtone.types.units.UnitOfMeasure
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The usage example from this module's dependency skill, kept compiling and kept true.
 *
 * It lives in its own package and imports exactly what the skill tells a reader to import, so an
 * example that needs an import the skill does not list fails here before it reaches anyone. When
 * this test changes, change the example in `SKILL.md` to match.
 */
class SkillExampleTest {

    private val usd = Currency(code = "USD", number = 840, digits = 2, name = "US Dollar", symbol = "$")
    private val cad = Currency(code = "CAD", number = 124, digits = 2, name = "Canadian Dollar", symbol = "$")

    @Test
    fun theSkillExampleCompilesAndProducesTheOutputItClaims() {
        assertEquals("1 week", 7.days.formatReadable(locale = Locales.English))
        assertEquals("1 minute 30 seconds", 90.seconds.formatReadable(locale = Locales.English, units = 2))
        assertEquals("10 days", 10.days.formatReadable(locale = Locales.English, largestUnit = ReadableDurationUnit.Day))
        assertEquals("1:05", 65.seconds.formatReadableClock(Locales.English))
        assertEquals(90.minutes, Duration.parseReadableOrNull("1h 30m"))
        assertEquals("1.5K", 1500.0.formatReadableAbbreviated(Locales.English))
        assertEquals("1,234.6", 1234.56.formatReadable(Locales.English, precision = 1))
        assertEquals("26%", 0.256.formatReadablePercent(Locales.English))
        assertEquals("25.6%", 0.256.formatReadablePercent(Locales.English, precision = 1))
        assertEquals("25%", 25.formatReadablePercent(Locales.English, outOfHundred = true))
        assertEquals("1 MiB", 1048576L.formatReadableDataSize(UnitOfMeasure.Byte, Locales.English))
        assertEquals("1.5 MB", 1500000L.formatReadableDataSize(locale = Locales.English, scale = DataSizeScale.Decimal))
        assertEquals("1.5 km", Distance(1500.0).formatReadable(Locales.English))
        assertEquals("$1,234.56", Money(123456L, usd).formatReadable(Locales.English))
        assertEquals("CA$5.00", Money(500L, cad).formatReadable(Locales.English))
        assertEquals("$5.00", Money(500L, cad).formatReadable(Locales.English, symbol = CurrencySymbol.Narrow))
        assertEquals("1st", 1.formatReadableOrdinal(Locales.English))

        assertEquals(
            "Monday, Wednesday, and Friday",
            listOf("Monday", "Wednesday", "Friday").formatReadableList(Locales.English)
        )

        val now = Instant.parse("2026-01-15T12:00:00Z")
        assertEquals("8 minutes ago", (now - 8.minutes).formatReadableRelative(now = now, locale = Locales.English))
    }
}
