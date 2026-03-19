package kdg.be.teamxiv.fourteenstreams.ui.components.input

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext

/**
 * Android-specific implementation of the ImagePicker.
 * It uses the [ActivityResultContracts.GetContent] contract to launch the system's media picker
 * and returns the selected image as a [ByteArray] along with its filename.
 *
 * @param onImageSelected A callback function invoked when an image is successfully picked.
 * It provides the image data as a [ByteArray] and the original filename as a [String].
 */
@Composable
actual fun ImagePicker(
    onImageSelected: (ByteArray, String) -> Unit,
    onNoImageSelected: () -> Unit
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val inputStream = context.contentResolver.openInputStream(it)
            val bytes = inputStream?.readBytes()
            val fileName = it.lastPathSegment ?: "New Layer"
            if (bytes != null) {
                onImageSelected(bytes, fileName)
            }
        } ?: onNoImageSelected()
    }

    LaunchedEffect(Unit) {
        launcher.launch("image/*")
    }
}
