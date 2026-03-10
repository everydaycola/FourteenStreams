package kdg.be.teamxiv.fourteenstreams.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel

@Composable
fun StreamHealthVisual(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel
) {
    val health by viewModel.health.collectAsState()


    Row(
        modifier = modifier
            .background(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Column() {
            Text(
                text = "Dropped Frames",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Audio: ${health.droppedAudioFrames}",
                modifier = Modifier.padding(start = 12.dp),
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                color = Color.White
            )
            Text(
                text = "Video: ${health.droppedVideoFrames}",
                modifier = Modifier.padding(start = 12.dp),
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                color = Color.White
            )
        }
        Column(modifier = Modifier.padding(start = 8.dp)) {
            Text(
                text = "Bitrate",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,

                )
            Text(
                text = "${ health.bitrateKbps } Kbps",
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                color = Color.White,
                modifier = Modifier.padding(start = 12.dp)
            )

        }
    }
}