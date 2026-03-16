import Foundation
import ComposeApp

class SwiftLibDependencyFactoryImpl: NSObject, SwiftLibDependencyFactory {
    func provideOverlayManager(streamerContext: SwiftStreamerContext) -> any StreamOverlayManager {
        return SwiftStreamOverlayManager(streamerContext: streamerContext)
    }
    
    func provideStreamDeviceManager(streamerContext: SwiftStreamerContext,notificationManager: NotificationManager) -> any StreamDeviceManager {
        return SwiftStreamDeviceManager(streamerContext: streamerContext, notificationManager: notificationManager)
    }
    
    func provideStreamStatManager(streamerContext: SwiftStreamerContext) -> any StreamStatManager {
        return SwiftStreamStatManager(streamerContext: streamerContext)
    }
    
    func provideStreamEncoder(streamerContext: SwiftStreamerContext,audioAnalyzer: AudioAnalyzer,repository:SettingsRepository, notificationManager: NotificationManager, overlayManager: StreamOverlayManager) -> Streamer {
        return SwiftStreamer(streamerContext: streamerContext, audioAnalyzer: audioAnalyzer,repository: repository, notificationManager:notificationManager, overlayManager: overlayManager)
    }
}
