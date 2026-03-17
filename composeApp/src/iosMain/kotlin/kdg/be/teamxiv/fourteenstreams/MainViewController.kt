package kdg.be.teamxiv.fourteenstreams

import androidx.compose.ui.window.ComposeUIViewController
import kdg.be.teamxiv.fourteenstreams.data.di.initKoin

fun MainViewController() = ComposeUIViewController(
    configure ={
        initKoin()
    }
) {
    App()
}