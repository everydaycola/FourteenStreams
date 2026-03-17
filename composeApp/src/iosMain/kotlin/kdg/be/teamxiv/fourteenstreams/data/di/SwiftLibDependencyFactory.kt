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

/**
 * An interface that defines a factory for creating native Swift implementations of streaming-related managers.
 * This factory is implemented on the iOS side (Swift) and used by Kotlin to obtain instances of
 * platform-specific components.
 */
@SwiftImplementation
interface SwiftLibDependencyFactory {
    /**
     * Provides the main [Streamer] implementation, which handles the actual encoding and transmission.
     */
    fun provideStreamEncoder(
        streamerContext: SwiftStreamerContext,
        audioAnalyzer: AudioAnalyzer,
        repository: SettingsRepository,
        notificationManager: NotificationManager,
        overlayManager: StreamOverlayManager
    ): Streamer

    /**
     * Provides a [StreamStatManager] implementation for tracking stream performance on iOS.
     */
    fun provideStreamStatManager(streamerContext: SwiftStreamerContext): StreamStatManager

    /**
     * Provides a [StreamDeviceManager] implementation for managing iOS-specific hardware (Camera, Mic).
     */
    fun provideStreamDeviceManager(
        streamerContext: SwiftStreamerContext,
        notificationManager: NotificationManager
    ): StreamDeviceManager

    /**
     * Provides a [StreamOverlayManager] implementation for handling visual overlays on the iOS stream.
     */
    fun provideOverlayManager(streamerContext: SwiftStreamerContext): StreamOverlayManager
}

/**
 * A provider object that holds the [SwiftLibDependencyFactory] instance.
 * The [factory] must be initialized from the iOS side during application startup.
 */
@SwiftImplementation
object SwiftDependencyProvider {
    /**
     * The factory instance used to bridge Kotlin requirements with Swift implementations.
     */
    lateinit var factory: SwiftLibDependencyFactory
}