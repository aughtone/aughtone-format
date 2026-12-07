package io.github.aughtone.calendars.data

// ─────────────────────────────────────────────────────────────────────────────
// Generated from Unicode CLDR 49.0.0 by tools/cldr/calendars.mjs — do not edit by hand; change the
// generator and run it again.
// ─────────────────────────────────────────────────────────────────────────────

/**
 * The Japanese eras, oldest first: each era's code and the proleptic Gregorian date it begins.
 * The code is CLDR's ("meiji", "taisho", "showa", "heisei", "reiwa"); an era CLDR gives no code
 * has its CLDR number as a string. From CLDR 49 the list begins at Meiji: CLDR no longer
 * publishes the eras before it, so a date before Meiji has no Japanese date.
 */
internal val japaneseEras: List<JapaneseEra> = listOf(
    JapaneseEra("meiji", 1868, 10, 23),
    JapaneseEra("taisho", 1912, 7, 30),
    JapaneseEra("showa", 1926, 12, 25),
    JapaneseEra("heisei", 1989, 1, 8),
    JapaneseEra("reiwa", 2019, 5, 1),
)

/** One Japanese era: its [code], and the year, month and day it begins. */
internal class JapaneseEra(val code: String, val startYear: Int, val startMonth: Int, val startDay: Int)
