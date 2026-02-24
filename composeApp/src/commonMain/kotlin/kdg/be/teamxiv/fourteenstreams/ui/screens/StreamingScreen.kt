package kdg.be.teamxiv.fourteenstreams.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fourteenstreams.composeapp.generated.resources.Res
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kdg.be.teamxiv.fourteenstreams.manager.NotificationManager
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kdg.be.teamxiv.fourteenstreams.ui.components.AudioVisualiser
import kdg.be.teamxiv.fourteenstreams.ui.components.CameraLens
import kdg.be.teamxiv.fourteenstreams.ui.components.CameraViewer
import kdg.be.teamxiv.fourteenstreams.ui.components.LivestreamIndicator
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun StreamingScreen() {
    var lensFacing by remember { mutableStateOf(CameraLens.Back) }
    val streamerManager = koinInject<Streamer>()
    val notificationManager = koinInject<NotificationManager>()
    val scope = rememberCoroutineScope()
    val viewModel: MainViewModel = koinViewModel()

    LaunchedEffect(Unit) {
        if (!streamerManager.isReady) {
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
            onClick = {
                lensFacing =
                    if (lensFacing == CameraLens.Back) CameraLens.Front else CameraLens.Back
            }
        ) {
            Text("Switch Camera")
        }
        Button(
            onClick = {
                if (!streamerManager.isStreaming) {
                    scope.launch {
                        streamerManager.startStreaming()
                    }
                } else {
                    scope.launch {
                        streamerManager.stopStreaming()
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 120.dp)
        ) {
            Text(if (streamerManager.isStreaming) "Stop Stream" else "Start Stream")
        }

        LivestreamIndicator(
            isStreaming = streamerManager.isStreaming,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 48.dp, start = 24.dp)
        )
        AudioVisualiser(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top=80.dp,  start = 24.dp)
        )


    }
}