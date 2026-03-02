import Foundation
import ComposeApp
import RootEncoder

class SwiftStreamer:NSObject,Streamer, ConnectChecker {
    private var rtmpStream: RtmpStream?
    private var endpoint: String = ""

    var isReady: Bool = false
    var isStreaming: Bool = false

    //Connect Checker
    func onConnectionSuccess() {
        isStreaming = true
        print("RTMP Connection Successful")
    }

    func onConnectionFailed(reason: String) {
        isStreaming = false
        print("RTMP Connection Failed: \(reason)")
    }

    func onDisconnect() {
        isStreaming = false
        print("RTMP Disconnected")
    }

    func onAuthError() {
        print("RTMP Auth Error")
    }

    func onAuthSuccess() {
        print("RTMP Auth Success")
    }
    //Streamer functions
    public func prepare(endpoint: String) async throws {
        self.endpoint = endpoint
        let stream = RtmpStream(connectChecker: self)
        self.rtmpStream = stream
        let client = stream.getStreamClient()
        client.setRetries(reTries: 5)
        client.setLogs(enabled: true)
        isReady = true
        print("SwiftStreamer: prepared for \(endpoint)")
    }

    public func startStreaming() async throws {
        stream.startStream(endpoint:endpoint)
        print("SwiftStreamer: streaming started")
    }

    public func stopStreaming() async throws {
        rtmpStream?.stopStream()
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