package kdg.be.teamxiv.fourteenstreams

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.permissions.compose.BindEffect
import kdg.be.teamxiv.fourteenstreams.ui.screens.StreamingScreen
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
@Preview
fun App() {
    val viewModel: MainViewModel = koinViewModel()
    BindEffect(viewModel.controller)
    val isCameraGranted by viewModel.isCameraGranted.collectAsState()

    MaterialTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isCameraGranted) {
                StreamingScreen()
            } else {
                Button(
                    onClick = {
                        viewModel.grantPermissions()
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 16.dp)
                ) {
                    Text("Grant Permissions")
                }
            }
        }
    }
}