package kdg.be.teamxiv.fourteenstreams.ui.components

import android.annotation.SuppressLint
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.pedro.library.view.OpenGlView
import kdg.be.teamxiv.fourteenstreams.manager.AndroidStreamer
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
@SuppressLint("MissingPermission")
actual fun CameraViewer(modifier: Modifier, lens: CameraLens) {
    val streamerManager = koinInject<Streamer>() as AndroidStreamer
    val scope = rememberCoroutineScope()

    LaunchedEffect(lens) {
        if (streamerManager.isReady) {
            streamerManager.switchCamera()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        @SuppressLint("MissingPermission")
        AndroidView(
            modifier = modifier.fillMaxSize(),
            factory = { ctx ->
                OpenGlView(ctx).apply {
                    scope.launch {
                        while (!streamerManager.isReady) {
                            delay(100)
                        }
                        try {
                            streamerManager.startPreview(this@apply)
                        } catch (e: Exception) {
                            Log.e("Streamer", "Preview failed", e)
                        }
                    }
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