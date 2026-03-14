package kdg.be.teamxiv.fourteenstreams.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.interop.UIKitViewController
import kotlinx.cinterop.ExperimentalForeignApi
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.Foundation.NSData
import platform.Foundation.getBytes
import platform.darwin.NSObject
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSItemProviderReadingProtocol

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun ImagePicker(onImageSelected: (ByteArray, String) -> Unit) {
    val delegate = remember {
        object : NSObject(), PHPickerViewControllerDelegateProtocol {
            override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
                val result = didFinishPicking.firstOrNull() as? PHPickerResult
                val itemProvider = result?.itemProvider

                if (itemProvider != null && itemProvider.canLoadObjectOfClass(UIImage as NSItemProviderReadingProtocol)) {
                    itemProvider.loadObjectOfClass(UIImage as NSItemProviderReadingProtocol) { image, error ->
                        if (image is UIImage) {
                            val jpegData = UIImageJPEGRepresentation(image, 0.8)
                            if (jpegData != null) {
                                val byteArray = jpegData.toByteArray()
                                onImageSelected(byteArray, "picked_image.jpg")
                            }
                        }
                    }
                }
                picker.dismissViewControllerAnimated(true, null)
            }
        }
    }

    val pickerController = remember {
        val configuration = PHPickerConfiguration()
        configuration.filter = PHPickerFilter.imagesFilter()
        configuration.selectionLimit = 1
        PHPickerViewController(configuration).apply {
            this.delegate = delegate
        }
    }

    UIKitViewController(
        factory = { pickerController },
        modifier = Modifier.fillMaxSize(),
        update = { }
    )
}

@OptIn(ExperimentalForeignApi::class)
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