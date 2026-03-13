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

// AI generated me this class as well, so no real point in deleting it, but it has never been tested (as of 10/03)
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

    actual suspend fun saveOverlay(id: Int, bytes: ByteArray): String {
        val fileName = "overlay_$id.bin"
        val fileUrl = documentDirectory.URLByAppendingPathComponent(fileName)!!
        val nsData = bytes.usePinned { pinned ->
            NSData.dataWithBytes(pinned.addressOf(0), bytes.size.toULong())
        }
        nsData.writeToURL(fileUrl, true)
        return fileName
    }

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

    actual suspend fun deleteOverlay(fileName: String) {
        val fileUrl = documentDirectory.URLByAppendingPathComponent(fileName)!!
        if (fileManager.fileExistsAtPath(fileUrl.path!!)) {
            fileManager.removeItemAtURL(fileUrl, null)
        }
    }
}
