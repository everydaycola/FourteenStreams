package kdg.be.teamxiv.fourteenstreams.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kdg.be.teamxiv.fourteenstreams.ui.components.CameraLens
import kdg.be.teamxiv.fourteenstreams.ui.components.CameraViewer

@Composable
fun StreamingScreen() {
    var lensFacing by remember { mutableStateOf(CameraLens.Back) }

    Box(modifier = Modifier.fillMaxSize()) {
        CameraViewer(
            modifier = Modifier.fillMaxSize(),
            lens = lensFacing
        )

        Button(
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
            onClick = {
                lensFacing = if (lensFacing == CameraLens.Back) CameraLens.Front else CameraLens.Back
            }
        ) {
            Text("Switch Camera")
        }
    }
}