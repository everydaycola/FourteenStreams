package kdg.be.teamxiv.fourteenstreams.data.di

import kdg.be.teamxiv.fourteenstreams.data.dataStore.SettingsRepository
import kdg.be.teamxiv.fourteenstreams.manager.AudioAnalyzer
import kdg.be.teamxiv.fourteenstreams.manager.NotificationManager
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kdg.be.teamxiv.fourteenstreams.utils.iosHelpers.SwiftImplementation

@SwiftImplementation
interface SwiftLibDependencyFactory{
    fun provideStreamEncoder(audioAnalyzer: AudioAnalyzer,repository:SettingsRepository, notificationManager: NotificationManager): Streamer
}
@SwiftImplementation
object SwiftDependencyProvider {
    lateinit var factory: SwiftLibDependencyFactory
}