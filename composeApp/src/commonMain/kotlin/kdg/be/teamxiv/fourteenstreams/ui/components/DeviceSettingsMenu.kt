import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kdg.be.teamxiv.fourteenstreams.ui.components.DeviceDropdown
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DeviceSettingsMenu(
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: MainViewModel = koinViewModel()
    LaunchedEffect(Unit) {
        viewModel.loadDevices()
    }

    Surface(
        modifier = modifier.fillMaxHeight().fillMaxWidth().padding(32.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Stream Settings", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(24.dp))

            Text("Video Source", style = MaterialTheme.typography.labelLarge)
            DeviceDropdown(
                selectedDevice = viewModel.selectedVideoDevice,
                options = viewModel.videoDevices.map { it.name }.ifEmpty { listOf("No cameras found") },
                onDeviceSelected = { viewModel.onVideoDeviceChange(it) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text("Audio Input", style = MaterialTheme.typography.labelLarge)
            DeviceDropdown(
                selectedDevice = viewModel.selectedAudioDevice,
                options = viewModel.audioDevices.map { it.name }.ifEmpty { listOf("No audio devices found") },
                onDeviceSelected = { viewModel.onAudioDeviceChange(it) }
            )

            Spacer(modifier = Modifier.weight(1f))

            Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                Text("Close")
            }
        }
    }
}
