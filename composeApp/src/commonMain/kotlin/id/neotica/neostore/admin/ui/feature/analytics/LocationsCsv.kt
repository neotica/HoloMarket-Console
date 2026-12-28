package id.neotica.neostore.admin.ui.feature.analytics

import kotlin.math.roundToInt

internal fun buildLocationsCsv(data: LocationsChartData): String {
    val lines = buildList {
        add("Country,Code,Events,Share %,Unique Users,Orbs")
        data.stats.forEach { stat ->
            add(
                listOf(
                    escapeCsv(stat.name),
                    escapeCsv(stat.code),
                    stat.eventCount.toString(),
                    formatShareNumber(stat.share),
                    stat.uniqueUsers.toString(),
                    stat.uniqueIps.toString()
                ).joinToString(",")
            )
        }
        add(
            listOf(
                "Total",
                "",
                data.totalEvents.toString(),
                "100.0",
                data.uniqueUsers.toString(),
                data.uniqueIps.toString()
            ).joinToString(",")
        )
    }
    return lines.joinToString("\r\n")
}

private fun formatShareNumber(share: Float): String {
    val tenths = (share * 1000f).roundToInt()
    return "${tenths / 10}.${tenths % 10}"
}

private fun escapeCsv(value: String): String {
    val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
    if (!needsQuotes) return value
    return "\"" + value.replace("\"", "\"\"") + "\""
}
