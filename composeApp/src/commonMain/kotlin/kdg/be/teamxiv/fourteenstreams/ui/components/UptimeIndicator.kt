package kdg.be.teamxiv.fourteenstreams.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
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
fun UptimeIndicator(
    isStreaming: Boolean = false,
    modifier: Modifier = Modifier,
    viewModel: MainViewModel
) {
    val statusColor = if (isStreaming) Color.Red else Color.Gray
    val health by viewModel.health.collectAsState()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Text(
            text = health.uptime,
            modifier = Modifier.padding(start = 8.dp),
            fontSize = 18.sp,
            color = statusColor,
            fontWeight = FontWeight.Bold
        )
    }
}