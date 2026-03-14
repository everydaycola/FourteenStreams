import Foundation
import ComposeApp
import RootEncoder
import UIKit
import MetalKit
import AVFoundation

class SwiftStreamer: NSObject, Streamer, ConnectChecker {
    private var rtmpCamera: RtmpCamera?
    private var endpoint: String = ""
    private var previewView: MetalView?
    private var startTime: Date?
    var streamingProtocol: ComposeApp.StreamingProtocol = StreamingProtocol.rtmp
    private var audioAnalyzer: AudioAnalyzer
    private var repository: SettingsRepository
    private var notificationManager: NotificationManager
    private let audioEngine = AVAudioEngine()
    private var isAnalysisActive = false

    // SKIE / Project State Flows
    var isReady: SkieSwiftMutableStateFlow<KotlinBoolean> =
        FlowHelper.shared.createMutableBoolFlow(initialValue: false) as! SkieSwiftMutableStateFlow<KotlinBoolean>

    var isStreaming: SkieSwiftMutableStateFlow<KotlinBoolean> =
        FlowHelper.shared.createMutableBoolFlow(initialValue: false) as! SkieSwiftMutableStateFlow<KotlinBoolean>

    var bitrate: Int64 = 0

    init(audioAnalyzer: AudioAnalyzer, repository: SettingsRepository, notificationManager: NotificationManager) {
        self.audioAnalyzer = audioAnalyzer
        self.notificationManager = notificationManager
        self.repository = repository
        super.init()

        Task {
            for await protocolName in repository.selectedProtocol {
                let newProtocol = (protocolName == "SRT") ? StreamingProtocol.srt : StreamingProtocol.rtmp
                if self.streamingProtocol != newProtocol {
                    self.streamingProtocol = newProtocol
                    await self.handleHardwareRestart()
                }
            }
        }
        Task {
            for await newKey in repository.currentStreamKey {
                self.endpoint = newKey
                print("SwiftStreamer: Endpoint updated to: \(self.endpoint)")
            }
        }
    }
    private func handleHardwareRestart() async {
        let wasStreaming = isStreaming.value.boolValue
        let wasReady = isReady.value.boolValue
        if wasReady || wasStreaming {
            if wasStreaming {
                try? await stopStreaming()
            }
            
            await MainActor.run {
                self.rtmpCamera?.stopPreview()
                self.rtmpCamera = nil
            }
            
            try? await prepare(endpoint: self.endpoint)
            
            if wasStreaming {
                try? await startStreaming()
            }
        }
    }

    // MARK: - ConnectChecker Implementation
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
            
