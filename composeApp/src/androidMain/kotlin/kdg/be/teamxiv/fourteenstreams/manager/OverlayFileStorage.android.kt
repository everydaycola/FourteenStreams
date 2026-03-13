package kdg.be.teamxiv.fourteenstreams.manager

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

actual class OverlayFileStorage(context: Context) {
    private val overlayDir = File(context.filesDir, "overlays").apply {
        if (!exists()) mkdirs()
    }

    actual suspend fun saveOverlay(id: Int, bytes: ByteArray): String = withContext(Dispatchers.IO) {
        val fileName = "overlay_$id.bin"
        val file = File(overlayDir, fileName)
        file.writeBytes(bytes)
        fileName
    }

    actual suspend fun loadOverlay(fileName: String): ByteArray? = withContext(Dispatchers.IO) {
        val file = File(overlayDir, fileName)
        if (file.exists()) {
            val bytes = file.readBytes()
            bytes
        } else {
            null
        }
    }

    actual suspend fun deleteOverlay(fileName: String) {
        withContext(Dispatchers.IO) {
            val file = File(overlayDir, fileName)
            if (file.exists()) file.delete()
        }
    }
}
