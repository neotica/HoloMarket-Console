package id.neotica.neostore.admin.platform

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri

actual fun openHoloMarketApp(packageName: String): Boolean {
    val context = AndroidAppContext.appContext
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(holoMarketAppUri(packageName))).apply {
        setPackage(HOLOMARKET_PACKAGE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }
}
