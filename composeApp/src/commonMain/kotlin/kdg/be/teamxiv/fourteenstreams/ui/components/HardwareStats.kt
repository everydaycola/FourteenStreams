package kdg.be.teamxiv.fourteenstreams.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kdg.be.teamxiv.fourteenstreams.manager.HardwareMonitor
import kotlinx.coroutines.delay
import org.koin.compose.koinInject
import kotlin.math.abs
import kotlin.math.roundToInt


// I assumed there would be an automatic way to do this. But AI says there is not ??
private fun format1dp(value: Float): String {
    val scaled = (value * 10f).roundToInt()
    val whole = scaled / 10
    val frac = abs(scaled % 10)
    return "$whole.$frac"
}


@Composable
fun HardwareStats(
    modifier: Modifier = Modifier,
    refreshMs: Long = 1_000L,
) {
    val monitor = koinInject<HardwareMonitor>()
    var memoryStats by remember { mutableStateOf("RAM: --") }
    var appMemory by remember { mutableStateOf("App RAM: --") }
    var temperature by remember { mutableStateOf("Temp: --") }

    LaunchedEffect(monitor, refreshMs) {
        while (true) {
            memoryStats = "RAM: " + runCatching { format1dp(monitor.getMemoryStats()) }
                .getOrElse { "--" }+ "%"

            appMemory = "App RAM: " + runCatching { monitor.getAppMemoryUsage() }
                .getOrElse { "--" } + "MB"

            temperature = "Temp: " + runCatching { monitor.getDeviceTemperature() }
                .getOrElse { "--" } + "°C"
            delay(refreshMs)
        }
    }

    Box(
        modifier = modifier
            .background(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = memoryStats, color = Color.White, fontFamily = FontFamily.Monospace)
            Text(text = appMemory, color = Color.White, fontFamily = FontFamily.Monospace)
            Text(text = temperature, color = Color.White, fontFamily = FontFamily.Monospace)
        }
    }
}