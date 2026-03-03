package kdg.be.teamxiv.fourteenstreams.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingScreen() {
    val streamerManager = koinInject<Streamer>()
    val scope = rememberCoroutineScope()
    val viewModel: MainViewModel = koinViewModel()

    Box(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Settings",
            fontWeight = FontWeight.Bold
        )
    }
}