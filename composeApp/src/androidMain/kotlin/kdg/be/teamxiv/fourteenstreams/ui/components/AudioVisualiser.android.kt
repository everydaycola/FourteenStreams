package kdg.be.teamxiv.fourteenstreams.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AudioBar(audioPercentage: Float, labelText: String) {
    Column {
        Box(
            modifier = Modifier
                .background(color = Color.Gray)
                .size(10.dp, 25.dp)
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
            text = labelText,
            fontSize = 5.sp,
        )
    }
}

@Preview
@Composable
fun AudioVisualiser(
) {
    Row() {
        AudioBar(0.7f, "L")
    }
}