package kdg.be.teamxiv.fourteenstreams.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import org.koin.compose.koinInject
import platform.UIKit.UIView

@Composable
actual fun CameraViewer(modifier: Modifier, lens: CameraLens) {
    val streamerManager = koinInject<Streamer>()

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
            streamerManager.prepare("test-endpoint")
        } catch (e: Exception) {
            println("Streamer error: $e")
        }
    }
}