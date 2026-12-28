package id.neotica.neostore.admin.domain.analytics

import id.neotica.neostore.admin.domain.model.analytics.AnalyticsEvent
import id.neotica.neostore.admin.domain.model.analytics.CountryStat
import id.neotica.neostore.admin.domain.model.analytics.IpCountry

object CountryStatsAggregator {

    const val UNKNOWN_CODE = "UNKNOWN"
    const val UNKNOWN_NAME = "Unknown"
    const val LOCAL_CODE = "LOCAL"
    const val LOCAL_NAME = "Local / Private"

    fun build(
        events: List<AnalyticsEvent>,
        resolvedIps: Map<String, IpCountry>
    ): List<CountryStat> {
        if (events.isEmpty()) return emptyList()

        val eventCounts = mutableMapOf<String, Int>()
        val uniqueUsers = mutableMapOf<String, MutableSet<String>>()
        val uniqueIps = mutableMapOf<String, MutableSet<String>>()
        val names = mutableMapOf<String, String>()

        for (event in events) {
            val ip = extractPrimaryIp(event.ipAddress)
            val bucket = when {
                ip == null -> UNKNOWN_CODE
                isLocalOrPrivateIp(ip) -> LOCAL_CODE
                else -> {
                    val country = resolvedIps[ip]
                    if (country != null) {
                        val code = country.code.uppercase()
                        names[code] = country.name
                        code
                    } else {
                        UNKNOWN_CODE
                    }
                }
            }
            eventCounts[bucket] = (eventCounts[bucket] ?: 0) + 1
            if (ip != null) {
                uniqueIps.getOrPut(bucket) { mutableSetOf() }.add(ip)
            }
            val userId = event.userId?.trim()?.takeIf { it.isNotEmpty() }
            if (userId != null) {
                uniqueUsers.getOrPut(bucket) { mutableSetOf() }.add(userId)
            }
        }

        val total = events.size.toFloat()
        return eventCounts.map { (code, count) ->
            val name = when (code) {
                UNKNOWN_CODE -> UNKNOWN_NAME
                LOCAL_CODE -> LOCAL_NAME
                else -> names[code] ?: code
            }
            CountryStat(
                code = code,
                name = name,
                eventCount = count,
                uniqueUsers = uniqueUsers[code]?.size ?: 0,
                uniqueIps = uniqueIps[code]?.size ?: 0,
                share = count / total
            )
        }.sortedWith(
            compareBy<CountryStat> { it.code == UNKNOWN_CODE || it.code == LOCAL_CODE }
                .thenByDescending { it.eventCount }
                .thenBy { it.name }
        )
    }
}
