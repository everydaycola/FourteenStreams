package kdg.be.teamxiv.fourteenstreams.ui.components.monitoring

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fourteenstreams.composeapp.generated.resources.Res
import fourteenstreams.composeapp.generated.resources.off_air
import fourteenstreams.composeapp.generated.resources.on_air
import org.jetbrains.compose.resources.stringResource

@Preview
@Composable
fun LivestreamIndicator(
    isStreaming:Boolean = false,
    modifier: Modifier = Modifier
) {
    val statusColor = if (isStreaming) Color.Red else Color.Gray
    val statusText = if (isStreaming) stringResource(Res.string.on_air) else stringResource(Res.string.off_air)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(color = statusColor, shape = CircleShape)
        )

        Text(
            text = statusText,
            modifier = Modifier.padding(start = 8.dp),
            fontSize = 24.sp,
            color = statusColor,
            fontWeight = FontWeight.Bold
        )
    }
}