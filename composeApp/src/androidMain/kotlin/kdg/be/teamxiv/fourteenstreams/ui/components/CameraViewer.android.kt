package kdg.be.teamxiv.fourteenstreams.ui.components

import android.annotation.SuppressLint
import android.util.Log
import android.view.SurfaceHolder
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.pedro.library.view.OpenGlView
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
@SuppressLint("MissingPermission")
actual fun CameraViewer(modifier: Modifier, lens: CameraLens) {
    val streamerManager = koinInject<Streamer>()
    val scope = rememberCoroutineScope()

    LaunchedEffect(lens) {
        if (streamerManager.isReady) {
            streamerManager.switchCamera()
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
                                while (!streamerManager.isReady) {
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
                        ) {
                        }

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
}