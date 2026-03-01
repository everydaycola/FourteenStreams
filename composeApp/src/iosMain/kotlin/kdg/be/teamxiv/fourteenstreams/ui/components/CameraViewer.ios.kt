package kdg.be.teamxiv.fourteenstreams.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import org.koin.compose.koinInject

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

    Box(
        modifier = Modifier
            .size(150.dp)
            .background(Color.Red)
    )
}