import Foundation
import ComposeApp
import RootEncoder
import UIKit

class SwiftStreamer: NSObject, Streamer, ConnectChecker {
    private var rtmpCamera: RtmpCamera?
    private var endpoint: String = ""
    private var previewView: MetalView?

    private let _isReady: SkieSwiftMutableStateFlow<KotlinBoolean> = FlowHelper.shared.createMutableBoolFlow(initialValue: false) as! SkieSwiftMutableStateFlow<KotlinBoolean>
    private let _isStreaming: SkieSwiftMutableStateFlow<KotlinBoolean> = FlowHelper.shared.createMutableBoolFlow(initialValue: false) as! SkieSwiftMutableStateFlow<KotlinBoolean>

    var isReady: SkieSwiftStateFlow<KotlinBoolean> { SkieSwiftStateFlow(_isReady) }
    var isStreaming: SkieSwiftStateFlow<KotlinBoolean> { SkieSwiftStateFlow(_isStreaming) }

    func onConnectionSuccess() {
        _isStreaming.value = KotlinBoolean(bool: true)
    }

    func onConnectionFailed(reason: String) {
        _isStreaming.value = KotlinBoolean(bool: false)
    }

    func onDisconnect() {
        _isStreaming.value = KotlinBoolean(bool: false)
    }

    func onNewBitrate(bitrate: UInt64) {}
    func onAuthError() {}
    func onAuthSuccess() {}


    func prepare(endpoint: String) async throws {
        self.endpoint = endpoint
        #if targetEnvironment(simulator)
        _isReady.value = KotlinBoolean(bool: false)
        return
        #endif

        if self.rtmpCamera == nil {
            self.rtmpCamera = RtmpCamera(connectChecker: self)
        }

        let videoReady = rtmpCamera?.prepareVideo() ?? false
        let audioReady = rtmpCamera?.prepareAudio() ?? false
        _isReady.value = KotlinBoolean(bool: videoReady && audioReady)
    }

    func startStreaming() async throws {
        guard _isReady.value.boolValue else { return }
        rtmpCamera?.startStream(endpoint: endpoint)
    }

    func stopStreaming() async throws {
        rtmpCamera?.stopStream()
        _isStreaming.value = KotlinBoolean(bool: false)
    }

    func __prepare(endpoint: String, completionHandler: @escaping @Sendable ((any Error)?) -> Void) {
        Task { do { try await prepare(endpoint: endpoint); completionHandler(nil) } catch { completionHandler(error) } }
    }
    func __startStreaming(completionHandler: @escaping @Sendable ((any Error)?) -> Void) {
        Task { do { try await startStreaming(); completionHandler(nil) } catch { completionHandler(error) } }
    }
    func __stopStreaming(completionHandler: @escaping @Sendable ((any Error)?) -> Void) {
        Task { do { try await stopStreaming(); completionHandler(nil) } catch { completionHandler(error) } }
    }

    func setStreamEndpoint(uriString: String) { self.endpoint = uriString }
    func setOverlayFromBytes(imageBytes: KotlinByteArray, overlayType: OverlayType) {}

    func providePreviewView() -> Any {
        if let existingView = self.previewView { return existingView }
        let metalView = MetalView(frame: .zero)
        self.previewView = metalView
        if self.rtmpCamera == nil { self.rtmpCamera = RtmpCamera(view: metalView, connectChecker: self) }
        self.rtmpCamera?.startPreview()
        return metalView
    }
}