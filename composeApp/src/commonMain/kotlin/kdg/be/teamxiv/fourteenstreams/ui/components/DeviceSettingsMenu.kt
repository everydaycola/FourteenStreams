import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kdg.be.teamxiv.fourteenstreams.ui.components.input.DeviceDropdown
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DeviceSettingsMenu(
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: MainViewModel = koinViewModel()

    Surface(
        modifier = modifier.fillMaxHeight().fillMaxWidth().padding(32.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Device Settings", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Video Source", style = MaterialTheme.typography.labelLarge)
                    DeviceDropdown(
                        selectedDevice = viewModel.selectedVideoDevice?.name ?: "Select Video",
                        options = viewModel.videoDevices,
                        onDeviceSelected = { device -> viewModel.onVideoDeviceChange(device) }
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Audio Input", style = MaterialTheme.typography.labelLarge)
                    DeviceDropdown(
                        selectedDevice = viewModel.selectedAudioDevice?.name ?: "Select Audio",
                        options = viewModel.audioDevices,
                        onDeviceSelected = { viewModel.onAudioDeviceChange(it) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "* Bluetooth devices are currently not supported.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Spacer(modifier = Modifier.weight(1f))

            Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                Text("Close")
            }
        }
    }
}
