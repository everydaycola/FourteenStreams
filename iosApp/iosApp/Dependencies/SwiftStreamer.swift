import Foundation
import ComposeApp
import RootEncoder
import UIKit
import MetalKit

class SwiftStreamer: NSObject, Streamer, ConnectChecker {
    private var rtmpCamera: RtmpCamera?
    private var endpoint: String = ""
    private var previewView: MetalView?
    private var startTime: Date?
    var streamingProtocol: ComposeApp.StreamingProtocol = StreamingProtocol.rtmp

    var isReady: SkieSwiftMutableStateFlow<KotlinBoolean> =
    FlowHelper.shared.createMutableBoolFlow(initialValue: false) as! SkieSwiftMutableStateFlow<KotlinBoolean>

    var isStreaming: SkieSwiftMutableStateFlow<KotlinBoolean> =
    FlowHelper.shared.createMutableBoolFlow(initialValue: false) as! SkieSwiftMutableStateFlow<KotlinBoolean>

    var bitrate: Int64 = 0

    deinit {
        NotificationCenter.default.removeObserver(self)
    }

    func onConnectionSuccess() {
        DispatchQueue.main.async {
            self.isStreaming.value = KotlinBoolean(bool: true)
            self.startTime = Date()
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
            self.startTime = nil
        }
    }

    func onNewBitrate(bitrate: UInt64) {
        self.bitrate = Int64(bitrate)
    }

    func onAuthError() {
    }

    func onAuthSuccess() {
    }

    func setVideoDevice(deviceId: String) {
        // RootEncoder usually handles this via rtmpCamera.switchCamera()
        // or selecting a specific AVCaptureDevice
    }

    func setAudioDevice(deviceId: String) {
        // iOS manages audio routing mostly via AVAudioSession
    }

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

    func stopPreview() {
        //implement this
    }

    func setOverlayFromBytes(imageBytes: KotlinByteArray, overlayType: OverlayType) {
        //implement this
    }

    func providePreviewView() -> Any {
        if let existingView = self.previewView {
            return existingView
        }

        let metalView = MetalView(frame: .zero)
        self.previewView = metalView

        if self.rtmpCamera == nil {
            self.rtmpCamera = RtmpCamera(view: metalView, connectChecker: self)
        }

        NotificationCenter.default.addObserver(
            self,
            selector: #selector(handleOrientationChange),
            name: UIDevice.orientationDidChangeNotification,
            object: nil
        )

        self.rtmpCamera?.startPreview()
        updateCameraOrientation()
        return metalView
    }

    func getDroppedAudioFrames() -> Int64 {
        return 0
    }

    func getDroppedVideoFrames() -> Int64 {
        return 0
    }

    func getStreamUptime() -> Int64 {
        guard let start = startTime else {
            return 0
        }
        return Int64(Date().timeIntervalSince(start) * 1000)
    }

    private func updateCameraOrientation() {
        let orientation = UIDevice.current.orientation
        guard orientation.isPortrait || orientation.isLandscape else { return }

        switch orientation {
        case .landscapeLeft:
            rtmpCamera?.setOrientation(.landscapeRight)
        case .landscapeRight:
            rtmpCamera?.setOrientation(.landscapeLeft)
        case .portrait:
            rtmpCamera?.setOrientation(.portrait)
        case .portraitUpsideDown:
            rtmpCamera?.setOrientation(.portraitUpsideDown)
        default:
            break
        }
    }

    //SKIE GENERATED
    func __prepare(endpoint: String, completionHandler: @escaping @Sendable ((any Error)?) -> Void) {
        Task {
            do {
                try await prepare(endpoint: endpoint); completionHandler(nil)
            } catch {
                completionHandler(error)
            }
        }
    }

    func __startStreaming(completionHandler: @escaping @Sendable ((any Error)?) -> Void) {
        Task {
            do {
                try await startStreaming(); completionHandler(nil)
            } catch {
                completionHandler(error)
            }
        }
    }

    func __stopStreaming(completionHandler: @escaping @Sendable ((any Error)?) -> Void) {
        Task {
            do {
                try await stopStreaming(); completionHandler(nil)
            } catch {
                completionHandler(error)
            }
        }
    }
}
