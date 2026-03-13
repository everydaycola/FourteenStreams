package kdg.be.teamxiv.fourteenstreams.helper

import kdg.be.teamxiv.fourteenstreams.manager.AudioAnalyzer
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

object KoinHelper : KoinComponent {
    fun getAudioAnalyzer(): AudioAnalyzer = get()
}