package id.neotica.neostore.admin.platform

import androidx.compose.ui.graphics.ImageBitmap

expect fun encodeImageBitmapToPng(bitmap: ImageBitmap): ByteArray?
