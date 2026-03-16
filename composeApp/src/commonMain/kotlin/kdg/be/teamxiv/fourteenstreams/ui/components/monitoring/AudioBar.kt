package kdg.be.teamxiv.fourteenstreams.ui.components.monitoring

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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