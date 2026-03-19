import Foundation
import ComposeApp

/**
 * Native Swift implementation of the `SwiftLibDependencyFactory` interface defined in Kotlin.
 * This factory is responsible for instantiating Swift-based implementations of streaming managers
 * and providing them to the Kotlin Multiplatform layer via Koin.
 */
class SwiftLibDependencyFactoryImpl: NSObject, SwiftLibDependencyFactory {

    /**
     * Provides a native Swift implementation of the `StreamOverlayManager`.
     */
    func provideOverlayManager(streamerContext: SwiftStreamerContext) -> any StreamOverlayManager {
        return SwiftStreamOverlayManager(streamerContext: streamerContext)
    }
    
    /**
     * Provides a native Swift implementation of the `StreamDeviceManager`.
     */
    func provideStreamDeviceManager(streamerContext: SwiftStreamerContext, notificationManager: NotificationManager) -> any StreamDeviceManager {
        return SwiftStreamDeviceManager(streamerContext: streamerContext, notificationManager: notificationManager)
    }
    
    /**
     * Provides a native Swift implementation of the `StreamStatManager`.
     */
    func provideStreamStatManager(streamerContext: SwiftStreamerContext) -> any StreamStatManager {
        return SwiftStreamStatManager(streamerContext: streamerContext)
    }
    /**
     * Provides the main `Streamer` (encoder) implementation written in Swift.
     */
    func provideStreamEncoder(streamerContext: SwiftStreamerContext, audioAnalyzer: AudioAnalyzer, repository: SettingsRepository, notificationManager: NotificationManager, overlayManager: StreamOverlayManager) -> Streamer {
        return SwiftStreamer(streamerContext: streamerContext, audioAnalyzer: audioAnalyzer, repository: repository, notificationManager: notificationManager, overlayManager: overlayManager)
    }
}
