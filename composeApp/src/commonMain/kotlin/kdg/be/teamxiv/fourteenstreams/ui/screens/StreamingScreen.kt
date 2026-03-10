package kdg.be.teamxiv.fourteenstreams.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fourteenstreams.composeapp.generated.resources.Res
import fourteenstreams.composeapp.generated.resources.switch_camera
import fourteenstreams.composeapp.generated.resources.start_stream
import fourteenstreams.composeapp.generated.resources.stop_stream
import kdg.be.teamxiv.fourteenstreams.domain.OverlayPosition
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kdg.be.teamxiv.fourteenstreams.ui.components.AudioVisualiser
import kdg.be.teamxiv.fourteenstreams.ui.components.CameraLens
import kdg.be.teamxiv.fourteenstreams.ui.components.CameraViewer
import kdg.be.teamxiv.fourteenstreams.ui.components.HardwareStats
import kdg.be.teamxiv.fourteenstreams.ui.components.LivestreamIndicator
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun StreamingScreen(
    onNavigateToConfig: () -> Unit,
    toSettings: () -> Unit = {}
) {
    var lensFacing by remember { mutableStateOf(CameraLens.Back) }
    var catGifOn by remember { mutableStateOf(false) }
    var catImageOn by remember { mutableStateOf(false) }
    val streamerManager = koinInject<Streamer>()
    val scope = rememberCoroutineScope()
    val viewModel: MainViewModel = koinViewModel()
    val currentStreamKey by viewModel.streamKey.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        if (!streamerManager.isReady) {
            streamerManager.prepare(currentStreamKey)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CameraViewer(
            modifier = Modifier.fillMaxSize(),
            lens = lensFacing
        )

        Button(
            onClick = onNavigateToConfig,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 100.dp, end = 24.dp)
        ) {
            Text("Overlays")
        }

            Button(
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                enabled = !streamerManager.isStreaming,
                onClick = {
                    lensFacing =
                        if (lensFacing == CameraLens.Back) CameraLens.Front else CameraLens.Back
                }
            ) {
                Text(stringResource(Res.string.switch_camera))
            }

        Button(
            onClick = {
                scope.launch {
                    if (!streamerManager.isStreaming) {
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
            Text(
                if (streamerManager.isStreaming)
                    stringResource(Res.string.stop_stream)
                else
                    stringResource(Res.string.start_stream)
            )
        }

//        Button(
//            onClick = {
//                if (catGifOn) {
//                    scope.launch {
//                        streamerManager.removeFilter(
//                            0
//                        )
//                    }
//                } else {
//                    scope.launch {
//                        val imageBytes = Res.readBytes("drawable/catgiftrans.gif")
//                        streamerManager.addOverlayFromBytes(
//                            0,
//                            imageBytes,
//                            OverlayType.GIF,
//                            OverlayPosition.BOTTOM_RIGHT
//                        )
//                    }
//                }
//                catGifOn = !catGifOn
//            },
//            modifier = Modifier
//                .align(Alignment.BottomEnd)
//                .padding(bottom = 120.dp)
//        ) {
//            Text("cat")
//        }

//        Button(
//            onClick = {
//                if (catImageOn) {
//                    scope.launch {
//                        streamerManager.removeFilter(
//                            0
//                        )
//                    }
//                } else {
//                    scope.launch {
//                        val imageBytes = Res.readBytes("drawable/testkat.jpg")
//                        streamerManager.addOverlayFromBytes(
//                            0,
//                            imageBytes,
//                            OverlayType.STATIC,
//                            OverlayPosition.BOTTOM_LEFT
//                        )
//                    }
//                }
//                catImageOn = !catImageOn
//            },
//            modifier = Modifier
//                .align(Alignment.BottomStart)
//                .padding(bottom = 120.dp)
//        ) {
//            Text("kat")
//        }

        LivestreamIndicator(
            isStreaming = streamerManager.isStreaming,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 48.dp, start = 24.dp)
        )
        AudioVisualiser(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 80.dp, start = 24.dp)
        )
        HardwareStats(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 48.dp, end = 24.dp),
        )
        Button(
            onClick = toSettings,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 150.dp, end = 24.dp)
        ) {
            Text(text = "Settings")
        }
    }
}