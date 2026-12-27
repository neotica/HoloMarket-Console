package id.neotica.neostore.admin.data.remote

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GeoJsCountryParserTest {

    @Test
    fun parsesArrayResponse() {
        val body = """
            [
              {"ip":"8.8.8.8","country":"US","country_3":"USA","name":"United States"},
              {"ip":"1.1.1.1","country":"au","name":"Australia"}
            ]
        """.trimIndent()

        val entries = parseGeoJsCountries(body)

        assertEquals(2, entries.size)
        assertEquals("8.8.8.8", entries[0].ip)
        assertEquals("US", entries[0].code)
        assertEquals("United States", entries[0].name)
        assertEquals("AU", entries[1].code)
    }

    @Test
    fun parsesSingleObjectResponse() {
        val body = """{"ip":"8.8.8.8","country":"US","name":"United States"}"""

        val entries = parseGeoJsCountries(body)

        assertEquals(1, entries.size)
        assertEquals("8.8.8.8", entries.first().ip)
        assertEquals("US", entries.first().code)
    }

    @Test
    fun skipsEntriesWithoutCountryCode() {
        val body = """
            [
              {"ip":"10.0.0.1","country":"","name":"Unknown"},
              {"ip":"10.0.0.2","country":"None","name":"None"},
              {"ip":"8.8.8.8","country":"US"}
            ]
        """.trimIndent()

        val entries = parseGeoJsCountries(body)

        assertEquals(1, entries.size)
        assertEquals("US", entries.first().code)
        assertEquals("US", entries.first().name)
    }

    @Test
    fun missingIpAndNameAreHandled() {
        val entries = parseGeoJsCountries("""{"country":"ID"}""")

        assertEquals(1, entries.size)
        assertNull(entries.first().ip)
        assertEquals("ID", entries.first().name)
    }

    @Test
    fun returnsEmptyForBlankList() {
        assertTrue(parseGeoJsCountries("[]").isEmpty())
    }
}
