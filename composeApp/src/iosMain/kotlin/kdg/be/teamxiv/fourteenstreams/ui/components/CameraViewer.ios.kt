package kdg.be.teamxiv.fourteenstreams.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kdg.be.teamxiv.fourteenstreams.domain.CameraLens
import kdg.be.teamxiv.fourteenstreams.manager.streamer.Streamer
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import platform.UIKit.UIView

@Composable
actual fun CameraViewer(modifier: Modifier, lens: CameraLens) {
    val streamerManager = koinInject<Streamer>()
    val viewModel: MainViewModel = koinViewModel()

    UIKitView(
        factory = {
            val view = streamerManager.providePreviewView() as UIView
            view
        },
        modifier = modifier,
        update = { _ -> }
    )

    LaunchedEffect(Unit) {
        try {
            streamerManager.prepare(viewModel.streamUri)
        } catch (e: Exception) {
            println("Streamer error: $e")
        }
    }
}