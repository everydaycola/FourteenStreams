package kdg.be.teamxiv.fourteenstreams.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kdg.be.teamxiv.fourteenstreams.domain.CameraLens


@Composable
expect fun CameraViewer(
    modifier: Modifier = Modifier,
    lens: CameraLens = CameraLens.Back
)