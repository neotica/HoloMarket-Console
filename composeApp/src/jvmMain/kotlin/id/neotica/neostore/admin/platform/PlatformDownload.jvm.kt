package id.neotica.neostore.admin.platform

import java.io.File

actual fun exportFileToDownloads(bytes: ByteArray, fileName: String, mimeType: String) {
    val downloadsDir = File(System.getProperty("user.home"), "Downloads")
    downloadsDir.mkdirs()
    val file = File(downloadsDir, fileName)
    file.writeBytes(bytes)
}
