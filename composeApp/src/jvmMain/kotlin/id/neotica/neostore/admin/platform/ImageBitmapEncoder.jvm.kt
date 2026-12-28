package id.neotica.neostore.admin.platform

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image as SkiaImage

actual fun encodeImageBitmapToPng(bitmap: ImageBitmap): ByteArray? = try {
    SkiaImage.makeFromBitmap(bitmap.asSkiaBitmap())
        .encodeToData(EncodedImageFormat.PNG)
        ?.bytes
} catch (e: Exception) {
    null
}
