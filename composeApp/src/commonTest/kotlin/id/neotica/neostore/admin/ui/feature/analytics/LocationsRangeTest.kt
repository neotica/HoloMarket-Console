package id.neotica.neostore.admin.ui.feature.analytics

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LocationsRangeTest {

    private val today = LocalDate.of(2026, 12, 28)

    @Test
    fun resolvesPresetRanges() {
        assertEquals(null to null, LocationsRangePreset.ALL_TIME.resolve(today))
        assertEquals("2026-12-22" to "2026-12-28", LocationsRangePreset.LAST_7_DAYS.resolve(today))
        assertEquals("2026-11-29" to "2026-12-28", LocationsRangePreset.LAST_30_DAYS.resolve(today))
        assertEquals("2026-09-30" to "2026-12-28", LocationsRangePreset.LAST_90_DAYS.resolve(today))
        assertEquals(null to null, LocationsRangePreset.CUSTOM.resolve(today))
    }

    @Test
    fun parsesValidCustomRanges() {
        assertEquals(
            "2026-12-01" to "2026-12-15",
            parseCustomLocationsRange("2026-12-01", "2026-12-15").getOrThrow()
        )
        assertEquals("2026-12-01" to null, parseCustomLocationsRange(" 2026-12-01 ", "").getOrThrow())
        assertEquals(null to "2026-12-15", parseCustomLocationsRange("", "2026-12-15").getOrThrow())
        assertEquals(
            "2026-12-01" to "2026-12-01",
            parseCustomLocationsRange("2026-12-01", "2026-12-01").getOrThrow()
        )
    }

    @Test
    fun rejectsInvalidCustomRanges() {
        assertTrue(parseCustomLocationsRange("", "   ").isFailure)
        assertTrue(parseCustomLocationsRange("2026-13-01", "").isFailure)
        assertTrue(parseCustomLocationsRange("", "01-12-2026").isFailure)
        assertTrue(parseCustomLocationsRange("2026-12-15", "2026-12-01").isFailure)
        assertTrue(parseCustomLocationsRange("2026-02-30", "").isFailure)
    }
}
