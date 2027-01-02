package id.neotica.neostore.admin.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HoloMarketIntentTest {

    @Test
    fun buildsDeepLinkForPackage() {
        assertEquals(
            "holomarket://my-apps?package=com.example.app",
            holoMarketAppUri("com.example.app")
        )
        assertEquals(
            "holomarket://my-apps?package=id.neotica.holomarket",
            holoMarketAppUri("id.neotica.holomarket")
        )
    }

    @Test
    fun encodesSpecialCharacters() {
        val uri = holoMarketAppUri("com.example.app name")
        assertTrue(uri.startsWith("holomarket://my-apps?package="))
        assertTrue(!uri.contains(" "))
    }
}
