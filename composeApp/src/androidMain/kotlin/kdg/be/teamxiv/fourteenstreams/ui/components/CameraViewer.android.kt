package kdg.be.teamxiv.fourteenstreams.ui.components

import android.annotation.SuppressLint
import android.util.Log
import android.view.SurfaceHolder
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.pedro.library.view.OpenGlView
import kdg.be.teamxiv.fourteenstreams.domain.CameraLens
import kdg.be.teamxiv.fourteenstreams.manager.streamer.AndroidStreamer
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamDeviceManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.Streamer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Android-specific implementation of the [CameraViewer].
 * It wraps the Pedro library's [OpenGlView] using [AndroidView] to provide a real-time camera preview.
 *
 * This component automatically handles camera switching when the [lens] parameter changes
 * and manages the lifecycle of the preview session by starting it when the surface is ready
 * and releasing it when the Composable is disposed.
 *
 * @param modifier The modifier to be applied to the layout.
 * @param lens The desired camera lens (Front or Back) to use for the preview.
 */
@Composable
@SuppressLint("MissingPermission")
actual fun CameraViewer(modifier: Modifier, lens: CameraLens) {
    val streamerManager = koinInject<Streamer>()  as AndroidStreamer
    val streamDeviceManager = koinInject<StreamDeviceManager>()
    val scope = rememberCoroutineScope()
    LaunchedEffect(lens) {
        if (streamerManager.isReady.value && streamerManager.isPreviewing) {
            streamDeviceManager.switchCamera()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        @SuppressLint("MissingPermission")
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                OpenGlView(ctx).apply {
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) {
                            scope.launch {
                                while (!streamerManager.isReady.value) {
                                    delay(100)
                                }
                                try {
                                    if (holder.surface.isValid) {
                                        streamerManager.startPreview(this@apply)
                                    }
                                } catch (e: Exception) {
                                    Log.e("Streamer", "Preview failed", e)
                                }
                            }
                        }

                        override fun surfaceChanged(
                            holder: SurfaceHolder,
                            format: Int,
                            width: Int,
                            height: Int
                        ) {}

                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            streamerManager.stopPreview()
                        }
                    })
                }
            },
            onRelease = {
                streamerManager.release()
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            streamerManager.release()
        }
    }

}