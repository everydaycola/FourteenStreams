package kdg.be.teamxiv.fourteenstreams.ui.components

import android.annotation.SuppressLint
import android.util.Log
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.camera.core.CameraSelector
import androidx.camera.view.LifecycleCameraController
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.thibaultbee.streampack.core.interfaces.startPreview
import io.github.thibaultbee.streampack.core.interfaces.stopPreview
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
actual fun CameraViewer(modifier: Modifier, lens: CameraLens) {
    val context = LocalContext.current
    //val lifecycleOwner = LocalLifecycleOwner.current

    //Inject into the cameraviewer.
    val streamerManager = koinInject<Streamer>()

    /*val cameraController = remember {
        LifecycleCameraController(context).apply {
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            bindToLifecycle(lifecycleOwner)
        }
    }

    LaunchedEffect(lens) {
        cameraController.cameraSelector = when (lens) {
            CameraLens.Front -> CameraSelector.DEFAULT_FRONT_CAMERA
            CameraLens.Back -> CameraSelector.DEFAULT_BACK_CAMERA
        }
    }*/

    LaunchedEffect(Unit) {
        if (!streamerManager.isReady) {
            streamerManager.prepare()
        }
    }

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
                            Log.i("STREAM", "ja tis implemented");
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
            Button(
                onClick = {
                    if(!streamerManager.isStreaming){
                        streamerManager.startStreaming()
                    }else{
                        streamerManager.stopStreaming()
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 120.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (streamerManager.isStreaming) Color.Red else Color.Green
                )
            ) {
                Text(if (streamerManager.isStreaming) "Stop Stream" else "Start Stream")
            }
    }

    /*AndroidView(
        modifier = modifier,
        factory = { ctx ->
            PreviewView(ctx).apply {
                controller = cameraController
            }
        }
    )*/
}