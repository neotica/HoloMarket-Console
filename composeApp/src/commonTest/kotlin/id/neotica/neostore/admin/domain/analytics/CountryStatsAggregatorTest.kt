package id.neotica.neostore.admin.domain.analytics

import id.neotica.neostore.admin.domain.model.analytics.AnalyticsEvent
import id.neotica.neostore.admin.domain.model.analytics.IpCountry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CountryStatsAggregatorTest {

    private fun event(id: String, ip: String? = null, userId: String? = null) = AnalyticsEvent(
        id = id,
        userId = userId,
        eventType = "click",
        eventName = "download_apk",
        sourceService = "neostore",
        ipAddress = ip,
        createdAt = "2026-01-01T00:00:00Z"
    )

    @Test
    fun groupsEventsByCountryAndSortsByEventCount() {
        val stats = CountryStatsAggregator.build(
            events = listOf(
                event("1", "1.1.1.1"),
                event("2", "8.8.8.8"),
                event("3", "1.1.1.1"),
                event("4", "9.9.9.9")
            ),
            resolvedIps = mapOf(
                "1.1.1.1" to IpCountry("us", "United States"),
                "8.8.8.8" to IpCountry("US", "United States"),
                "9.9.9.9" to IpCountry("ID", "Indonesia")
            )
        )

        assertEquals(listOf("US", "ID"), stats.map { it.code })
        assertEquals("United States", stats[0].name)
        assertEquals(3, stats[0].eventCount)
        assertEquals(2, stats[0].uniqueIps)
        assertEquals(0.75f, stats[0].share)
        assertEquals("Indonesia", stats[1].name)
        assertEquals(1, stats[1].eventCount)
    }

    @Test
    fun bucketsMissingPrivateAndUnresolvedIps() {
        val stats = CountryStatsAggregator.build(
            events = listOf(
                event("1", null),
                event("2", "10.0.0.5"),
                event("3", "203.0.113.9"),
                event("4", "1.1.1.1")
            ),
            resolvedIps = mapOf("1.1.1.1" to IpCountry("US", "United States"))
        )

        assertEquals("US", stats.first().code)
        val unknown = stats.first { it.code == CountryStatsAggregator.UNKNOWN_CODE }
        assertEquals("Unknown", unknown.name)
        assertEquals(2, unknown.eventCount)
        assertEquals(1, unknown.uniqueIps)
        val local = stats.first { it.code == CountryStatsAggregator.LOCAL_CODE }
        assertEquals("Local / Private", local.name)
        assertEquals(1, local.eventCount)
        assertEquals(1, local.uniqueIps)
    }

    @Test
    fun keepsUnknownAndLocalBucketsLast() {
        val stats = CountryStatsAggregator.build(
            events = listOf(
                event("1", "1.1.1.1"),
                event("2", null),
                event("3", null),
                event("4", null),
                event("5", "192.168.0.1")
            ),
            resolvedIps = mapOf("1.1.1.1" to IpCountry("ID", "Indonesia"))
        )

        assertEquals(
            listOf("ID", CountryStatsAggregator.UNKNOWN_CODE, CountryStatsAggregator.LOCAL_CODE),
            stats.map { it.code }
        )
        assertEquals(0.2f, stats.first().share)
    }

    @Test
    fun returnsEmptyListForNoEvents() {
        assertTrue(CountryStatsAggregator.build(emptyList(), emptyMap()).isEmpty())
    }

    @Test
    fun countsUniqueUsersPerBucket() {
        val stats = CountryStatsAggregator.build(
            events = listOf(
                event("1", "1.1.1.1", "u1"),
                event("2", "1.1.1.1", "u1"),
                event("3", "8.8.8.8", " u2 "),
                event("4", "8.8.8.8", null),
                event("5", "8.8.8.8", "   "),
                event("6", "192.168.1.1", "u3"),
                event("7", "192.168.1.1", "u3"),
                event("8", null, "u4")
            ),
            resolvedIps = mapOf(
                "1.1.1.1" to IpCountry("US", "United States"),
                "8.8.8.8" to IpCountry("US", "United States")
            )
        )

        val us = stats.first { it.code == "US" }
        assertEquals(5, us.eventCount)
        assertEquals(2, us.uniqueUsers)
        assertEquals(2, us.uniqueIps)
        val local = stats.first { it.code == CountryStatsAggregator.LOCAL_CODE }
        assertEquals(1, local.uniqueUsers)
        val unknown = stats.first { it.code == CountryStatsAggregator.UNKNOWN_CODE }
        assertEquals(1, unknown.uniqueUsers)
    }

    @Test
    fun resolvesForwardedIpLists() {
        val stats = CountryStatsAggregator.build(
            events = listOf(
                event("1", "77.222.99.183, 127.0.0.1"),
                event("2", "127.0.0.1, 77.222.99.183"),
                event("3", "10.0.0.1, 127.0.0.1")
            ),
            resolvedIps = mapOf("77.222.99.183" to IpCountry("RU", "Russia"))
        )

        assertEquals("RU", stats.first().code)
        assertEquals(2, stats.first().eventCount)
        assertEquals(1, stats.first().uniqueIps)
        val local = stats.first { it.code == CountryStatsAggregator.LOCAL_CODE }
        assertEquals(1, local.eventCount)
        assertEquals(1, local.uniqueIps)
    }
}
