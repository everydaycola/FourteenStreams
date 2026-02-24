package kdg.be.teamxiv.fourteenstreams.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fourteenstreams.composeapp.generated.resources.Res
import fourteenstreams.composeapp.generated.resources.left_short
import fourteenstreams.composeapp.generated.resources.right_short
import kdg.be.teamxiv.fourteenstreams.manager.AudioAnalyzer
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
fun AudioBar(audioPercentage: Float, labelText: String) {
    Column(
        modifier = Modifier.width(8.dp)
    ) {
        Box(
            modifier = Modifier
                .background(color = Color.Gray)
                .fillMaxWidth()
                .height(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(color = Color.White)
                    .fillMaxWidth()
                    .fillMaxHeight(fraction = audioPercentage)
                    .align(Alignment.BottomCenter)
            )
        }
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = labelText,
            textAlign = TextAlign.Center,
            color = Color.White,
            fontSize = 16.sp,
        )
    }
}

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