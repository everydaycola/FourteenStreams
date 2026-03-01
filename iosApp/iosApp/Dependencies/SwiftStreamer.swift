import Foundation
import ComposeApp

class SwiftStreamer: Streamer {
    var isReady: Bool = false
    var isStreaming: Bool = false

    func prepare(endpoint: String) async throws {
        print("Preparing for: \(endpoint)")
        self.isReady = true
    }

    func startStreaming() async throws {
        print("Starting stream...")
        self.isStreaming = true
    }

    func stopStreaming() async throws {
        print("Stopping stream...")
        self.isStreaming = false
    }

    func setStreamEndpoint(uriString: String) {
        print("Endpoint set to: \(uriString)")
    }

    func setOverlayFromBytes(imageBytes: Data, overlayType: OverlayType) {
        print("Setting overlay of type: \(overlayType)")
    }
}