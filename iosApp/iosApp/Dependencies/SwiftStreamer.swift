import Foundation
import ComposeApp

class SwiftStreamer: Streamer {
    var isReady: Bool = false
    var isStreaming: Bool = false

    public func prepare(endpoint: String) async throws {
        print("Preparing for: \(endpoint)")
        self.isReady = true
    }

    public func startStreaming() async throws {
        print("Starting stream...")
        self.isStreaming = true
    }

    public func stopStreaming() async throws {
        print("Stopping stream...")
        self.isStreaming = false
    }

    public func setStreamEndpoint(uriString: String) {
        print("Endpoint set to: \(uriString)")
    }

    public func setOverlayFromBytes(imageBytes: KotlinByteArray, overlayType: OverlayType) {
        print("Setting overlay of type: \(overlayType)")
    }
}