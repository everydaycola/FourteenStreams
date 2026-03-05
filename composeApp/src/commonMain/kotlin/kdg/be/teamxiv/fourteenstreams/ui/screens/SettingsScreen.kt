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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kdg.be.teamxiv.fourteenstreams.domain.StreamingProtocol
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.log

@Composable
fun SettingScreen(onBackClick: () -> Unit) {
    val streamerManager = koinInject<Streamer>()
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    val viewModel: MainViewModel = koinViewModel()

    val protocols = listOf("RTMP", "SRT")
    var selectedProtocol by remember { mutableStateOf(protocols[0]) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            IconButton(onClick = onBackClick) {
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

        //TODO: Stream protocol
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Stream Protocol",
                style = MaterialTheme.typography.headlineSmall
            )
            Box {
                TextButton(onClick = { expanded = true }) {
                    Text(
                        text = selectedProtocol,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    protocols.forEach { protocol ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = protocol,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            },
                            onClick = {
                                selectedProtocol = protocol
                                expanded = false
                                viewModel.updateProtocol(StreamingProtocol.valueOf(protocol))
                            }
                        )
                    }
                }
            }
        }

        //TODO: Stream key
    }
}