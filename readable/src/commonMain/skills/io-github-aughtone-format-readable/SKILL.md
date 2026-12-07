---
name: io-github-aughtone-format-readable
description: >-
  The human-readable-text member of the aughtone-format family, for Kotlin
  Multiplatform. Show how long ago something happened or how soon it will ("8
  minutes ago", "in 3 days", "yesterday"); a duration in words ("2 hours", "1
  minute 30 seconds") or as a timer ("1:05"), or read one from text ("1h 30m");
  a date or time with only the fields you choose, laid out as the locale does
  ("Jun 1", a month and day without the year); file sizes (KiB or MB);
  distances, speeds and metric units ("1.5 km"); numbers with thousands
  separators or as compact numbers ("1.5K"); percentages ("25%"); ordinals
  ("1st"); money ("$1,234.56", "1 234,56 €"); latitude/longitude in decimal
  degrees or DMS; a compass bearing ("225° (SW)"); a time zone's name; and a
  list joined with "and" or "or". Localized with plural rules. Output is prose,
  never a value to parse back. For styled dates ("Jan 12, 1952") use
  io.github.aughtone:format-datetime; for exact identifier notation (masked
  cards, IBAN, IP) use io.github.aughtone:format-identifiers.
license: Apache-2.0
metadata:
  version: "4.5.0"
  repository: https://github.com/aughtone/aughtone-format
---

# io.github.aughtone:format-readable

## What it solves

Turning a raw value into the short, localized phrase a person reads:

- Relative time — "8 minutes ago", "Tomorrow", "in 3 days" — from an `Instant`, `LocalDateTime`, `LocalDate`, `LocalTime`, or `Duration`.
- Scaled units — "1.5 km", "500 m", data sizes in binary ("1 KiB", "1 MiB") or decimal ("1.5 MB") steps, SI metric quantities.
- Numbers — grouped ("1,234.6"), abbreviated the locale's way ("1.5K", "1,5 Mio.", "150万") or with SI prefixes ("1.5k", "2.5G"), and ordinals ("1st", "1er").
- Percentages — "25%", "25 %" in French, "%25" in Turkish.
- Money — "$1,234.56", "1 234,56 €", "-$12.00".
- Geo — coordinates as decimal degrees or DMS, azimuths "225° (SW)", altitudes.
- Dates and times with only the fields you choose — "Jun 1", "1. Juni", "Sat 4:05 PM", "June 2024" — laid out as each locale lays out that set of fields.
- Time zones — "Coordinated Universal Time".
- Lists — locale-correct joining: "Monday, Wednesday, and Friday" / "lundi, mercredi et vendredi".

Reach for it instead of assembling these strings by hand — the plural rules, unit thresholds, and locale grouping are the whole point.

**Called from Kotlin only.** The library publishes Kotlin Multiplatform artifacts (common, JVM, Android, iOS, macOS, Linux, Windows, JavaScript and Wasm); there is no separate Swift or JavaScript API.

## How it is meant to be used

Almost everything is an extension named `formatReadable…`, and nearly every formatter takes `locale: Locale = Locale.current` (that is `io.github.aughtone.types.locale.Locale` — *not* `java.util.Locale`). Predefined locales live in `Locales` (e.g. `Locales.English`, `Locales.French`).

**Each family lives in its own sub-package, and a star import of `io.github.aughtone.readable.*` reaches none of them** — it brings in only `Locales`, `PluralCategory`, `pluralCategoryFor` and `ordinalCategoryFor`. Import each formatter from its package: `duration`, `fields`, `financial`, `geo`, `list`, `metrics`, `number`, `ordinality`, `quantitative`, `relative`, `time`. Symptom: `Unresolved reference: formatReadable…` although the dependency is present.

```kotlin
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
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

val usd = Currency(code = "USD", number = 840, digits = 2, name = "US Dollar", symbol = "$")
val cad = Currency(code = "CAD", number = 124, digits = 2, name = "Canadian Dollar", symbol = "$")

7.days.formatReadable(locale = Locales.English)                 // "1 week": one unit, rounded
90.seconds.formatReadable(locale = Locales.English, units = 2)  // "1 minute 30 seconds"
10.days.formatReadable(locale = Locales.English, largestUnit = ReadableDurationUnit.Day)  // "10 days", not "1 week"
65.seconds.formatReadableClock(Locales.English)                 // "1:05"
Duration.parseReadableOrNull("1h 30m")                          // 90 minutes; null for text it cannot read
1500.0.formatReadableAbbreviated(Locales.English)               // "1.5K": the locale's compact form
1234.56.formatReadable(Locales.English, precision = 1)          // "1,234.6"
0.256.formatReadablePercent(Locales.English)                     // "26%": a fraction, to no decimal places by default
0.256.formatReadablePercent(Locales.English, precision = 1)      // "25.6%"
25.formatReadablePercent(Locales.English, outOfHundred = true)   // "25%": already out of a hundred
1048576L.formatReadableDataSize(UnitOfMeasure.Byte, Locales.English)  // "1 MiB": binary steps of 1,024
1500000L.formatReadableDataSize(locale = Locales.English, scale = DataSizeScale.Decimal)  // "1.5 MB": steps of 1,000
Distance(1500.0).formatReadable(Locales.English)                // "1.5 km"
Money(123456L, usd).formatReadable(Locales.English)             // "$1,234.56"
Money(500L, cad).formatReadable(Locales.English)                // "CA$5.00": the locale's symbol, not cad.symbol
Money(500L, cad).formatReadable(Locales.English, symbol = CurrencySymbol.Narrow)  // "$5.00"
1.formatReadableOrdinal(Locales.English)                        // "1st"

// Locale-correct list joining
listOf("Monday", "Wednesday", "Friday").formatReadableList(Locales.English)  // "Monday, Wednesday, and Friday"

// Relative time: pin `now` explicitly (see traps)
val now = Clock.System.now()
(now - 8.minutes).formatReadableRelative(now = now, locale = Locales.English)  // "8 minutes ago"
```

A date or a time with only the fields you choose comes from `formatReadableFields`, in `io.github.aughtone.readable.fields`, on `LocalDate`, `LocalTime`, `LocalDateTime` and `Instant`. Name the fields — as a `ReadableFields` value, in a builder block, or as a CLDR skeleton — and the locale lays them out; the three forms give the same text:

```kotlin
import io.github.aughtone.datetime.format.TextWidth
import io.github.aughtone.readable.fields.ReadableFields
import io.github.aughtone.readable.fields.formatReadableFields
import io.github.aughtone.types.locale.localeFor
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

val june1 = LocalDate(2024, 6, 1)
june1.formatReadableFields(ReadableFields.MonthDay, localeFor("en-US")!!)              // "Jun 1"
june1.formatReadableFields(localeFor("de")!!) { month(TextWidth.Abbreviated); day() }  // "1. Juni"
june1.formatReadableFields("MMMd", localeFor("ja")!!)                                  // "6月1日"
LocalDateTime(2024, 6, 1, 16, 5).formatReadableFields(ReadableFields.WeekdayHourMinute, localeFor("en-US")!!, is24HourFormat = false)  // "Sat 4:05 PM"

// A range of the same fields: what both ends share is written once
june1.formatReadableFieldsRange(LocalDate(2024, 6, 3), ReadableFields.MonthDay, localeFor("en-US")!!)   // "Jun 1 – 3"
june1.formatReadableFieldsRange(LocalDate(2024, 9, 30), "MMMd", localeFor("de")!!)                      // "1. Juni – 30. Sept."
```

The `geo`/`quantitative` families split by package: `Coordinates` extensions are in `io.github.aughtone.readable.quantitative`, `GeoPoint` extensions in `io.github.aughtone.readable.geo`. **Import `Altitude.formatReadable` and `Azimuth.formatReadable` from `io.github.aughtone.readable.quantitative`**, the package of their types. Identical copies are still declared in `…readable.geo`, deprecated since 4.2.0 and removed in 5.0.0, so a star import of both packages is ambiguous until then. Symptom: `Overload resolution ambiguity` on `altitude.formatReadable()`, or a deprecation warning — import the `quantitative` one by name.

**Some entry points have no default locale and must be given one:** `formatDecimalDegrees(locale)` and `formatDegreesMinutesSeconds(locale)` (on both `Coordinates` and `GeoPoint`), `pluralCategoryFor(locale, n)` / `ordinalCategoryFor(locale, n)`, `cardinalDirectionsFor(locale)`, and every lower-level `…For(locale)` factory (`numberFormatterFor`, `moneyFormatterFor`, `ordinalityFor`, `durationFormatterFor`, `relativeTimeConfigFor`). Use `formatReadable(format = …)` on a coordinate to get the defaulted locale.

## Invariants and traps

**Never pass the receiver as `now` to `formatReadableRelative`.** The delta becomes zero and everything renders as the "just now" string. Symptom: everything reads "just now" / "0 seconds ago" — pass a distinct reference time (and pin it in tests for determinism).

**The default `Locale.current` makes output environment-dependent.** Grouping, symbols, and words all change with the ambient locale. Symptom: output that differs between machines or CI — pass an explicit `Locales.*` whenever the result must be reproducible.

**Trailing zeros are trimmed and rounding is lossy — do not promise a fixed decimal count.** `precision` is a maximum: `1024L.formatReadableDataSize(...)` is `"1 KiB"`, not `"1.0 KiB"`; `Distance(500.0)` is `"500 m"`. Money is the one exception and always shows its currency's full minor-unit digits (`"$12.00"`). Units round to the nearest step (`29.days` → "29 days" but `30.days` → "1 month"; `10.days` → "1 week", `11.days` → "2 weeks"), the week unit only ever renders 1–3 before jumping to days/months, and a value that rounds up to a whole larger unit is shown as that unit (59.6 seconds → "1 minute", 999,999 → "1M", 1,048,575 bytes → "1 MiB"). DMS truncates its seconds field (21.6″ reads 21″). Symptom: fewer decimals than you set, or a unit that "jumps" at a threshold.

**A percentage is made from a fraction, whatever the number's type.** `0.25.formatReadablePercent()` is 25 percent and `25.formatReadablePercent()` is 2,500 percent: an integer is not read as a whole percentage. Pass `outOfHundred = true` for a number that is already out of a hundred, and never multiply by 100 or append `"%"` yourself, as the sign's place and spacing differ by language. `precision` counts the places of the percentage shown, not of the fraction, and defaults to `0`. Symptom: a value 100 times too large, or `"0%"` for a small share — pass `outOfHundred = true`, or a higher `precision`.

**The currency symbol is the locale's, not `Currency.symbol`.** Money shows Unicode CLDR's standard symbol for the currency in the locale, which marks a currency that shares its sign with the locale's own: a Canadian dollar is `"CA$5.00"` in US English and `"$5.00"` in Canadian English. Where CLDR has no symbol for a currency in a locale, it shows the code (`"AED 5.00"` in English). A `Currency` built with a symbol of its own shows it only if CLDR has no symbol for its code at all. Symptom: a symbol you set on the `Currency` does not appear — pass `symbol = CurrencySymbol.Narrow` for the bare sign, or `CurrencySymbol.Code` for the code.

**Numbers are always written out in full, and no formatter throws on a value.** There is no exponent notation however large or small the value; `Long` and `ULong` keep every digit. Not-a-number renders as `"NaN"` and the infinities as `"∞"` / `"-∞"` (with the bare unit, and no prefix, in the metric and data-size formatters). A negative number carries the locale's leading minus sign — the hyphen-minus in most languages, U+2212 in Swedish, Norwegian, Finnish, Estonian, Lithuanian, Croatian, Slovenian, Basque and Persian; for money it goes where Unicode CLDR puts it for the locale — before the symbol in English (`"-$123.00"`), between the symbol and the digits in Dutch (`"€ -123,00"`) and Swiss German (`"CHF-123.00"`), before the digits when the symbol trails (`"-123,00 €"`). The one thing that can throw is the default `locale = Locale.current`, which throws `IllegalArgumentException` if the platform reports no locale at all. On Linux a process whose environment names none (`LANG` unset, or `C`) reads `en-US` and does not throw, so a container or a service formats in US English unless it is given a locale.

**Data sizes are binary unless you ask for decimal.** With no `scale`, `formatReadableDataSize` counts in steps of 1,024 and writes `KiB`, `MiB`, …; `scale = DataSizeScale.Decimal` counts in steps of 1,000 and writes `kB` (a lower-case `k`), `MB`, `GB`. Use decimal for a disk, a download or a published limit ("a 20 MB upload limit"), where binary reads low: 20,000,000 bytes is `"19.1 MiB"` and `"20 MB"`. The symbols are the IEC and SI ones in every language; only the number follows the locale (`"1,5 MB"` in French, not `"1,5 Mo"`). Symptom: `formatReadableDataSize(base = 1000)` does not compile — the argument is `scale`.

**A space inside a number is never U+0020.** Where a locale groups digits with a space it is a no-break space, as Unicode CLDR writes it: U+202F in French (`"1 234,5"`), U+00A0 in Canadian French, Swedish, Polish, Russian and others. That is what keeps a number on one line, so do not replace it, and do not compare the output with a literal typed with an ordinary space — it will not match. Pass `separators = Separators.Ascii` (in `io.github.aughtone.toolbox`) when the text is processed as bytes, such as a CSV column or a log line: it writes U+0020 and an ASCII `-`. Symptom: `assertEquals("1 234", …)` failing on two strings that look identical.

**`precision` defaults are not uniform, and integer-vs-float is not the axis.** The plain number `formatReadable` defaults `precision = 1` on `Double` but `0` on `Int`/`Long`. The metric formatters default `1` on *every* receiver — including `Int`/`Long` (`formatReadableMetric`) and `Distance`/`Speed`/`Altitude`. `Azimuth` defaults `0`. Symptom: an integer that keeps no decimals, or a metric value that keeps one you did not ask for — set it explicitly.

**Relative phrases follow each language's grammar, but not every wording is CLDR's.** Plural categories follow the CLDR rules for whole numbers in every bundled language, and durations, relative phrases and the "Today"/"Tomorrow"/"Yesterday" labels are in the reader's language. Twenty-three languages take each "N units ago" / "in N units" phrase whole from CLDR: fourteen whose grammar needs it — Arabic, Czech, Finnish, Hungarian, Armenian, Icelandic, Georgian, Kazakh, Lithuanian, Slovak, Slovenian, Albanian, Serbian, Swahili — so the unit is in the right case for its direction ("před 5 minutami" but "za 5 minut"), Arabic names one and two without a digit, and Swahili writes the unit first; and Bengali, Gujarati, Kannada, Malayalam, Marathi, Punjabi, Tamil, Telugu and Urdu, whose durations also come from CLDR. The rest use a compact form and may word a phrase differently from CLDR or from the platform's own formatter (Spanish "en 2 horas" where CLDR has "dentro de 2 horas") — do not compare this output with another formatter's. Hebrew always shows the digit. Inuktitut keeps English day labels, an English "Shortly", and English "now" for a duration under half a second. A locale outside the bundled set falls back to English rather than throwing. Symptom: a phrase that differs from the platform's wording, or English words in an otherwise localized string.

**`RelativeStyle.Short` drops "ago" in English only.** In English, five days in the past is `"5d"`, not `"5d ago"`, and in the future `"in 5d"`. Every other language takes CLDR's short form, which keeps its past and future words: `"vor 5 Min."` and `"in 5 Min."` in German, `"5 Min."` for a duration; Inuktitut has none and gives the same text as `Long`. A short phrase is never longer than the long one, spaces aside: where CLDR's is longer, the long phrase is used, phrase by phrase (Korean `"2달"`, not CLDR's `"2개월"`). Short forms carry the language's own spacing, often a no-break space (`"5\u00A0min"` in French). `RelativeStyle.None` suppresses that component entirely. Symptom: a bare `"5d"` with no "ago", or an exact-string test that fails on a no-break space.

**`formatReadableFields` takes which fields, never their order — the locale decides.** The order a builder block names its fields in has no effect, and there is no way to put a separator between them: `{ month(TextWidth.Abbreviated); day() }` is "Jun 1" in American English, "1 Jun" in British English and "1. Juni" in German, from Unicode CLDR's pattern for that set of fields. It is not kotlinx-datetime's `LocalDate.Format { monthName(…); char(' '); day() }`, whose order and characters are the format; use that when a layout must be the same in every language. Do not assemble a month and a day from `displayName` and your own phrase — that is right in one language. A set CLDR has no pattern for is answered as CLDR does, from the nearest pattern ("2024 (day: 1)" for a year and a day); a date and a time are joined as the locale joins them ("June 1, 2024 at 4:05 PM"). Names, AM/PM markers and zone names are the library's, as `format-datetime`'s styles write them, so they can differ from the platform's (`"Sa"` where `Intl` writes `"Sa."`). Symptom: the same call reading in a different order per locale — that is the point.

**`formatReadableFields` throws `IllegalArgumentException` for a set that shows nothing or a field the value lacks.** An empty block, a `ReadableFields()` with nothing switched on, an empty or blank skeleton, a weekday on a `LocalTime`, an hour on a `LocalDate`, or a zone on anything but an `Instant` throws; so do a skeleton letter or width that is not offered (`Q`, `yy`, `MMMMM`) and both `month` and `monthNumber`. The message names the field. A date before year 1 shows its era whether asked or not. In a skeleton the hour letter sets the clock (`h` or `K` 12-hour, `H` or `k` 24-hour); a `j` hour, a `ReadableFields` and a block use `is24HourFormat`.

**A duration under half a second reads "now", not "0 seconds".** It is the language's own word ("jetzt", "maintenant", "now" in every English variant). Symptom: `"now"` where a count was expected — check for a zero duration first if the caller needs a number, pass `smallestUnit = ReadableDurationUnit.Millisecond` to count a short run in milliseconds (`"420 milliseconds"`), or use `formatReadableClock`, which writes zero as `"0:00"`. Whatever the `smallestUnit`, a duration that rounds to zero of it reads "now".

**`Duration.formatReadable` rounds to one unit unless told otherwise.** 90 seconds is `"2 minutes"` and 10 days is `"1 week"`. That is right for a rough age and wrong for a setting, a wait or a timer: pass `units = 2` for `"1 minute 30 seconds"`, or `largestUnit = ReadableDurationUnit.Day` for `"10 days"`. It throws `IllegalArgumentException` for `units` below 1 or a `largestUnit` smaller than the `smallestUnit`. The bounds are `ReadableDurationUnit`, this library's own enum, not `kotlin.time.DurationUnit`: `largestUnit = DurationUnit.DAYS` does not compile. The bare `LocalTime.formatReadableRelative` handles time units only and defaults `relativeThreshold = 3.hours` — for calendar-aware output ("Tomorrow") use the `Instant`-anchored overload.

## What moved, and what it used to be called

**New in 4.5.0: `Duration.formatReadable` takes `units`, `largestUnit` and `smallestUnit`,** after `style` and `locale`. Code written for earlier versions splits a duration into hours and minutes itself, formats each part and joins them with a space, which is English's joining and not German's (`"1 Std., 2 Min."`) or Swahili's (`"dakika 1 na sekunde 30"`); and it writes `"$n days"` by hand to stop 10 days reading as `"1 week"`.

- `units` is the most units to show, largest first: `3_725.seconds.formatReadable(units = 2)` is `"1 hour 2 minutes"`, in the short style `"1h 2m"`. The last unit shown is rounded, a zero part is left out (`"2 hours"`), and a part that rounds up to a whole larger unit carries into it (`"1 hour"`, never `"59 minutes 60 seconds"`). The parts are joined with Unicode CLDR's narrow unit list for the language, most often a space and no "and".
- Weeks are counted only when the week comes first (`"1 week 3 days"`); under a month or a year the days follow directly (`"1 month 10 days"`). A month is 30 days and a year 365, and twelve such months are written as the year.
- `largestUnit` caps the unit and `smallestUnit` is the finest one shown. Both are a `ReadableDurationUnit`: `Millisecond`, `Second`, `Minute`, `Hour`, `Day`, `Week`, `Month`, `Year`. The defaults, `Year` and `Second`, are what earlier versions did, so a call that passes none of the three writes what it wrote before.
- Milliseconds are new as a unit: `"420 milliseconds"`, and `"420ms"` in the short style in English; other languages take CLDR's words (`"420 Millisekunden"`, `"420 ms"`).

**New in 4.5.0: `Duration.formatReadableClock`, in `io.github.aughtone.readable.duration`.** `"1:05"` for 65 seconds and `"1:02:03"` from one hour, for a timer or a track length. Hours count past 24 (`"25:00:03"`), the value is cut to the whole second and not rounded, the sign is dropped, and the separator is the locale's: a full stop in Danish, Finnish and Indonesian (`"1.02.03"`).

**Output changed in 4.5.0: the bundled data is Unicode CLDR 49,** up from CLDR 48. Most locales read as before; these do not, and a literal written for an earlier version no longer matches:

- Numbers: Galician groups digits with a no-break space (`"1 234 567,89"`, U+00A0, was `"1.234.567,89"`); Urdu writes the Arabic percent sign U+066A, which `Separators.Ascii` turns back into `%`; Afrikaans compact forms end in a period (`"1,5 m."`); Tamil compact numbers read `"1.5M"`.
- Money: English in a eurozone country writes a currency other than the euro the country's way, `"1.234,56 US$"` in `en-DE` (was `"US$1,234.56"`); the euro there is unchanged. Tamil groups in thousands with a space after the symbol.
- Durations and relative times: a Vietnamese hour is `"5 tiếng"` (was `"5 giờ"`); Bengali writes the past with `"আগে"`; Kannada, Tamil and Marathi unit words, and Hebrew, Slovenian and Azerbaijani short phrases, follow CLDR's new wording. The Urdu "Yesterday" label is `"کل"`.
- Lists: Hindi has no comma before `"और"`, and a Hebrew `ListType.Unit` list is joined with commas alone.
- `formatReadableFieldsRange` and `formatReadableFields` take `format-datetime`'s changes: Canadian English follows US English (`"June 1 – 3"`), and Russian ranges use an em dash.
- `ordinalCategoryFor` returns `Few` for Afrikaans 2 to 19 in each hundred, and `One`, `Two` and `Few` for Bulgarian, where both returned `Other` for every number. `formatReadableOrdinal` writes what it wrote.

**New in 4.5.0: `scale` on `formatReadableDataSize`,** with `DataSizeScale.Binary` (the default, and what every earlier version wrote) and `DataSizeScale.Decimal`. Code written for earlier versions divides by a power of 1,000 itself and appends `"MB"` to a formatted number.

**Output changed in 4.4.0: number separators and signs come from Unicode CLDR.** Same calls, different bytes:

- A space between digit groups is a no-break space, not U+0020: U+202F in French (`"1 234"`), U+00A0 in Canadian French, South African English, Swedish, Polish, Russian, Ukrainian and the other languages that group with a space. Money and every formatter built on numbers (data sizes, metrics, quantities) carry it too.
- Swedish, Norwegian, Finnish, Estonian, Lithuanian, Croatian, Slovenian, Basque and Persian write negatives with U+2212 (`"−5"`).
- Swiss Italian leaves a four-digit number whole (`"1234.56"`, was `"1'234.56"`), and regions CLDR writes differently from their language now follow CLDR: `de-AT` groups with a space, `es-BR` and `kk-CN` use a dot decimal, and English in most of Europe uses that country's separators (`en-DE` is `"1.234,5"`).
- Money places its symbol and sign from CLDR's currency pattern for the locale, not a table of languages, and the space between an amount and its symbol is U+00A0: `"1 234,56 €"`, `"CHF-1'234.56"` in Swiss German (was `"CHF -1'234.56"`), `"$ 1,234.56"` in Persian (was after the number). A symbol ending in a letter is spaced from the digits (`"CHF 5.00"` in English). Where CLDR gives money its own separators they are used: Austrian German writes `"€ 1.234,56"` though it groups numbers with a space, and English in Switzerland, Sweden or Poland writes euros the English way and its own currency the local way.
- Money shows CLDR's standard symbol for the currency in the locale, not `Currency.symbol`: `"CA$5.00"` in US English, `"US$5.00"` in Canadian English, the code where CLDR has no symbol (`"AED 5.00"` in English, `"1234,56 USD"` in Italian), `"￥"` for the yen in Japanese. `Currency.symbol` shows only for a currency CLDR has no symbol for. `symbol = CurrencySymbol.Narrow` gives the bare sign, `CurrencySymbol.Code` the ISO code.
- `Separators.Ascii` gives the old characters back where a caller needs plain ASCII; `Money.formatReadable` and `moneyFormatterFor` take it too.

**Output changed in 4.4.0: a locale's script chooses its text, before its region.** `zh-Hant`, and Traditional Chinese with any region (`zh-Hant-US`, `zh-Hant-MO`), reads Traditional Chinese where it read Simplified (`"5 小時"`, was `"5小时"`), and `zh-Hans-HK` reads Simplified. A locale that names no script reads the one CLDR says its region writes: `zh-TW`, `zh-HK`, `zh-MO` and `zh-US` are Traditional, `zh-SG` Simplified. Build a script locale with `scriptCode = "Hant"`, never with the script in `regionCode`, which is read as a region and finds nothing. `Locales.Chinese`, `Locales.TraditionalChinese` and `Locales.Uzbek` now name theirs, `zh-Hans-CN`, `zh-Hant-TW` and `uz-Latn-UZ`, so code matching their `languageTag` against `"zh-CN"` misses; compare the locales instead.

**Output changed in 4.4.0: `formatReadableAbbreviated` abbreviates the locale's way.** It writes Unicode CLDR's short compact form for the locale instead of SI prefixes: `"1.5K"`, `"1.2B"` (was `"1.5k"`, `"1.2G"`) in English, `"1,5 Mio."` in German, which writes thousands whole (`"1500"`, was `"1,5k"`), `"150万"` in Japanese and Chinese, `"15 लाख"` in Hindi. The space before a word is U+00A0. A four-digit number is not grouped (`"1500"`), as ICU writes compact numbers. Code that matched `"k"` or `"G"` in the output, or compared it with a literal, now misses; pass `abbreviation = Abbreviation.Si` for the old form, which is unchanged. `formatReadableDataSize` and the metric formatters keep their own unit prefixes.

**New in 4.4.0: `formatReadableFieldsRange`, in `io.github.aughtone.readable.fields`,** on `LocalDate`, `LocalTime`, `LocalDateTime` and `Instant`, in `formatReadableFields`' three forms: a range of the chosen fields with what both ends share written once, from CLDR's interval patterns. Code written for earlier versions formats both ends with `formatReadableFields` and joins them with `" – "`, which repeats the month and uses the wrong separator in most languages. Its spacing is `format-datetime`'s `formatRange`'s: the space before the dash never breaks, `noBreak` keeps the one after it, and `separators` (default `Separators.Ascii`) the ones inside each end.

**New in 4.4.0: `separators` on `formatReadableFields`, and on the date `formatReadableRelative` falls back to.** The default, `Separators.Ascii`, writes every space in a date or time as U+0020; `Separators.Typographic` makes them no-break, so the value never wraps. Relative phrases ("3 days ago") are not changed by it. The default changed one thing: Russian and the other languages that put a no-break space before their year marker ("июнь 2024\u202Fг.") now write U+0020 there.

**New in 4.4.0: `Separators` lives in `io.github.aughtone.toolbox`,** shared with `format-datetime`'s ranges. Numbers default to `Separators.Typographic`; dates, times and ranges to `Separators.Ascii`.

**New in 4.4.0: `Duration.parseReadable`, in `io.github.aughtone.readable.duration`,** the one thing here that reads text. It reads a number and a unit, or several — `"10s"`, `"250ms"`, `"5 minutes"`, `"1h 30m"`, `"1.5h"`, `"-5s"` — into a `kotlin.time.Duration`, for a configuration value, a command-line option or a settings field. Four entry points, all extensions on `Duration.Companion`, so each needs its own import: `Duration.parseReadable(text)` throws `IllegalArgumentException`, `parseReadableOrNull(text)` returns `null`, `parseReadableOrElse(text) { failure -> … }` returns the fallback, and `parseReadableWithOutcome(text)` returns `DurationParseOutcome.Parsed(duration)` or `Failed(reason, position)` with a `DurationParseFailure` (`Empty`, `MissingNumber`, `MissingUnit`, `UnknownUnit`, `RepeatedUnit`, `OutOfRange`). The units are English words and abbreviations in any letter case, from `ns` to `years`; `m` is a minute and `mo` a month; a week is 7 days, a month 30 and a year 365, the lengths `formatReadable` scales by. **It is not locale-aware,** so it reads what `formatReadable` writes in English and nothing it writes in another language, and a bare number such as `"10"` is a failure, not seconds or milliseconds. What it reads back is the rounded value the text shows: `90.minutes.formatReadable()` is `"2 hours"`, which reads as two hours. Symptom of using stdlib `Duration.parse` for this: `"5 minutes"` and `"10 secs"` are refused, because it takes only Kotlin's own short units and ISO-8601.

**New in 4.4.0: `formatReadablePercent`, in `io.github.aughtone.readable.number`.** Earlier versions had no percent formatting, so code written for them appends `"%"` to a formatted number, which is wrong wherever the sign is spaced (French, German, Swedish) or comes first (Turkish, Basque).

**New in 4.3.0: Canadian Indigenous locales are found, and written in English.** `localeFor` now returns locales for Cree, Ojibwe, Mi'kmaq, Mohawk and 21 more (`cr-CA`, `hur-CA`, `atj-CA`, …). This library has no text in those languages, so they format in English, the same text as before they were found — do not read a non-null locale as a sign its output is in that language. Inuktitut (`iu`) is the one with its own text.

**Changed in 4.3.0: `kotlinx-serialization-json` no longer comes with this module.** It was an `api` dependency, so code could import `kotlinx.serialization.json` having declared only `io.github.aughtone:format-readable`; that import now fails to resolve unless the project declares `org.jetbrains.kotlinx:kotlinx-serialization-json` itself. Compose UI, Compose resources and, on Android, `androidx.startup` are gone from its runtime classpath too. So is the empty Compose resources class 4.2 published, `io.github.aughtone.format.readable.resources.Res`; nothing in it held data.

**Output changed in 4.2.0.** Same calls, different text:

- `RelativeStyle.Short` abbreviates outside English: `"vor 5 Min."` where it was `"vor 5 Minuten"`, and `"5 Min."` for a duration.
- A duration under half a second reads `"now"` (localized) where it read `"0 seconds"`.
- Bengali, Gujarati, Kannada, Malayalam, Marathi, Punjabi, Tamil, Telugu and Urdu relative times and durations were entirely English (`"5m"`, `"just now"`, `"5 minutes"`); they are now in the language. Durations for `zh-Hans` and `zh-Hant` were English and now use Chinese.
- Arabic durations name one and two without a digit (`"دقيقتان"`, was `"2 دقيقتان"`). Chinese durations and relative times count months and minutes as spans (`"2个月"`, `"5分钟"`, was `"2月"`, which reads as February, and `"5分"`). Macedonian uses the count form after a number (`"2 часа"`, was `"2 часови"`). Japanese, Traditional Chinese and Thai put a space before the unit (`"5 分"`, `"5 小時前"`, was `"5分"`), as CLDR does.
- Georgian ordinals of one-word numbers take the prefix form: `"მე-2"`, `"მე-20"`, `"მე-100"` (was `"2-ე"`), while compound numbers keep the suffix (`"21-ე"`).

**Deprecated in 4.2.0:** `Altitude.formatReadable` and `Azimuth.formatReadable` in `io.github.aughtone.readable.geo`, duplicates of the ones in `…readable.quantitative`. They are removed in 5.0.0.

**Output corrected in 4.1.1 — code that worked around the old output will now be wrong.** These all changed in 4.1.1:

- Negative numbers: `-123` used to format as `"-,123"`; it is now `"-123"`.
- Large and small numbers: from 10,000,000 up (and below 0.001) the JVM, Android and iOS builds emitted fragments of exponent notation (`"1"`, `"5.0E-4"`, money `"$1.0E"`). Every digit is now written out.
- Money: `"$12.5"` and `"$12"` are now `"$12.50"` and `"$12.00"`; a negative amount is `"-$123.00"`, not `"$-,123"`.
- `Double.NaN` used to throw `IllegalArgumentException`; it now renders `"NaN"`.
- Unit boundaries: `"60 seconds"`, `"1,000k"` and `"1,024 KiB"` are now `"1 minute"`, `"1M"` and `"1 MiB"`.
- Durations in Czech, Slovak, Croatian, Serbian, Slovenian, Lithuanian and Latvian always used the singular ("5 den"); Dutch, Afrikaans, Indonesian, Malay and Swahili used English words. Both are fixed.
- "Today"/"Tomorrow"/"Yesterday" were English for most languages and are now localized.
- Relative phrases used one unit word for both "ago" and "in", which is ungrammatical in many languages ("před 5 minuta"). Fourteen languages now take whole phrases from CLDR, and unit words were corrected in Croatian, Latvian, Estonian, Uzbek, Romanian, Dutch, Afrikaans, Hindi, Greek, Persian and Macedonian. Icelandic lost its trailing "síðan" ("fyrir 8 mínútum").
- `RelativeStyle.Short` durations outside English lost their space (`"5Minuten"`); they now read `"5 Minuten"`.
- Decimal and grouping separators were wrong for about fifteen languages — Ukrainian, Bulgarian, Hungarian and others now group with a space, and Indonesian and Vietnamese no longer swap the decimal point and the comma. Spanish in the Americas follows its own region (`1,234.56` in Mexico).
- Grouping follows the language: Spanish, Italian, Polish, Portuguese (Portugal), Hungarian and others leave a four-digit number whole (`1234,5`, grouping from `12.345`), and Hindi and Indian English group in lakhs (`12,34,567`).
- Lists in English in Australia, Canada, the UK, Ireland, India, New Zealand and South Africa have no comma before "and" (`A, B and C`); bare `en` and the United States keep it.
- Relative time in German uses the dative plural (`vor 2 Tagen`, was `vor 2 Tage`), and Russian, Ukrainian, Belarusian and Polish use the accusative singular (`1 минуту назад`, was `1 минута назад`).
- Halves round away from zero, so −2.5 rounds to −3 (it rounded to −2), matching positive values.
- The currency symbol moved side for Afrikaans (`$1 234,56`), Hebrew, Swahili and German- and Italian-speaking Switzerland (`CHF 1'234.56`).
- 345–364 days reads "1 year" (was "12 months"); negative ordinals take the right suffix (`-1st`, was `-1th`); `ULong` ordinals above the signed range keep their digits; Georgian ordinal suffixes are in Georgian script.
- Coordinates on a whole minute no longer read one second short (`1° 9' 0"`, was `1° 8' 59"`), and an azimuth that rounds to 360° reads `0°`.
- A list element containing the text `{1}` was substituted into; elements are now emitted unchanged.

**Silent change in 4.1.0: `TimeZone.formatReadable` wording.** The `Instant` overload now takes its name from the platform's own CLDR, so the wording can differ from 4.0.0 and between targets (UTC is "Coordinated Universal Time" on most, "Greenwich Mean Time" on Apple). The bare-`UtcOffset` overload cannot consult the platform, so it now returns the English name (or Inuktitut) — it no longer localizes into other languages. Pass an `Instant` to get the reader's language.

**New in 4.3.0: `formatReadableFields`** on `LocalDate`, `LocalTime`, `LocalDateTime` and `Instant`, in `io.github.aughtone.readable.fields`, with `ReadableFields` and its builder — a date or time with only the fields you choose, laid out by the locale from CLDR. Before it there was no way to ask for a month and a day ("Jun 1") or a weekday and an hour: the only date formatting was `format-datetime`'s four styles, and callers assembled the rest from `displayName`, wrong outside their own language.

**New in 4.1.0: `List<String>.formatReadableList(locale, type)`** — locale-correct list joining ("Monday, Wednesday, and Friday" / "lundi, mercredi et vendredi"), from CLDR list patterns, types `And`/`Or`/`Unit`. Covers ~55 bundled locales (English fallback beyond); wide forms only for now (no short/narrow).

**`toReadable*` → `formatReadable*` (renamed in 3.0.0).** This is the single most likely stale call. Every human-formatting entry point was `toReadable…` and is now `formatReadable…`. The old names still exist as `@Deprecated` wrappers with `ReplaceWith`, so old code compiles with a warning — but write the new name:

- `toReadableString` / `toReadable` → `formatReadable`
- `toReadableRelative` → `formatReadableRelative`
- `toReadableOrdinal` → `formatReadableOrdinal`
- `toReadableDataSize` → `formatReadableDataSize`
- `toReadableMetric` → `formatReadableMetric`
- `toReadableAbbreviated` → `formatReadableAbbreviated`
- `Long.toReadableDuration` → `Long.formatReadableDuration`

The legacy `toReadableRelative` overloads carry a stronger warning: they never fall back to an absolute date/time, whereas `formatReadableRelative` does. Prefer the new one.

**`CoordinateFormat` and `cardinalDirectionsFor` moved package (3.0.0):** from `io.github.aughtone.readable.geo` to `io.github.aughtone.readable.quantitative`. An old import from `…readable.geo` for those symbols no longer resolves.

**`RelativeDirection.Nearest` was added and became the `LocalTime` default in 3.1.0** (it was `Present` before), which can change which side of "now" a bare time resolves to.

**`Money`'s `Currency` is non-null (3.0.0).** A `Money` now always carries a `Currency`; code that passed or expected a null currency no longer compiles. This is what decides the fraction digits in the formatted amount.

## What it is not for

- **Not canonical or machine-parseable output.** Everything here rounds, trims, and localizes; you cannot parse it back to the original value. `Duration.parseReadable` reads duration text in English only, in one unit or several, and gives the rounded value the text shows. For exact, round-trippable identifier notation use `io.github.aughtone:format-identifiers`.
- **Not styled or fixed-layout date formatting.** The four styles (Short/Medium/Long/Full) are in `io.github.aughtone:format-datetime`; a layout fixed in every language is kotlinx-datetime's `Format { }`. This module writes relative phrasing, and dates with chosen fields laid out by the locale.
- **Not a full CLDR/ICU localization engine.** The plural, ordinal, and unit rules are simplified and English-backstopped; do not rely on it for exhaustive per-language correctness.
