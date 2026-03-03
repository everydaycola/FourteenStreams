package kdg.be.teamxiv.fourteenstreams.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import platform.UIKit.UIColor
import platform.UIKit.UIView

@Composable
actual fun CameraViewer(modifier: Modifier, lens: CameraLens) {
    val streamerManager = koinInject<Streamer>()

    UIKitView(
        factory = {
            val container = UIView()
            container.backgroundColor = UIColor.blackColor
            streamerManager.attachPreviewView(view = container)
            kotlinx.coroutines.MainScope().launch {
                try {
                    streamerManager.prepare("test-endpoint")
                } catch (e: Exception) {
                    println("Streamer error: $e")
                }
            }
            container
        },
        modifier = modifier,
        update = { view ->
            // Handle updates like orientation changes here if needed
        }
    )
}