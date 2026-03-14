package kdg.be.teamxiv.fourteenstreams.di

import kdg.be.teamxiv.fourteenstreams.dataStore.SettingsRepository
import kdg.be.teamxiv.fourteenstreams.manager.AudioAnalyzer
import kdg.be.teamxiv.fourteenstreams.manager.NotificationManager
import kdg.be.teamxiv.fourteenstreams.manager.Streamer

interface SwiftLibDependencyFactory{
    fun provideStreamEncoder(audioAnalyzer: AudioAnalyzer,repository:SettingsRepository, notificationManager: NotificationManager): Streamer
}

object SwiftDependencyProvider {
    lateinit var factory: SwiftLibDependencyFactory
}