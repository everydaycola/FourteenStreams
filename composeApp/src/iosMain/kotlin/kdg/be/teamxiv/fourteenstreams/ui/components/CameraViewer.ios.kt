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
    LaunchedEffect(Unit) {
        try {
            streamerManager.prepare("test-endpoint")
        } catch (e: Exception) {
            println("Streamer error: $e")
        }
    }

    UIKitView(
        factory = {
            val container = UIView()
            (streamerManager as? Streamer)?.attachPreviewView(view = container)
            container
        },
        modifier = modifier,
        update = {view ->}
    )
}