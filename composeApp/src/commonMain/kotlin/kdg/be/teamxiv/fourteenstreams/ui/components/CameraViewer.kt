package kdg.be.teamxiv.fourteenstreams.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier


enum class CameraLens{
    Front, Back
}

@Composable
expect fun CameraViewer(
    modifier: Modifier = Modifier,
    lens:CameraLens = CameraLens.Back
)