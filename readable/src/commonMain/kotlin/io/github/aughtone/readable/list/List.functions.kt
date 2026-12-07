package io.github.aughtone.readable.list

import io.github.aughtone.types.locale.Locale

/**
 * Joins these already-formatted strings into a single locale-correct list —
 * "Monday, Wednesday, and Friday" in English, "lundi, mercredi et vendredi" in
 * French — using Unicode CLDR list patterns.
 *
 * This joins; it does not translate or reorder. Each element is emitted exactly
 * as given, in the order given; only the separators and the conjunction come
 * from [locale]. Deciding *which* strings go in the list, and in what order, is
 * the caller's job — as is any localization of the elements themselves (for a
 * weekday list, format each day with `DayOfWeek.displayName` first).
 *
 * The [locale] is resolved with the module's usual BCP-47 fallback, ending at
 * English. Coverage is a seeded set of ~55 locales; each covered locale carries
 * all three types — [ListType.And], [ListType.Or], and [ListType.Unit]. Any
 * locale outside the bundled set falls back to English. Only the wide forms
 * exist, so there is no width parameter yet; short and narrow forms arrive with
 * the CLDR data.
 *
 * Empty returns `""`; a single element returns that element unchanged.
 *
 * ```kotlin
 * listOf("Monday", "Wednesday", "Friday").formatReadableList(localeFor("en")!!)  // "Monday, Wednesday, and Friday"
 * listOf("lundi", "mercredi", "vendredi").formatReadableList(localeFor("fr")!!)  // "lundi, mercredi et vendredi"
 * listOf("red", "green").formatReadableList(localeFor("en")!!, ListType.Or)       // "red or green"
 * ```
 *
 * @param locale the locale whose list patterns to use. Defaults to [Locale.current].
 * @param type the kind of list — conjunctive [ListType.And] (default),
 *   disjunctive [ListType.Or], or [ListType.Unit]. See [ListType].
 * @return the elements joined per [locale] and [type].
 * @see ListType
 */
fun List<String>.formatReadableList(
    locale: Locale = Locale.current,
    type: ListType = ListType.And,
): String {
    if (isEmpty()) return ""
    if (size == 1) return this[0]
    return joinedWith(listPatternsFor(locale, type))
}

/**
 * These strings joined by [patterns], each emitted as it is and in the order given. Empty returns
 * `""` and a single element returns that element, whatever the patterns.
 */
internal fun List<String>.joinedWith(patterns: ListPatterns): String {
    if (isEmpty()) return ""
    if (size == 1) return this[0]
    if (size == 2) return patterns.two.fill(this[0], this[1])

    var accumulated = patterns.start.fill(this[0], this[1])
    for (index in 2..size - 2) {
        accumulated = patterns.middle.fill(accumulated, this[index])
    }
    return patterns.end.fill(accumulated, this[size - 1])
}

/**
 * Fills a CLDR list template's `{0}` and `{1}` placeholders.
 *
 * Only the template is scanned for placeholders: text that arrives in [first] or [second] is
 * copied as it is, so an element that happens to contain "{1}" is never substituted into.
 */
private fun String.fill(first: String, second: String): String = buildString {
    var index = 0
    while (index < this@fill.length) {
        when {
            this@fill.startsWith("{0}", index) -> { append(first); index += 3 }
            this@fill.startsWith("{1}", index) -> {
                // The Hebrew conjunction "ו" is written onto the next word, and takes a hyphen
                // when that word does not start with a Hebrew letter: "A ו-B".
                val afterVav = index > 0 && this@fill[index - 1] == 'ו'
                if (afterVav && second.firstOrNull()?.let { it !in '\u0590'..'\u05FF' } == true) append('-')
                append(second)
                index += 3
            }
            else -> { append(this@fill[index]); index++ }
        }
    }
}
