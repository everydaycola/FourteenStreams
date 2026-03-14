import Foundation
import ComposeApp

class SwiftLibDependencyFactoryImpl: NSObject, SwiftLibDependencyFactory {
    func provideStreamEncoder(audioAnalyzer: AudioAnalyzer, notificationManager: NotificationManager) -> Streamer {
        return SwiftStreamer(audioAnalyzer: audioAnalyzer, notificationManager:notificationManager)
    }
}
