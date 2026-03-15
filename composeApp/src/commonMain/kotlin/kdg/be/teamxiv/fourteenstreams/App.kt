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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.icerock.moko.permissions.compose.BindEffect
import kdg.be.teamxiv.fourteenstreams.manager.NotificationManager
import kdg.be.teamxiv.fourteenstreams.ui.components.notification.ToastNotification
import kdg.be.teamxiv.fourteenstreams.ui.screens.OverlayConfigScreen
import kdg.be.teamxiv.fourteenstreams.ui.screens.SettingScreen
import kdg.be.teamxiv.fourteenstreams.ui.screens.StreamingScreen
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

enum class Screen() {
    Settings,
    OverlayConfig
}

@Composable
@Preview
fun App(
    navController: NavHostController = rememberNavController()
) {
    val viewModel: MainViewModel = koinViewModel()
    val notificationManager = koinInject<NotificationManager>()
    val toastMessage by notificationManager.message.collectAsState()
    BindEffect(viewModel.controller)
    val isCameraGranted by viewModel.isCameraGranted.collectAsState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    MaterialTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isCameraGranted) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = if (currentRoute == Screen.Settings.name) 0f else 1f
                        }
                ) {
                    StreamingScreen(
                        onNavigateToConfig = { navController.navigate(Screen.OverlayConfig.name) },
                        toSettings = { navController.navigate(Screen.Settings.name) }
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

            NavHost(
                navController = navController,
                startDestination = "none",
                modifier = Modifier.fillMaxSize()
            ) {
                composable(route = "none") {
                    // Transparent placeholder
                }
                composable(route = Screen.Settings.name) {
                    SettingScreen(onBackClick = { navController.popBackStack() })
                }
                composable(route = Screen.OverlayConfig.name) {
                    OverlayConfigScreen(onNavigateBack = { navController.popBackStack() })
                }
            }

            toastMessage?.let { message ->
                ToastNotification(message = message)
            }
        }
    }
}