package kdg.be.teamxiv.fourteenstreams.ui.components.monitoring

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fourteenstreams.composeapp.generated.resources.Res
import fourteenstreams.composeapp.generated.resources.left_short
import fourteenstreams.composeapp.generated.resources.right_short
import kdg.be.teamxiv.fourteenstreams.manager.AudioAnalyzer
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject


@Composable
fun AudioVisualiser(modifier: Modifier = Modifier) {
    val audioAnalyzer = koinInject<AudioAnalyzer>()
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Start
    ) {
        AudioBar(audioAnalyzer.leftLevel, stringResource(Res.string.left_short))
        Spacer(Modifier.width(8.dp))
        AudioBar(audioAnalyzer.rightLevel, stringResource(Res.string.right_short))
    }
}