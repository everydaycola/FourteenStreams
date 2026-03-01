import Foundation
import ComposeApp
import RootEncoder

class SwiftStreamer: Streamer {
    var isReady: Bool = false
    var isStreaming: Bool = false

    private var encoder: RootEncoder?
    private var endpoint : String = "rtmp://127.0.0.1"

    public func prepare(endpoint: String) async throws {
        self.endpoint = endpoint
        encoder = RootEncoder()
        encoder?.setupVideo(width: 1280, height: 720, bitrate: 2_000_000, fps: 30)
        encoder?.setupAudio(sampleRate: 44100, isStereo: true, bitrate: 128_000)

        isReady = true
        print("SwiftStreamer: prepared for \(endpoint)")
    }

    public func startStreaming() async throws {
        guard let encoder = encoder else { return }
        try encoder.startStreaming(to: endpoint)
        isStreaming = true
        print("SwiftStreamer: streaming started")
    }

    public func stopStreaming() async throws {
        encoder?.stopStreaming()
        isStreaming = false
        print("SwiftStreamer: streaming stopped")
    }

    public func setStreamEndpoint(uriString: String) {
        self.endpoint = uriString
    }

    public func setOverlayFromBytes(imageBytes: KotlinByteArray, overlayType: OverlayType) {
        print("Setting overlay of type: \(overlayType)")
    }
}