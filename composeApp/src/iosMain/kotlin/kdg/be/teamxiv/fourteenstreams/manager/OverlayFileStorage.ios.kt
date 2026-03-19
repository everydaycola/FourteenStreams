package kdg.be.teamxiv.fourteenstreams.manager

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithBytes
import platform.Foundation.writeToURL
import platform.posix.memcpy

/**
 * iOS-specific implementation of [OverlayFileStorage].
 * This class handles the physical storage of overlay files (images, GIFs) within the application's
 * Documents directory on the iOS device.
 */
@OptIn(ExperimentalForeignApi::class)
actual class OverlayFileStorage {
    private val fileManager = NSFileManager.defaultManager
    private val documentDirectory = fileManager.URLForDirectory(
        NSDocumentDirectory,
        NSUserDomainMask,
        null,
        true,
        null
    )!!.URLByAppendingPathComponent("overlays")!!

    init {
        if (!fileManager.fileExistsAtPath(documentDirectory.path!!)) {
            fileManager.createDirectoryAtURL(documentDirectory, true, null, null)
        }
    }

    /**
     * Persists a byte array to a file in the app's 'overlays' directory within the Documents folder.
     *
     * @param id A unique identifier used to generate the filename (e.g., overlay_1.bin).
     * @param bytes The raw data to be stored.
     * @return The name of the created file.
     */
    actual suspend fun saveOverlay(id: Int, bytes: ByteArray): String {
        val fileName = "overlay_$id.bin"
        val fileUrl = documentDirectory.URLByAppendingPathComponent(fileName)!!
        val nsData = bytes.usePinned { pinned ->
            NSData.dataWithBytes(pinned.addressOf(0), bytes.size.toULong())
        }
        nsData.writeToURL(fileUrl, true)
        return fileName
    }

    /**
     * Retrieves the raw bytes of a previously saved overlay from the 'overlays' directory.
     *
     * @param fileName The name of the file to load.
     * @return The [ByteArray] if the file exists, or `null` if the file cannot be found.
     */
    @OptIn(BetaInteropApi::class)
    actual suspend fun loadOverlay(fileName: String): ByteArray? {
        val fileUrl = documentDirectory.URLByAppendingPathComponent(fileName)!!
        val nsData = NSData.create(contentsOfURL = fileUrl) ?: return null
        val bytes = ByteArray(nsData.length.toInt())
        bytes.usePinned { pinned ->
            memcpy(pinned.addressOf(0), nsData.bytes, nsData.length)
        }
        return bytes
    }

    /**
     * Removes an overlay file from the local 'overlays' directory.
     *
     * @param fileName The name of the file to be permanently deleted.
     */
    actual suspend fun deleteOverlay(fileName: String) {
        val fileUrl = documentDirectory.URLByAppendingPathComponent(fileName)!!
        if (fileManager.fileExistsAtPath(fileUrl.path!!)) {
            fileManager.removeItemAtURL(fileUrl, null)
        }
    }
}
