package kdg.be.teamxiv.fourteenstreams

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.compose.BindEffect
import dev.icerock.moko.permissions.compose.rememberPermissionsControllerFactory
import kotlinx.coroutines.launch

@Composable
@Preview
fun App() {
    val factory = rememberPermissionsControllerFactory()
    val controller = remember(factory) { factory.createPermissionsController() }
    val scope = rememberCoroutineScope()
    BindEffect(controller)

    var isCameraGranted by remember { mutableStateOf(false) }

    MaterialTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isCameraGranted) {
                CameraView(
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (!isCameraGranted) {
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                controller.providePermission(Permission.CAMERA)
                                isCameraGranted = true
                            } catch (e: Exception) {
                                isCameraGranted = false
                            }
                        }
                    },
                    modifier = Modifier.align(Alignment.TopCenter)
                        .padding(top = 32.dp)
                ) {
                    Text("Grant Camera Permission")
                }
            }
        }
    }
}