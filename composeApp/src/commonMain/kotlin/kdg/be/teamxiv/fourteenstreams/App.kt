package kdg.be.teamxiv.fourteenstreams

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dev.icerock.moko.permissions.compose.BindEffect
import kdg.be.teamxiv.fourteenstreams.ui.screens.OverlayConfigScreen
import kdg.be.teamxiv.fourteenstreams.ui.screens.StreamingScreen
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
import org.koin.compose.viewmodel.koinViewModel

enum class Screen() {
    Stream,
}

@Composable
@Preview
fun App(
    navController: NavHostController = rememberNavController()
) {
    val viewModel: MainViewModel = koinViewModel()
    BindEffect(viewModel.controller)
    val isCameraGranted by viewModel.isCameraGranted.collectAsState()

    MaterialTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Screen.Stream.name,
                modifier = Modifier
                    .fillMaxSize()
            ) {
                composable(route = Screen.Stream.name) {
                    if (isCameraGranted) {
                        when (viewModel.currentScreen) {
                    is MainViewModel.Screen.Streaming -> StreamingScreen(
                        onNavigateToConfig = { viewModel.navigateTo(MainViewModel.Screen.OverlayConfig) }
                    )
                    is MainViewModel.Screen.OverlayConfig -> OverlayConfigScreen(
                        onNavigateBack = { viewModel.navigateTo(MainViewModel.Screen.Streaming) }
                    )
                }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Button(
                                onClick = {
                                    viewModel.grantPermissions()
                                },
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 64.dp)
                            ) {
                                Text("Grant Permissions")
                            }
                        }
                    }
                }
            }
        }
    }
}