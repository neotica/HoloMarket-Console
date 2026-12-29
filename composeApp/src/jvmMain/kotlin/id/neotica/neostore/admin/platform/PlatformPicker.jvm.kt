package id.neotica.neostore.admin.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.awtTransferable
import java.awt.FileDialog
import java.awt.Frame
import java.awt.datatransfer.DataFlavor
import java.io.File

@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun rememberPlatformFileDropTarget(
    onDragStarted: () -> Unit,
    onDragEnded: () -> Unit,
    onFilesDropped: (List<PlatformFile>) -> Unit,
): DragAndDropTarget {
    val start by rememberUpdatedState(onDragStarted)
    val end by rememberUpdatedState(onDragEnded)
    val dropped by rememberUpdatedState(onFilesDropped)

    return remember(start, end, dropped) {
        object : DragAndDropTarget {
            override fun onStarted(event: DragAndDropEvent) {
                super.onStarted(event)
                start()
            }

            override fun onEnded(event: DragAndDropEvent) {
                super.onEnded(event)
                end()
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                end()
                val transferable = event.awtTransferable
                if (transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                    val files = transferable.getTransferData(DataFlavor.javaFileListFlavor) as List<*>
                    val validFiles = files.filterIsInstance<File>().map { platformFileFromJavaFile(it) }
                    if (validFiles.isNotEmpty()) {
                        dropped(validFiles)
                        return true
                    }
                }
                return false
            }
        }
    }
}

@Composable
actual fun rememberPlatformImagePicker(onImagePicked: (PlatformFile) -> Unit): () -> Unit {
    val picked by rememberUpdatedState(onImagePicked)
    return remember(picked) {
        {
            pickNativeFiles(
                title = "Select App Icon",
                multiple = false,
                extensions = IMAGE_EXTENSIONS
            ).firstOrNull()?.let { picked(platformFileFromJavaFile(it)) }
        }
    }
}

@Composable
actual fun rememberPlatformImagesPicker(onImagesPicked: (List<PlatformFile>) -> Unit): () -> Unit {
    val picked by rememberUpdatedState(onImagesPicked)
    return remember(picked) {
        {
            val files = pickNativeFiles(
                title = "Select Screenshots",
                multiple = true,
                extensions = IMAGE_EXTENSIONS
            )
            if (files.isNotEmpty()) {
                picked(files.map { platformFileFromJavaFile(it) })
            }
        }
    }
}

@Composable
actual fun rememberPlatformFilePicker(onFilesPicked: (List<PlatformFile>) -> Unit): () -> Unit {
    val picked by rememberUpdatedState(onFilesPicked)
    return remember(picked) {
        {
            val files = pickNativeFiles(
                title = "Select APK(s)",
                multiple = true,
                extensions = listOf("apk")
            )
            if (files.isNotEmpty()) {
                picked(files.map { platformFileFromJavaFile(it) })
            }
        }
    }
}

private val IMAGE_EXTENSIONS = listOf("png", "jpg", "jpeg")

private fun pickNativeFiles(title: String, multiple: Boolean, extensions: List<String>): List<File> {
    val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
    dialog.isMultipleMode = multiple
    dialog.setFilenameFilter { _, name ->
        extensions.any { name.endsWith(".$it", ignoreCase = true) }
    }
    dialog.isVisible = true
    return dialog.files?.toList().orEmpty()
}