            Task {
                try? await self.notificationManager.sendNotification(message: "Streaming failed: \(reason)", durationMs: 5000)
            }
        }
    }

    func onDisconnect() {
        DispatchQueue.main.async {
            self.isStreaming.value = KotlinBoolean(bool: false)
            self.startTime = nil
            Task {
                try? await self.notificationManager.sendNotification(message: "Disconnected from server", durationMs: 5000)
            }
        }
    }

    func onNewBitrate(bitrate: UInt64) {
        self.bitrate = Int64(bitrate)
    }

    func onAuthError() {
        Task {
            try? await self.notificationManager.sendNotification(message: "Authentication failed. Check your credentials.", durationMs: 5000)
        }
    }
    
    func onAuthSuccess() {}

    // MARK: - Streamer Implementation
    func prepare(endpoint: String) async throws {
        self.endpoint = endpoint

        #if targetEnvironment(simulator)
        isReady.value = KotlinBoolean(bool: false)
        try? await self.notificationManager.sendNotification(message: "Camera not supported on simulator", durationMs: 4000)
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
            
            let videoReady = rtmpCamera?.prepareVideo(width: 1280, height: 720, fps: 30, bitrate: 2000 * 1024) ?? false
            let audioReady = rtmpCamera?.prepareAudio() ?? false

            isReady.value = KotlinBoolean(bool: videoReady && audioReady)
            
            if isReady.value.boolValue {
                self.rtmpCamera?.startPreview(width: 1280, height: 720)
                
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.2) {
                    self.startAudioAnalysis()
                }
            }
        }
    }

    func startStreaming() async throws {
        guard !endpoint.isEmpty && isReady.value.boolValue else {
            try? await self.notificationManager.sendNotification(message: "Streamer not ready. Check camera permissions.", durationMs: 5000)
            return
        }

        await MainActor.run {
            rtmpCamera?.startStream(endpoint: endpoint)
            self.startAudioAnalysis()
        }
    }

    func stopStreaming() async throws {
        await MainActor.run {
            rtmpCamera?.stopStream()
            isStreaming.value = KotlinBoolean(bool: false)
        }
    }

    // MARK: - Safe Audio Analysis (Monitoring)
    private func startAudioAnalysis() {
        guard !isAnalysisActive else { return }
        
        let session = AVAudioSession.sharedInstance()
        do {
            try session.setCategory(.playAndRecord,
                                    mode: .videoRecording,
                                    options: [.defaultToSpeaker, .mixWithOthers, .allowBluetooth])
            try session.setActive(true)
            
            let inputNode = audioEngine.inputNode
            let bus = 0
            let inputFormat = inputNode.inputFormat(forBus: bus)

            inputNode.removeTap(onBus: bus)
            inputNode.installTap(onBus: bus, bufferSize: 1024, format: inputFormat) { [weak self] (buffer, time) in
                self?.processBuffer(buffer: buffer)
            }

            audioEngine.prepare()
            
            if !audioEngine.isRunning {
                try audioEngine.start()
            }
            isAnalysisActive = true
        } catch {
            print("Audio Analysis Error: \(error.localizedDescription)")
        }
    }

    private func processBuffer(buffer: AVAudioPCMBuffer) {
        let frameLength = Int(buffer.frameLength)
        guard frameLength > 0, let floatData = buffer.floatChannelData else { return }

        let leftPtr = floatData[0]
        var leftSum: Float = 0
        for i in 0..<frameLength {
            leftSum += leftPtr[i] * leftPtr[i]
        }
        let leftRms = sqrt(leftSum / Float(frameLength))
        var rightRms = leftRms
        if buffer.format.channelCount > 1 {
            let rightPtr = floatData[1]
            var rightSum: Float = 0
            for i in 0..<frameLength {
                rightSum += rightPtr[i] * rightPtr[i]
            }
            rightRms = sqrt(rightSum / Float(frameLength))
        }

        DispatchQueue.main.async {
            self.audioAnalyzer.analyzePcmData(leftRms: leftRms, rightRms: rightRms)
        }
    }

    private func stopAudioAnalysis() {
        audioEngine.stop()
        audioEngine.inputNode.removeTap(onBus: 0)
        isAnalysisActive = false
    }

    // MARK: - UI & Control Methods
    func providePreviewView() -> Any {
        if let view = self.previewView {
            self.startAudioAnalysis()
            return view
        }

        let metalView = MetalView(frame: .zero)
        metalView.transform = CGAffineTransform(rotationAngle: .pi)
        self.previewView = metalView

        if self.rtmpCamera == nil {
            self.rtmpCamera = RtmpCamera(view: metalView, connectChecker: self)
        }
        
        self.rtmpCamera?.startPreview(width: 1280, height: 720)
        self.startAudioAnalysis()
        
        return metalView
    }

    func switchCamera() {
        if isStreaming.value.boolValue {
            Task {
                try? await self.notificationManager.sendNotification(message: "Camera cannot be switched while streaming.", durationMs: 3000)
            }
        } else {
            rtmpCamera?.switchCamera()
        }
    }
    
    func stopPreview() {
        rtmpCamera?.stopPreview()
        stopAudioAnalysis()
    }
    
    func setStreamEndpoint(uriString: String) { self.endpoint = uriString }
    
    func getStreamUptime() -> Int64 {
        guard let start = startTime else { return 0 }
        return Int64(Date().timeIntervalSince(start) * 1000)
    }

    // MARK: - Interface Stubs
    func setVideoDevice(deviceId: String) {}
    func setAudioDevice(deviceId: String) {}
    func getDroppedAudioFrames() -> Int64 { return 0 }
    func getDroppedVideoFrames() -> Int64 { return 0 }
    func addOverlayFromBytes(imageBytes: KotlinByteArray, overlayType: ComposeApp.OverlayType, overlayPosition: ComposeApp.OverlayPosition, name: String) {}
    func clearOverlays() {}
    func getAppliedOverlays() -> [OverlayLayer] { return [] }
    func reapplyOverlays() {}
    func setOverlayFromBytes(imageBytes: KotlinByteArray, overlayType: OverlayType) {}

    // MARK: - SKIE Async Wrappers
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
