import Foundation
import ComposeApp
import RootEncoder
import UIKit
import MetalKit
import AVFoundation

class SwiftStreamer: NSObject, Streamer, ConnectChecker, CameraBaseCallback {
    private var rtmpCamera: RtmpCamera?
    private var endpoint: String = ""
    private var previewView: MetalView?
    private var startTime: Date?
    var streamingProtocol: ComposeApp.StreamingProtocol = StreamingProtocol.rtmp
    private var audioAnalyzer: AudioAnalyzer

    // RMS helper constants
    private let sampleMax: Float = 32768.0

    init(audioAnalyzer: AudioAnalyzer) {
        self.audioAnalyzer = audioAnalyzer
        super.init()
    }

    var isReady: SkieSwiftMutableStateFlow<KotlinBoolean> =
    FlowHelper.shared.createMutableBoolFlow(initialValue: false) as! SkieSwiftMutableStateFlow<KotlinBoolean>

    var isStreaming: SkieSwiftMutableStateFlow<KotlinBoolean> =
    FlowHelper.shared.createMutableBoolFlow(initialValue: false) as! SkieSwiftMutableStateFlow<KotlinBoolean>

    var bitrate: Int64 = 0

    // MARK: - ConnectChecker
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

    func onAuthError() {}
    func onAuthSuccess() {}

    // MARK: - CameraBaseCallback (Audio Monitoring)
    func getAudioData(data: Data) {
        let (leftRMS, rightRMS) = calculateStereoRMS(from: data)
        self.audioAnalyzer.analyzePcmData(leftRms: leftRMS, rightRms: rightRMS)
    }

    private func calculateStereoRMS(from data: Data) -> (Float, Float) {
        data.withUnsafeBytes { (ptr: UnsafeRawBufferPointer) -> (Float, Float) in
            let samples = ptr.bindMemory(to: Int16.self)
            if samples.isEmpty { return (0, 0) }
            var sumL: Float = 0
            var sumR: Float = 0
            var count: Int = 0
            for i in stride(from: 0, to: samples.count - 1, by: 2) {
                let l = Float(samples[i]) / sampleMax
                let r = Float(samples[i+1]) / sampleMax
                sumL += l * l
                sumR += r * r
                count += 1
            }
            let rmsL = count > 0 ? sqrt(sumL / Float(count)) : 0
            let rmsR = count > 0 ? sqrt(sumR / Float(count)) : 0
            return (rmsL, rmsR)
        }
    }
    func getVideoData(pixelBuffer: CVPixelBuffer) {}
    func onSpsPps(sps: Data, pps: Data) {}
    func getH264Data(frame: H264Frame) {}
    func getAacData(frame: AACFrame) {}

    // MARK: - Streamer Implementation
    func setVideoDevice(deviceId: String) {
        // Handled via rtmpCamera?.switchCamera()
    }

    func setAudioDevice(deviceId: String) {
        // Managed via AVAudioSession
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

            self.rtmpCamera?.delegate = self
            let videoReady = rtmpCamera?.prepareVideo(width: 1280, height: 720, fps: 30, bitrate: 2000 * 1024) ?? false
            let audioReady = rtmpCamera?.prepareAudio(bitrate: 128 * 1000, sampleRate: 44100, isStereo: true) ?? false

            isReady.value = KotlinBoolean(bool: videoReady && audioReady)
        }
    }

    func startStreaming() async throws {
        guard !endpoint.isEmpty else { return }
        guard isReady.value.boolValue else { return }

        await MainActor.run {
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

    func providePreviewView() -> Any {
        if let existingView = self.previewView {
            return existingView
        }

        let metalView = MetalView(frame: .zero)
        metalView.transform = CGAffineTransform(rotationAngle: 0)
        self.previewView = metalView

        if self.rtmpCamera == nil {
            self.rtmpCamera = RtmpCamera(view: metalView, connectChecker: self)
            self.rtmpCamera?.delegate = self
        }

        self.rtmpCamera?.startPreview(width: 1280, height: 720)
        return metalView
    }

    func stopPreview() {
        rtmpCamera?.stopPreview()
        self.previewView = nil
    }

    func getStreamUptime() -> Int64 {
        guard let start = startTime else { return 0 }
        return Int64(Date().timeIntervalSince(start) * 1000)
    }

    func switchCamera() {
        rtmpCamera?.switchCamera()
    }

    // MARK: - Overlay Stubs (To be implemented with Metal Interface)
    func setOverlayFromBytes(imageBytes: KotlinByteArray, overlayType: OverlayType) {}
    func addOverlayFromBytes(imageBytes: KotlinByteArray, overlayType: ComposeApp.OverlayType, overlayPosition: ComposeApp.OverlayPosition, name: String) {}
    func clearOverlays() {}
    func getAppliedOverlays() -> [OverlayLayer] { return [] }
    func reapplyOverlays() {}
    func getDroppedAudioFrames() -> Int64 { return 0 }
    func getDroppedVideoFrames() -> Int64 { return 0 }

    // MARK: - SKIE GENERATED Bridge Methods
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