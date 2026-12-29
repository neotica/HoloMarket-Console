package id.neotica.neostore.admin.platform

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontFamily

private val isMacOs: Boolean
    get() = System.getProperty("os.name").orEmpty().startsWith("Mac", ignoreCase = true)

@OptIn(ExperimentalTextApi::class)
actual fun platformFontFamily(): FontFamily =
    if (isMacOs) FontFamily("System Font") else FontFamily.Default
