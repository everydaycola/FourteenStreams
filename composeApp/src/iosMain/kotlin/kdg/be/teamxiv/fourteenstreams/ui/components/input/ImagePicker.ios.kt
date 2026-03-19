package kdg.be.teamxiv.fourteenstreams.ui.components.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerConfigurationAssetRepresentationModeCurrent
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy
import platform.UniformTypeIdentifiers.UTTypeImage

/**
 * iOS-specific implementation of the ImagePicker.
 * It uses the [PHPickerViewController] to allow the user to select an image from their photo library.
 * The selected image is returned as a [ByteArray] to the shared [onImageSelected] callback.
 *
 * @param onImageSelected A callback function invoked when an image is selected, providing the data and a unique name.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun ImagePicker(
    onImageSelected: (ByteArray, String) -> Unit,
    onNoImageSelected: () -> Unit
) {
    val rootViewController = UIApplication.sharedApplication.keyWindow?.rootViewController

    val delegate = remember {
        object : NSObject(), PHPickerViewControllerDelegateProtocol {
            var hasSelectedImage = false

            override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
                val itemProvider = (didFinishPicking.firstOrNull() as? PHPickerResult)?.itemProvider
                    ?: run {
                        dismissPicker(picker) {
                            if (!hasSelectedImage) onNoImageSelected()
                        }
                        return
                    }

                itemProvider.loadDataRepresentationForTypeIdentifier(UTTypeImage.identifier) { data, error ->
                    if (error != null) {
                        println("KMP ImagePicker Error: ${error.localizedDescription}")
                        dismissPicker(picker) {
                            if (!hasSelectedImage) onNoImageSelected()
                        }
                        return@loadDataRepresentationForTypeIdentifier
                    }

                    val imageData = data
                    if (imageData == null) {
                        dismissPicker(picker) {
                            if (!hasSelectedImage) onNoImageSelected()
                        }
                        return@loadDataRepresentationForTypeIdentifier
                    }

                    val bytes = imageData.toByteArray()
                    val uniqueName = "overlay_${NSDate().timeIntervalSince1970.toLong()}"

                    dispatch_async(dispatch_get_main_queue()) {
                        hasSelectedImage = true
                        dismissPicker(picker) {
                            onImageSelected(bytes, uniqueName)
                        }
                    }
                }
            }

            private fun dismissPicker(
                picker: PHPickerViewController,
                onDismissed: () -> Unit
            ) {
                dispatch_async(dispatch_get_main_queue()) {
                    picker.dismissViewControllerAnimated(true) {
                        onDismissed()
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        val configuration = PHPickerConfiguration().apply {
            selectionLimit = 1
            filter = PHPickerFilter.imagesFilter()
            preferredAssetRepresentationMode = PHPickerConfigurationAssetRepresentationModeCurrent
        }

        val pickerController = PHPickerViewController(configuration)
        pickerController.delegate = delegate
        rootViewController?.presentViewController(pickerController, animated = true, completion = null)
    }
}

/**
 * Extension function to convert [NSData] to a Kotlin [ByteArray].
 */
@OptIn(ExperimentalForeignApi::class)
fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    val result = ByteArray(size)
    if (size > 0) {
        result.usePinned { pinned ->
            memcpy(pinned.addressOf(0), bytes, length)
        }
    }
    return result
}