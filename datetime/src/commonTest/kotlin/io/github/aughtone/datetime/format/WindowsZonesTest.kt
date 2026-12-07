package io.github.aughtone.datetime.format

import io.github.aughtone.datetime.format.resources.timezone.windowsZoneAliases
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.offsetAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Windows time-zone names and IANA identifiers, both ways, from CLDR's mapping. */
class WindowsZonesTest {

    @Test
    fun aWindowsNameGivesTheDefaultZone() {
        assertEquals("America/New_York", TimeZone.ianaIdForWindowsName("Eastern Standard Time"))
        assertEquals("Europe/London", TimeZone.ianaIdForWindowsName("GMT Standard Time"))
        assertEquals("Asia/Kolkata", TimeZone.ianaIdForWindowsName("India Standard Time"))
    }

    @Test
    fun aTerritoryChoosesItsOwnZone() {
        assertEquals("America/Toronto", TimeZone.ianaIdForWindowsName("Eastern Standard Time", "CA"))
        assertEquals("America/Toronto", TimeZone.ianaIdForWindowsName("Eastern Standard Time", "ca"))
        assertEquals("America/Nassau", TimeZone.ianaIdForWindowsName("Eastern Standard Time", "BS"))
        // A territory CLDR does not list for the name falls back to the default.
        assertEquals("America/New_York", TimeZone.ianaIdForWindowsName("Eastern Standard Time", "FR"))
    }

    @Test
    fun anIanaIdentifierGivesItsWindowsName() {
        assertEquals("Eastern Standard Time", TimeZone.windowsNameForIanaId("America/Toronto"))
        assertEquals("Eastern Standard Time", TimeZone.windowsNameForIanaId("America/Iqaluit"))
        assertEquals("Eastern Standard Time", TimeZone.windowsNameForIanaId("America/Detroit"))
        assertEquals("W. Europe Standard Time", TimeZone.windowsNameForIanaId("Europe/Berlin"))
    }

    @Test
    fun zonesUseTheirCurrentIanaNamesAndAcceptTheOlderOnes() {
        assertEquals("Asia/Kolkata", TimeZone.ianaIdForWindowsName("India Standard Time"))
        assertEquals("Asia/Ho_Chi_Minh", TimeZone.ianaIdForWindowsName("SE Asia Standard Time", "VN"))
        assertEquals("India Standard Time", TimeZone.windowsNameForIanaId("Asia/Kolkata"))
        assertEquals("India Standard Time", TimeZone.windowsNameForIanaId("Asia/Calcutta"))
        assertEquals("Eastern Standard Time", TimeZone.windowsNameForIanaId("US/Eastern"))
    }

    @Test
    fun everyReturnedIdentifierIsAZoneTheRuntimeKnows() {
        // Skipped where the runtime has no time-zone database.
        if (runCatching { TimeZone.of("America/New_York") }.isFailure) return
        // A runtime may know a zone by an older name only: Kotlin/Native on Windows has India's as
        // "Asia/Calcutta". The zone is known if the identifier, or one of its older names, opens it.
        fun known(id: String) = runCatching { TimeZone.of(id) }.isSuccess
        val unknown = windowsZoneNames().mapNotNull { name ->
            val id = TimeZone.ianaIdForWindowsName(name)!!
            val olderNames = windowsZoneAliases.filterValues { it == id }.keys
            if (known(id) || olderNames.any(::known)) null else "\"$name\" → $id"
        }
        assertTrue(unknown.isEmpty(), "${unknown.size} of ${windowsZoneNames().size} are not zones the runtime knows: $unknown")
    }

    /** False where the runtime has no time-zone database, as Kotlin/JS has none in these tests. */
    private val hasZones = runCatching { TimeZone.of("America/New_York") }.isSuccess
    private val winter = Instant.parse("2024-01-15T12:00:00Z")

    @Test
    fun aZoneOpensByItsCurrentNameAndByAnOlderOne() {
        if (!hasZones) return
        for ((current, older) in listOf("Asia/Kolkata" to "Asia/Calcutta", "Europe/Kyiv" to "Europe/Kiev", "America/Argentina/Buenos_Aires" to "America/Buenos_Aires")) {
            val byCurrent = TimeZone.ofIanaIdOrNull(current)
            val byOlder = TimeZone.ofIanaIdOrNull(older)
            assertTrue(byCurrent != null, "$current did not open")
            assertTrue(byOlder != null, "$older did not open")
            assertEquals(byCurrent.offsetAt(winter), byOlder.offsetAt(winter), current)
        }
        assertEquals(UtcOffset(hours = 5, minutes = 30), TimeZone.ofIanaIdOrNull("Asia/Kolkata")!!.offsetAt(winter))
        assertEquals("America/Toronto", TimeZone.ofIanaIdOrNull("America/Toronto")!!.id)
    }

    @Test
    fun anIdentifierNoRuntimeKnowsIsNull() {
        assertNull(TimeZone.ofIanaIdOrNull("Mars/Olympus_Mons"))
        assertNull(TimeZone.ofIanaIdOrNull(""))
        assertNull(TimeZone.ofWindowsNameOrNull("Not A Zone"))
        assertNull(TimeZone.ofWindowsNameOrNull(""))
    }

    @Test
    fun everyWindowsNameOpensItsZone() {
        if (!hasZones) return
        val unopened = windowsZoneNames().filter { TimeZone.ofWindowsNameOrNull(it) == null }
        assertTrue(unopened.isEmpty(), "did not open: $unopened")
        assertEquals(UtcOffset(hours = 5, minutes = 30), TimeZone.ofWindowsNameOrNull("India Standard Time")!!.offsetAt(winter))
        assertEquals(UtcOffset(hours = -5), TimeZone.ofWindowsNameOrNull("Eastern Standard Time", "CA")!!.offsetAt(winter))
    }

    @Test
    fun anythingCldrDoesNotListIsNull() {
        assertNull(TimeZone.ianaIdForWindowsName("Not A Zone"))
        assertNull(TimeZone.ianaIdForWindowsName("eastern standard time"))
        assertNull(TimeZone.ianaIdForWindowsName(""))
        assertNull(TimeZone.windowsNameForIanaId("Mars/Olympus_Mons"))
        assertNull(TimeZone.windowsNameForIanaId(""))
    }

    @Test
    fun theMappingRoundTripsForEveryDefaultZone() {
        for (name in windowsZoneNames()) {
            val id = TimeZone.ianaIdForWindowsName(name)
            assertTrue(id != null, "no default zone for \"$name\"")
            assertEquals(name, TimeZone.windowsNameForIanaId(id), "\"$name\" → $id")
        }
        assertTrue(windowsZoneNames().size > 100)
    }
}
