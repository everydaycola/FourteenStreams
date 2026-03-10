package kdg.be.teamxiv.fourteenstreams.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox

@Composable
fun SettingScreen(onBackClick: () -> Unit) {
    val viewModel: MainViewModel = koinViewModel()

    val savedProtocol by viewModel.selectedProtocol.collectAsStateWithLifecycle()
    val savedStreamKey by viewModel.streamKey.collectAsStateWithLifecycle()
    val savedStatsVisible by viewModel.showHardwareStats.collectAsStateWithLifecycle()

    var tempProtocol by remember(savedProtocol) { mutableStateOf(savedProtocol) }
    var tempStreamKey by remember(savedStreamKey) { mutableStateOf(savedStreamKey) }
    var tempStatsVisible by remember(savedStatsVisible) { mutableStateOf(savedStatsVisible) }
    var expanded by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }

    val isChanged = tempProtocol != savedProtocol
            || tempStreamKey != savedStreamKey
            || tempStatsVisible != savedStatsVisible

    val handleBackAttempt = {
        if (isChanged) {
            showExitDialog = true
        } else {
            onBackClick()
        }
    }


    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Unsaved Changes") },
            text = { Text("You have unsaved settings. Do you want to discard them?") },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onBackClick()
                }) {
                    Text("Discard changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Continue editing")
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        ) {
            IconButton(onClick = handleBackAttempt) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Text(
                text = "Settings",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Stream Protocol", style = MaterialTheme.typography.headlineSmall)
            Box {
                TextButton(onClick = { expanded = true }) {
                    Text(text = tempProtocol, style = MaterialTheme.typography.bodyLarge)
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    viewModel.protocols.forEach { protocol ->
                        DropdownMenuItem(
                            text = { Text(protocol) },
                            onClick = {
                                tempProtocol = protocol
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Show Hardware Stats", style = MaterialTheme.typography.headlineSmall)
            Checkbox(
                checked = tempStatsVisible,
                onCheckedChange = { tempStatsVisible = it }
            )
        }

        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Streaming endpoint", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = tempStreamKey,
                onValueChange = { tempStreamKey = it },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                label = { Text("Enter stream url") },
                singleLine = true
            )

            TextButton(
                onClick = {
                    viewModel.updateProtocol(tempProtocol)
                    viewModel.updateStreamKey(tempStreamKey)
                    viewModel.toggleHardwareStats(tempStatsVisible)
                },
                modifier = Modifier.align(Alignment.End).padding(top = 16.dp),
                enabled = isChanged
            ) {
                Text(
                    text = if (isChanged) "Apply Changes" else "Saved",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}