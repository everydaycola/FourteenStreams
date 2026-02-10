package kdg.be.teamxiv.fourteenstreams.ui.components

import android.annotation.SuppressLint
import android.util.Log
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import io.github.thibaultbee.streampack.core.interfaces.startPreview
import io.github.thibaultbee.streampack.core.interfaces.stopPreview
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
@SuppressLint("MissingPermission")
actual fun CameraViewer(modifier: Modifier, lens: CameraLens) {
    val streamerManager = koinInject<Streamer>()
    val scope = rememberCoroutineScope()

    Box(modifier = modifier.fillMaxSize()) {
        @SuppressLint("MissingPermission")
        AndroidView(
            modifier = modifier.fillMaxSize(),
            factory = { ctx ->
                SurfaceView(ctx).apply {
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceChanged(
                            p0: SurfaceHolder,
                            p1: Int,
                            p2: Int,
                            p3: Int
                        ) {
                            Log.i("STREAM", "ja tis implemented")
                        }

                        override fun surfaceCreated(holder: SurfaceHolder) {
                            scope.launch {
                                while (!streamerManager.isReady) {
                                    kotlinx.coroutines.delay(100)
                                }
                                try {
                                    streamerManager.streamer.startPreview(this@apply)
                                } catch (e: Exception) {
                                    Log.e("Streamer", "Preview failed", e)
                                }
                            }
                        }

                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            scope.launch {
                                streamerManager.streamer.stopPreview()
                            }
                        }
                    })
                }
            }
        )
    }
}