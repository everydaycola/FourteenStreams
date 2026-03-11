import Foundation
import ComposeApp
import RootEncoder
import UIKit
import MetalKit

class SwiftStreamer: NSObject, Streamer, ConnectChecker {
    private var rtmpCamera: RtmpCamera?
    private var endpoint: String = ""
    private var previewView: MetalView?

    var isReady: SkieSwiftMutableStateFlow<KotlinBoolean> =
        FlowHelper.shared.createMutableBoolFlow(initialValue: false) as! SkieSwiftMutableStateFlow<KotlinBoolean>
    
    var isStreaming: SkieSwiftMutableStateFlow<KotlinBoolean> =
        FlowHelper.shared.createMutableBoolFlow(initialValue: false) as! SkieSwiftMutableStateFlow<KotlinBoolean>
    func onConnectionSuccess() {
        DispatchQueue.main.async {
            self.isStreaming.value = KotlinBoolean(bool: true)
        }
    }

    func onConnectionFailed(reason: String) {
        DispatchQueue.main.async {
            self.isStreaming.value = KotlinBoolean(bool: false)
            print("Stream connection failed: \(reason)")
        }
    }

    func onDisconnect() {
        DispatchQueue.main.async {
            self.isStreaming.value = KotlinBoolean(bool: false)
        }
    }

    func onNewBitrate(bitrate: UInt64) {}
    func onAuthError() {}
    func onAuthSuccess() {}

    func prepare(endpoint: String) async throws {
        self.endpoint = endpoint
        
        #if targetEnvironment(simulator)
        print("Streaming is not supported on Simulator.")
        isReady.value = KotlinBoolean(bool: false)
        return
        #endif
        await MainActor.run {
            if self.rtmpCamera == nil {
                if let existingView = self.previewView {
                    self.rtmpCamera = RtmpCamera(view: existingView, connectChecker: self)
                } else {
                    self.rtmpCamera = RtmpCamera(connectChecker: self)
                }
            }

            let videoReady = rtmpCamera?.prepareVideo() ?? false
            let audioReady = rtmpCamera?.prepareAudio() ?? false
            
            isReady.value = KotlinBoolean(bool: videoReady && audioReady)
        }
    }

    func startStreaming() async throws {
        guard !endpoint.isEmpty else {
            print("Crash avoided: Endpoint URL is empty.")
            return
        }

        guard isReady.value.boolValue else {
            print("Streamer not ready. Call prepare() first.")
            return
        }

        await MainActor.run {
            print("Starting stream to: \(endpoint)")
            rtmpCamera?.startStream(endpoint: endpoint)
        }
    }

    func stopStreaming() async throws {
        await MainActor.run {
            rtmpCamera?.stopStream()
            isStreaming.value = KotlinBoolean(bool: false)
        }
    }

    func setStreamEndpoint(uriString: String) {
        self.endpoint = uriString
    }

    func setOverlayFromBytes(imageBytes: KotlinByteArray, overlayType: OverlayType) {
        //implement this
    }

    func providePreviewView() -> Any {
        if let existingView = self.previewView { return existingView }
        
        let metalView = MetalView(frame: .zero)
        self.previewView = metalView
        
        if self.rtmpCamera == nil {
            self.rtmpCamera = RtmpCamera(view: metalView, connectChecker: self)
        }
        
        self.rtmpCamera?.startPreview()
        return metalView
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
}
