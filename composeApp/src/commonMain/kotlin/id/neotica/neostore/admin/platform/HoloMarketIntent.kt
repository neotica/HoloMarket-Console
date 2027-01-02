package id.neotica.neostore.admin.platform

import io.ktor.http.encodeURLParameter

const val HOLOMARKET_PACKAGE = "id.neotica.holomarket"

fun holoMarketAppUri(packageName: String): String {
    val encoded = packageName.encodeURLParameter()
    return "holomarket://my-apps?package=$encoded"
}

/**
 * Opens HoloMarket at the given app's detail screen.
 * Returns false when HoloMarket is not installed or cannot handle the intent.
 */
expect fun openHoloMarketApp(packageName: String): Boolean
