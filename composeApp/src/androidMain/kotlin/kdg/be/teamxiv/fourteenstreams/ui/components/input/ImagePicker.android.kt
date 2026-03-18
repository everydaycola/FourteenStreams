package kdg.be.teamxiv.fourteenstreams.ui.components.input

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext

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
