import Foundation
import ComposeApp
import RootEncoder
import UIKit

class SwiftStreamer: NSObject, Streamer, ConnectChecker {
    private var rtmpCamera: RtmpCamera?
    private var endpoint: String = ""
    private var previewView: MetalView?

    var isReady: Bool = false
    var isStreaming: Bool = false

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

        #if targetEnvironment(simulator)
        print("SwiftStreamer: Simulator detected. Skipping.")
        self.isReady = false
        return
        #endif
        await MainActor.run {
            if self.rtmpCamera == nil {
                if let view = self.previewView {
                    self.rtmpCamera = RtmpCamera(view: view, connectChecker: self)
                } else {
                    self.rtmpCamera = RtmpCamera(connectChecker: self)
                }
            }

            let client = rtmpCamera?.getStreamClient()
            client?.setRetries(reTries: 5)
            client?.setLogs(enabled: true)

            let videoReady = rtmpCamera?.prepareVideo() ?? false
            let audioReady = rtmpCamera?.prepareAudio() ?? false

            self.isReady = videoReady && audioReady
            print("SwiftStreamer: Ready: \(isReady). Preview should be active.")
        }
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

    public func providePreviewView() -> Any {
        if let existingView = self.previewView {
            return existingView
        }
        let metalView = MetalView(frame: .zero)
        self.previewView = metalView
        if self.rtmpCamera == nil {
            self.rtmpCamera = RtmpCamera(view: metalView, connectChecker: self)
        }
        print("SwiftStreamer: MetalView created via providePreviewView")
        return metalView
    }
}