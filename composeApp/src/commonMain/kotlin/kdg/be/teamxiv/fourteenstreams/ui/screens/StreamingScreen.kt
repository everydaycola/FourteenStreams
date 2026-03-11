import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fourteenstreams.composeapp.generated.resources.Res
import fourteenstreams.composeapp.generated.resources.start_stream
import fourteenstreams.composeapp.generated.resources.stop_stream
import fourteenstreams.composeapp.generated.resources.switch_camera
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kdg.be.teamxiv.fourteenstreams.ui.components.AudioVisualiser
import kdg.be.teamxiv.fourteenstreams.ui.components.CameraLens
import kdg.be.teamxiv.fourteenstreams.ui.components.CameraViewer
import kdg.be.teamxiv.fourteenstreams.ui.components.LivestreamIndicator
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun StreamingScreen() {
    var lensFacing by remember { mutableStateOf(CameraLens.Back) }
    val streamerManager = koinInject<Streamer>()
    val scope = rememberCoroutineScope()
    val viewModel: MainViewModel = koinViewModel()

    val isStreaming by streamerManager.isStreaming.collectAsState(initial = false)
    val isReady by streamerManager.isReady.collectAsState(initial = false)

    LaunchedEffect(Unit) {
        if (!isReady) {
            streamerManager.prepare(viewModel.streamUri)
            val imageBytes = Res.readBytes("drawable/testkat.jpg")
            streamerManager.setOverlayFromBytes(imageBytes, OverlayType.STATIC)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CameraViewer(
            modifier = Modifier.fillMaxSize(),
            lens = lensFacing
        )

        Button(
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
            enabled = !isStreaming,
            onClick = {
                lensFacing = if (lensFacing == CameraLens.Back) CameraLens.Front else CameraLens.Back
            }
        ) {
            Text(stringResource(Res.string.switch_camera))
        }

        Button(
            onClick = {
                scope.launch {
                    if (!isStreaming) {
                        streamerManager.startStreaming()
                    } else {
                        streamerManager.stopStreaming()
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 120.dp)
        ) {
            Text(if (isStreaming) stringResource(Res.string.stop_stream) else stringResource(Res.string.start_stream))
        }

        LivestreamIndicator(
            isStreaming = isStreaming,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 48.dp, start = 24.dp)
        )

        AudioVisualiser(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 80.dp, start = 24.dp)
        )
    }
}