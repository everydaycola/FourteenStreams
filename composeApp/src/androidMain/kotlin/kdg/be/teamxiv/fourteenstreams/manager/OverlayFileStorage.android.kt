package kdg.be.teamxiv.fourteenstreams.manager

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Android-specific implementation of [OverlayFileStorage].
 * This class handles the physical storage of overlay files (images, GIFs) within the application's
 * private internal storage directory.
 */
actual class OverlayFileStorage(context: Context) {
    private val overlayDir = File(context.filesDir, "overlays").apply {
        if (!exists()) mkdirs()
    }

    /**
     * Persists a byte array to a file in the app's internal 'overlays' directory.
     *
     * @param id A unique identifier used to generate the filename (e.g., overlay_1.bin).
     * @param bytes The raw data to be stored.
     * @return The name of the created file.
     */
    actual suspend fun saveOverlay(id: Int, bytes: ByteArray): String = withContext(Dispatchers.IO) {
        val fileName = "overlay_$id.bin"
        val file = File(overlayDir, fileName)
        file.writeBytes(bytes)
        fileName
    }

    /**
     * Retrieves the raw bytes of a previously saved overlay from the 'overlays' directory.
     *
     * @param fileName The name of the file to load.
     * @return The [ByteArray] if the file exists, or `null` if the file cannot be found.
     */
    actual suspend fun loadOverlay(fileName: String): ByteArray? = withContext(Dispatchers.IO) {
        val file = File(overlayDir, fileName)
        if (file.exists()) {
            val bytes = file.readBytes()
            bytes
        } else {
            null
        }
    }

    /**
     * Removes an overlay file from the local 'overlays' directory.
     *
     * @param fileName The name of the file to be permanently deleted.
     */
    actual suspend fun deleteOverlay(fileName: String) {
        withContext(Dispatchers.IO) {
            val file = File(overlayDir, fileName)
            if (file.exists()) file.delete()
        }
    }
}
