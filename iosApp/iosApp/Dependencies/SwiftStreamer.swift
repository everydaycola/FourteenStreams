import Foundation
import ComposeApp
import RootEncoder

import Foundation
import ComposeApp
import RootEncoder
import UIKit

class SwiftStreamer: NSObject, Streamer, ConnectChecker {
    private var rtmpCamera: RtmpCamera?
    private var endpoint: String = ""

    var isReady: Bool = false
    var isStreaming: Bool = false
    private var previewView: UIView?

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

    func onNewBitrate(bitrate: UInt64) {
        print("New bitrate")
    }

    func onAuthError() { print("RTMP Auth Error") }
    func onAuthSuccess() { print("RTMP Auth Success") }

    public func prepare(endpoint: String) async throws {
        self.endpoint = endpoint
        self.rtmpCamera = RtmpCamera(connectChecker: self)

        if let view = self.previewView {
            rtmpCamera?.startPreview(view: view)
        }

        let client = rtmpCamera?.getStreamClient()
        client?.setRetries(reTries: 5)
        client?.setLogs(enabled: true)
        let videoReady = rtmpCamera?.prepareVideo() ?? false
        let audioReady = rtmpCamera?.prepareAudio() ?? false
        isReady = videoReady && audioReady
        print("SwiftStreamer: prepared hardware. Ready: \(isReady)")
    }

    public func startStreaming() async throws {
        guard isReady else {
            print("SwiftStreamer: Cannot start, hardware not prepared")
            return
        }
        rtmpCamera?.startStream(endpoint: endpoint)
        print("SwiftStreamer: streaming started to \(endpoint)")
    }

    public func stopStreaming() async throws {
        rtmpCamera?.stopStream()
        isStreaming = false
        print("SwiftStreamer: streaming stopped")
    }

    public func setStreamEndpoint(uriString: String) {
        self.endpoint = uriString
    }

    public func setOverlayFromBytes(imageBytes: KotlinByteArray, overlayType: OverlayType) {
        print("Setting overlay of type: \(overlayType)")
    }
    public func attachPreviewView(view: Any) {
        guard let uiView = view as? UIView else { return }
        self.previewContainer = uiView
        self.rtmpCamera = RtmpCamera(view: uiView, connectChecker: self)

        setupClient()
    }
}