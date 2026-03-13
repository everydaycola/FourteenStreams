package kdg.be.teamxiv.fourteenstreams.ui.screens

import DeviceSettingsMenu
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fourteenstreams.composeapp.generated.resources.Res
import fourteenstreams.composeapp.generated.resources.camera_rotate_icon
import fourteenstreams.composeapp.generated.resources.layers
import fourteenstreams.composeapp.generated.resources.switch_camera
import fourteenstreams.composeapp.generated.resources.start_stream
import fourteenstreams.composeapp.generated.resources.stop_stream
import fourteenstreams.composeapp.generated.resources.switch_camera
import fourteenstreams.composeapp.generated.resources.video_settings_icon
import kdg.be.teamxiv.fourteenstreams.domain.OverlayPosition
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kdg.be.teamxiv.fourteenstreams.ui.components.ActionButton
import kdg.be.teamxiv.fourteenstreams.ui.components.AudioVisualiser
import kdg.be.teamxiv.fourteenstreams.ui.components.CameraLens
import kdg.be.teamxiv.fourteenstreams.ui.components.CameraViewer
import kdg.be.teamxiv.fourteenstreams.ui.components.HardwareStats
import kdg.be.teamxiv.fourteenstreams.ui.components.LivestreamIndicator
import kdg.be.teamxiv.fourteenstreams.ui.components.StreamHealthVisual
import kdg.be.teamxiv.fourteenstreams.ui.components.UptimeIndicator
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun StreamingScreen(
    onNavigateToConfig: () -> Unit,
    toSettings: () -> Unit
) {
    var lensFacing by remember { mutableStateOf(CameraLens.Back) }
    var isMenuOpen by remember { mutableStateOf(false) }

    val streamerManager = koinInject<Streamer>()
    val scope = rememberCoroutineScope()
    val viewModel: MainViewModel = koinViewModel()
    val currentStreamKey by viewModel.streamKey.collectAsStateWithLifecycle()

    val isStreaming by streamerManager.isStreaming.collectAsState(initial = false)
    val isReady by streamerManager.isReady.collectAsState(initial = false)

    LaunchedEffect(Unit) {
        if (!isReady) {
            streamerManager.prepare(currentStreamKey)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CameraViewer(
            modifier = Modifier.fillMaxSize(),
            lens = lensFacing
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ActionButton(
                painter = painterResource(Res.drawable.layers),
                onClick = onNavigateToConfig,
                contentDescription = "Overlay settings"
            )
            ActionButton(
                painter = painterResource(Res.drawable.video_settings_icon),
                onClick = { isMenuOpen = true },
                enabled = !isStreaming,
                contentDescription = "Device settings"
            )
            ActionButton(
                painter = painterResource(Res.drawable.camera_rotate_icon),
                onClick = {
                    lensFacing =
                        if (lensFacing == CameraLens.Back) CameraLens.Front else CameraLens.Back
                },
                enabled = !isStreaming,
                contentDescription = stringResource(Res.string.switch_camera)
            )
        }

        Button(
            onClick = {
                scope.launch {
                    if (!isStreaming) {
                        streamerManager.startStreaming()
                        viewModel.toggleMonitoring()
                    } else {
                        streamerManager.stopStreaming()
                    }
                }
            },
            enabled = isReady || isStreaming,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        ) {
            Text(
                if (isStreaming)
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
                isStreaming = isStreaming
            )
            UptimeIndicator(
                isStreaming = isStreaming,
                viewModel = viewModel,
                modifier = Modifier
            )
        }

        AudioVisualiser(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 80.dp, start = 24.dp)
        )

        val statsVisible by viewModel.showHardwareStats.collectAsStateWithLifecycle()
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 24.dp, end = 124.dp),
        ) {
            StreamHealthVisual(
                viewModel = viewModel,
            )
            if (statsVisible) {
                HardwareStats(
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 24.dp, end = 48.dp)
        ) {
            IconButton(
                onClick = toSettings,
                modifier = Modifier
                    .size(56.dp)
                    .background(Color.White, shape = CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    modifier = Modifier.size(32.dp),
                    tint = Color.Black
                )
            }
        }

        AnimatedVisibility(
            visible = isMenuOpen,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            DeviceSettingsMenu(
                onClose = { isMenuOpen = false }
            )
        }
    }
}