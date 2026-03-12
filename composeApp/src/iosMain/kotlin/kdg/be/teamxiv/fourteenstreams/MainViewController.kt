package kdg.be.teamxiv.fourteenstreams

import androidx.compose.ui.window.ComposeUIViewController
import kdg.be.teamxiv.fourteenstreams.di.initKoin
import kdg.be.teamxiv.fourteenstreams.manager.NotificationManager
import org.koin.compose.koinInject

fun MainViewController() = ComposeUIViewController(
    configure ={
        initKoin()
    }
) {
    val notificationManager = koinInject<NotificationManager>()
    notificationManager.sendNotification("Ietsken")
    App()
}