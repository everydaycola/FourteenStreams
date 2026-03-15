import Foundation
import ComposeApp

class SwiftLibDependencyFactoryImpl: NSObject, SwiftLibDependencyFactory {
    func provideStreamEncoder(streamerContext: SwiftStreamerContext,audioAnalyzer: AudioAnalyzer,repository:SettingsRepository, notificationManager: NotificationManager) -> Streamer {
        return SwiftStreamer(streamerContext: streamerContext, audioAnalyzer: audioAnalyzer,repository: repository, notificationManager:notificationManager)
    }
}
