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
import kdg.be.teamxiv.fourteenstreams.diTest.DiTestClass
import kdg.be.teamxiv.fourteenstreams.ui.screens.StreamingScreen
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
@Preview
fun App() {
    val diTest = koinInject<DiTestClass>()

    val factory = rememberPermissionsControllerFactory()
    val controller = remember(factory) { factory.createPermissionsController() }
    val scope = rememberCoroutineScope()
    BindEffect(controller)

    var isCameraGranted by remember { mutableStateOf(false) }

    MaterialTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isCameraGranted) {
                StreamingScreen()
            }
            if (!isCameraGranted) {
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                controller.providePermission(Permission.CAMERA)
                                controller.providePermission(Permission.RECORD_AUDIO)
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
            Text(
                text = diTest.hello(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 64.dp),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}