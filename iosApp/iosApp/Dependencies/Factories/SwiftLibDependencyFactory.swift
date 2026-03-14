import Foundation
import ComposeApp

class SwiftLibDependencyFactoryImpl: NSObject, SwiftLibDependencyFactory {
    func provideStreamEncoder(audioAnalyzer: AudioAnalyzer,repository:SettingsRepository, notificationManager: NotificationManager) -> Streamer {
        return SwiftStreamer(audioAnalyzer: audioAnalyzer,repository: repository, notificationManager:notificationManager)
    }
}
