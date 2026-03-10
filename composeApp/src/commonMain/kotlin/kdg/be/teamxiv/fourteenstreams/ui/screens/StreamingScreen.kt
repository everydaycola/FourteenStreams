package kdg.be.teamxiv.fourteenstreams.ui.screens

import DeviceSettingsMenu
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fourteenstreams.composeapp.generated.resources.Res
import fourteenstreams.composeapp.generated.resources.start_stream
import fourteenstreams.composeapp.generated.resources.stop_stream
import fourteenstreams.composeapp.generated.resources.switch_camera
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kdg.be.teamxiv.fourteenstreams.domain.StreamHealth
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kdg.be.teamxiv.fourteenstreams.ui.components.AudioVisualiser
import kdg.be.teamxiv.fourteenstreams.ui.components.CameraLens
import kdg.be.teamxiv.fourteenstreams.ui.components.CameraViewer
import kdg.be.teamxiv.fourteenstreams.ui.components.HardwareStats
import kdg.be.teamxiv.fourteenstreams.ui.components.LivestreamIndicator
import kdg.be.teamxiv.fourteenstreams.ui.components.StreamHealthVisual
import kdg.be.teamxiv.fourteenstreams.ui.components.UptimeIndicator
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun StreamingScreen(
    toSettings: () -> Unit = {}
) {
    var lensFacing by remember { mutableStateOf(CameraLens.Back) }
    var isMenuOpen by remember { mutableStateOf(false) }

    val streamerManager = koinInject<Streamer>()
    val scope = rememberCoroutineScope()
    val viewModel: MainViewModel = koinViewModel()
    val currentStreamKey by viewModel.streamKey.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        if (!streamerManager.isReady) {

            streamerManager.prepare(currentStreamKey)

            try {
                val imageBytes = Res.readBytes("drawable/testkat.jpg")
                streamerManager.setOverlayFromBytes(imageBytes, OverlayType.STATIC)
            } catch (e: Exception) {
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CameraViewer(
            modifier = Modifier.fillMaxSize(),
            lens = lensFacing
        )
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
                        viewModel.toggleMonitoring()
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

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 48.dp, start = 24.dp)
        ) {
            LivestreamIndicator(
                isStreaming = streamerManager.isStreaming,
                modifier = Modifier
            )
            UptimeIndicator(
                isStreaming = streamerManager.isStreaming,
                viewModel = viewModel,
                modifier = Modifier
            )
            StreamHealthVisual(
                viewModel = viewModel,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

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
        Button(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 200.dp, end = 24.dp),
            onClick = { isMenuOpen = true }
        ) {
            Text("Device Settings")
        }

        AnimatedVisibility(
            visible = isMenuOpen,
            enter = slideInHorizontally(initialOffsetX = { it }),
            exit = slideOutHorizontally(targetOffsetX = { it }),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            DeviceSettingsMenu(
                onClose = { isMenuOpen = false }
            )
        }
    }
}