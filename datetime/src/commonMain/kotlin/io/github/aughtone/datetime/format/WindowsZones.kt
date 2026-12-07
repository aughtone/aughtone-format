package io.github.aughtone.datetime.format

import io.github.aughtone.datetime.format.resources.timezone.windowsZoneAliases
import io.github.aughtone.datetime.format.resources.timezone.windowsZoneMapping
import kotlinx.datetime.TimeZone

/**
 * The IANA time-zone identifier for a Windows time-zone name, as Unicode CLDR maps it:
 * `"Eastern Standard Time"` is `"America/New_York"`, and in Canada `"America/Toronto"`.
 *
 * Windows names appear where Windows software writes a zone, such as the `TZID` of an iCalendar
 * file from Outlook or Exchange; kotlinx-datetime's [TimeZone.of] accepts only IANA identifiers.
 * The result is the zone's current IANA name ("Asia/Kolkata"). The answer is the same on every
 * platform, from bundled data.
 *
 * To open the zone, use [ofWindowsNameOrNull] and not [TimeZone.of] on the result: a runtime may
 * know a zone by an older name only. Kotlin/Native on Windows knows India's zone as
 * "Asia/Calcutta", and `TimeZone.of("Asia/Kolkata")` throws there.
 *
 * ```kotlin
 * TimeZone.ianaIdForWindowsName("Eastern Standard Time")       // "America/New_York"
 * TimeZone.ianaIdForWindowsName("Eastern Standard Time", "CA") // "America/Toronto"
 * ```
 *
 * @param windowsName The Windows name, exactly as Windows writes it (the match is case-sensitive).
 * @param territory An optional ISO 3166 region code, in either case. Where CLDR maps the name for
 *   that territory its zone is used; otherwise, and when `null`, the name's default zone.
 * @return The IANA identifier, or `null` when CLDR does not list [windowsName]. This never throws.
 * @see windowsNameForIanaId for the other direction.
 * @see ofWindowsNameOrNull to open the zone.
 */
fun TimeZone.Companion.ianaIdForWindowsName(windowsName: String, territory: String? = null): String? {
    val entries = windowsZoneMapping[windowsName] ?: return null
    val region = territory?.uppercase()
    val ids = entries.firstOrNull { it.first == region }?.second ?: entries.first { it.first == "001" }.second
    return ids.substringBefore(' ')
}

/**
 * The Windows time-zone name for an IANA identifier, as Unicode CLDR maps it:
 * `"America/Toronto"` is `"Eastern Standard Time"`. Use it to write a zone that Windows software
 * reads. The answer is the same on every platform, from bundled data.
 *
 * @param ianaId An IANA identifier, as [TimeZone.id] gives it. A zone's older names and links
 *   ("Asia/Calcutta", "US/Eastern") are accepted too.
 * @return The Windows name, or `null` when CLDR maps no Windows name to [ianaId]. This never
 *   throws.
 * @see ianaIdForWindowsName for the other direction.
 */
fun TimeZone.Companion.windowsNameForIanaId(ianaId: String): String? =
    windowsNameByIanaId[windowsZoneAliases[ianaId] ?: ianaId]

/**
 * Opens the time zone with the IANA identifier [ianaId], by whichever of its names this runtime
 * knows: the identifier given, the zone's current IANA name, or one of its older names.
 *
 * [TimeZone.of] throws for an identifier the runtime's own data does not list, and runtimes differ
 * in which name of a zone they list. Kotlin/Native on Windows has "Asia/Calcutta", "Europe/Kiev"
 * and "America/Buenos_Aires" and not "Asia/Kolkata", "Europe/Kyiv" or
 * "America/Argentina/Buenos_Aires"; the JVM, Android and Apple platforms have both. Use this for
 * an identifier that comes from somewhere else, such as a server, a file or [ianaIdForWindowsName].
 *
 * ```kotlin
 * TimeZone.ofIanaIdOrNull("Asia/Kolkata")  // the zone, on every platform with time-zone data
 * TimeZone.ofIanaIdOrNull("Mars/Olympus")  // null
 * ```
 *
 * The zone returned has the identifier the runtime opened it by, which may be the older name.
 *
 * @param ianaId An IANA identifier, current or older.
 * @return The zone, or `null` when the runtime knows it by none of its names, or has no
 *   time-zone data at all, as Kotlin/JS has without a bundled database. This never throws.
 */
fun TimeZone.Companion.ofIanaIdOrNull(ianaId: String): TimeZone? {
    val current = windowsZoneAliases[ianaId] ?: ianaId
    val names = buildList {
        add(ianaId)
        if (current != ianaId) add(current)
        for ((older, target) in windowsZoneAliases) if (target == current && older != ianaId) add(older)
    }
    return names.firstNotNullOfOrNull { name -> runCatching { TimeZone.of(name) }.getOrNull() }
}

/**
 * Opens the time zone a Windows time-zone name stands for: `"India Standard Time"` is India's
 * zone, on every platform that has time-zone data.
 *
 * It is [ianaIdForWindowsName] and then [ofIanaIdOrNull], so it opens the zone where
 * `TimeZone.of(TimeZone.ianaIdForWindowsName(name)!!)` throws because the runtime knows the zone
 * by an older name.
 *
 * ```kotlin
 * TimeZone.ofWindowsNameOrNull("Eastern Standard Time")        // America/New_York
 * TimeZone.ofWindowsNameOrNull("Eastern Standard Time", "CA")  // America/Toronto
 * TimeZone.ofWindowsNameOrNull("Not A Zone")                   // null
 * ```
 *
 * @param windowsName The Windows name, exactly as Windows writes it (the match is case-sensitive).
 * @param territory An optional ISO 3166 region code, in either case, as [ianaIdForWindowsName]
 *   takes it.
 * @return The zone, or `null` when CLDR does not list [windowsName] or the runtime cannot open
 *   the zone. This never throws.
 */
fun TimeZone.Companion.ofWindowsNameOrNull(windowsName: String, territory: String? = null): TimeZone? =
    ianaIdForWindowsName(windowsName, territory)?.let { ofIanaIdOrNull(it) }

/** Every IANA identifier CLDR lists, to its Windows name, built on first use. */
private val windowsNameByIanaId: Map<String, String> by lazy {
    buildMap {
        for ((name, entries) in windowsZoneMapping) {
            // The default zone first, so an identifier listed under two names takes its default's.
            for ((_, ids) in entries.sortedBy { it.first != "001" }) {
                for (id in ids.split(' ')) if (id.isNotEmpty() && id !in this) put(id, name)
            }
        }
    }
}

/** Every Windows name CLDR maps. */
internal fun windowsZoneNames(): Set<String> = windowsZoneMapping.keys
