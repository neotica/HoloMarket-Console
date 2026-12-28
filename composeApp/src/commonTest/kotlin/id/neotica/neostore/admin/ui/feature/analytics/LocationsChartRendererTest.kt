package id.neotica.neostore.admin.ui.feature.analytics

import id.neotica.neostore.admin.domain.model.analytics.CountryStat
import kotlin.test.Test
import kotlin.test.assertEquals

class LocationsChartRendererTest {

    private fun stat(code: String, name: String, count: Int, share: Float, users: Int = count) =
        CountryStat(code = code, name = name, eventCount = count, uniqueUsers = users, uniqueIps = count, share = share)

    @Test
    fun keepsAllStatsWhenWithinLimit() {
        val stats = listOf(
            stat("US", "United States", 10, 0.5f),
            stat("ID", "Indonesia", 10, 0.5f)
        )
        assertEquals(stats, compactStatsForChart(stats, limit = 5))
    }

    @Test
    fun compactsOverflowIntoOther() {
        val stats = listOf(
            stat("US", "United States", 50, 0.5f),
            stat("ID", "Indonesia", 30, 0.3f),
            stat("SG", "Singapore", 15, 0.15f, users = 8),
            stat("MY", "Malaysia", 5, 0.05f, users = 3)
        )
        val compacted = compactStatsForChart(stats, limit = 3)
        assertEquals(listOf("US", "ID", "OTHER"), compacted.map { it.code })
        assertEquals("Other", compacted.last().name)
        assertEquals(20, compacted.last().eventCount)
        assertEquals(11, compacted.last().uniqueUsers)
        assertEquals(20, compacted.last().uniqueIps)
        assertEquals(0.2f, compacted.last().share)
    }

    @Test
    fun formatsSharesAsPercent() {
        assertEquals("42.3%", formatShare(0.423f))
        assertEquals("100.0%", formatShare(1f))
        assertEquals("0.0%", formatShare(0f))
    }
}
