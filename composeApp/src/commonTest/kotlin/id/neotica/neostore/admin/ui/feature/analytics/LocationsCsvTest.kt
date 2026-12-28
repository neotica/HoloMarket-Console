package id.neotica.neostore.admin.ui.feature.analytics

import id.neotica.neostore.admin.domain.model.analytics.CountryStat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LocationsCsvTest {

    private fun data(stats: List<CountryStat>) = LocationsChartData(
        stats = stats,
        totalEvents = 75,
        uniqueUsers = 44,
        uniqueIps = 36,
        countryCount = 1,
        rangeLabel = "All time",
        unknownEvents = 5,
        localEvents = 0
    )

    @Test
    fun buildsHeaderRowsAndTotalRow() {
        val csv = buildLocationsCsv(
            data(
                listOf(
                    CountryStat("US", "United States", 70, 41, 32, 70f / 75f),
                    CountryStat("UNKNOWN", "Unknown", 5, 3, 4, 5f / 75f)
                )
            )
        )

        assertEquals(
            listOf(
                "Country,Code,Events,Share %,Unique Users,Orbs",
                "United States,US,70,93.3,41,32",
                "Unknown,UNKNOWN,5,6.7,3,4",
                "Total,,75,100.0,44,36"
            ).joinToString("\r\n"),
            csv
        )
    }

    @Test
    fun escapesCommasAndQuotes() {
        val csv = buildLocationsCsv(
            data(
                listOf(
                    CountryStat("KR", "Korea, \"South\"", 75, 44, 36, 1f)
                )
            )
        )

        assertTrue(csv.contains("\"Korea, \"\"South\"\"\",KR,75,100.0,44,36"))
    }

    @Test
    fun includesLocalBucketBeforeTotal() {
        val csv = buildLocationsCsv(
            data(
                listOf(
                    CountryStat("ID", "Indonesia", 60, 30, 25, 0.8f),
                    CountryStat("LOCAL", "Local / Private", 15, 14, 11, 0.2f)
                )
            )
        )

        val lines = csv.split("\r\n")
        assertEquals("Indonesia,ID,60,80.0,30,25", lines[1])
        assertEquals("Local / Private,LOCAL,15,20.0,14,11", lines[2])
        assertEquals("Total,,75,100.0,44,36", lines[3])
    }
}
