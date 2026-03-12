import Foundation
import ComposeApp

class SwiftLibDependencyFactoryImpl: SwiftLibDependencyFactory {
    func provideStreamEncoder() -> any Streamer {
        return SwiftStreamer()
    }
}