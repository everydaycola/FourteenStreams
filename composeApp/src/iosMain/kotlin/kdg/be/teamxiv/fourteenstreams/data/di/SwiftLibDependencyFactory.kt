package kdg.be.teamxiv.fourteenstreams.data.di

import kdg.be.teamxiv.fourteenstreams.data.dataStore.SettingsRepository
import kdg.be.teamxiv.fourteenstreams.manager.AudioAnalyzer
import kdg.be.teamxiv.fourteenstreams.manager.NotificationManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamDeviceManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamOverlayManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamStatManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.Streamer
import kdg.be.teamxiv.fourteenstreams.manager.streamer.SwiftStreamerContext
import kdg.be.teamxiv.fourteenstreams.utils.iosHelpers.SwiftImplementation

@SwiftImplementation
interface SwiftLibDependencyFactory{
    fun provideStreamEncoder(streamerContext: SwiftStreamerContext,
                             audioAnalyzer: AudioAnalyzer,
                             repository:SettingsRepository,
                             notificationManager: NotificationManager,
                             overlayManager: StreamOverlayManager
    ): Streamer
    fun provideStreamStatManager(streamerContext: SwiftStreamerContext): StreamStatManager
    fun provideStreamDeviceManager(streamerContext: SwiftStreamerContext, notificationManager: NotificationManager): StreamDeviceManager
    fun provideOverlayManager(streamerContext: SwiftStreamerContext): StreamOverlayManager

}
@SwiftImplementation
object SwiftDependencyProvider {
    lateinit var factory: SwiftLibDependencyFactory
}