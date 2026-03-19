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

/**
 * iOS-specific implementation of the [CameraViewer].
 * It uses [UIKitView] to embed a native [UIView] provided by the [Streamer] (which is implemented in Swift).
 * The preview view is initialized and the streamer is prepared with the current stream URI.
 *
 * @param modifier The modifier to be applied to the layout.
 * @param lens The desired camera lens (Front or Back) to use for the preview.
 */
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