import Foundation
import ComposeApp

class SwiftLibDependencyFactoryImpl: NSObject, SwiftLibDependencyFactory {
    func provideStreamEncoder(audioAnalyzer: AudioAnalyzer) -> Streamer {
        return SwiftStreamer(audioAnalyzer: audioAnalyzer)
    }
}
