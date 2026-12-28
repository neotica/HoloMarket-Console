package id.neotica.neostore.admin.platform

fun exportIconToDownloads(iconBytes: ByteArray, fileName: String) {
    exportFileToDownloads(iconBytes, fileName, "image/png")
}

expect fun exportFileToDownloads(bytes: ByteArray, fileName: String, mimeType: String)
