package id.neotica.neostore.admin.platform

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import java.io.ByteArrayOutputStream

actual fun encodeImageBitmapToPng(bitmap: ImageBitmap): ByteArray? = try {
    val output = ByteArrayOutputStream()
    bitmap.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, output)
    output.toByteArray()
} catch (e: Exception) {
    null
}
