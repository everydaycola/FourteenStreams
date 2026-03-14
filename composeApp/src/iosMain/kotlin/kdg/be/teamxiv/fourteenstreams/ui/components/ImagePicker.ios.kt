@file:OptIn(ExperimentalForeignApi::class)
package kdg.be.teamxiv.fourteenstreams.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSItemProviderReadingProtocol
import platform.Foundation.getBytes
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.darwin.NSObject
import platform.objc.objc_getClass

@Composable
actual fun ImagePicker(onImageSelected: (ByteArray, String) -> Unit) {
    val rootViewController = UIApplication.sharedApplication.keyWindow?.rootViewController

    val delegate = remember {
        object : NSObject(), PHPickerViewControllerDelegateProtocol {
            override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
                picker.dismissViewControllerAnimated(true, null)

                val result = didFinishPicking.firstOrNull() as? PHPickerResult
                val itemProvider = result?.itemProvider
                if (itemProvider == null) return

                try {
                    val uiImageClass = objc_getClass("UIImage")
                    val providerProtocol = (uiImageClass as? Any) as? NSItemProviderReadingProtocol

                    if (providerProtocol != null && itemProvider.canLoadObjectOfClass(providerProtocol)) {
                        itemProvider.loadObjectOfClass(providerProtocol) { image, _ ->
                            if (image is UIImage) {
                                val jpegData = UIImageJPEGRepresentation(image, 0.8)
                                val bytes = jpegData?.toByteArray()
                                if (bytes != null) {
                                    onImageSelected(bytes, "picked_image.jpg")
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    println("KMP ImagePicker: Error during selection: ${e.message}")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        val configuration = PHPickerConfiguration().apply {
            this.selectionLimit = 1
            this.filter = PHPickerFilter.imagesFilter()
        }

        val pickerController = PHPickerViewController(configuration)
        pickerController.delegate = delegate

        rootViewController?.presentViewController(pickerController, animated = true, completion = null)
    }
}

fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    val result = ByteArray(size)
    if (size > 0) {
        result.usePinned { pinned ->
            getBytes(pinned.addressOf(0), length)
        }
    }
    return result
}