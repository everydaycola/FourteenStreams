import Foundation
import ComposeApp
import RootEncoder
import UIKit
import MetalKit
import ImageIO
import AVFoundation

class SwiftStreamer: NSObject, Streamer, ConnectChecker {
    // MARK: - Properties
    private var rtmpCamera: RtmpCamera?
    private var endpoint: String = ""
    private var previewView: MetalView?
    var streamingProtocol: ComposeApp.StreamingProtocol = StreamingProtocol.rtmp

    private let streamerContext: SwiftStreamerContext
    private let audioAnalyzer: AudioAnalyzer
    private let repository: SettingsRepository
    private let notificationManager: NotificationManager

    private let audioEngine = AVAudioEngine()
    private var isAnalysisActive = false

    // Overlay State
    private var appliedOverlays: [OverlayLayer] = []
    private var overlayViews: [String: UIImageView] = [:]
    private var isFilterApplied = false

    private let overlayContainer: UIView = {
        let view = UIView(frame: CGRect(x: 0, y: 0, width: 1280, height: 720))
        view.backgroundColor = .clear
        view.isOpaque = false
        return view
    }()

    // SKIE / Project State Flows
    var isReady: SkieSwiftMutableStateFlow<KotlinBoolean> = FlowHelper.shared.createMutableBoolFlow(initialValue: false) as !SkieSwiftMutableStateFlow<KotlinBoolean>
    var isStreaming: SkieSwiftMutableStateFlow<KotlinBoolean> = FlowHelper.shared.createMutableBoolFlow(initialValue: false) as !SkieSwiftMutableStateFlow<KotlinBoolean>
    var bitrate: Int64 = 0

    // MARK: - Initialization

    init(streamerContext: SwiftStreamerContext,
    audioAnalyzer: AudioAnalyzer,
    repository: SettingsRepository,
    notificationManager: NotificationManager,
    overlayManager: overlayManager) {
        self.streamerContext = streamerContext
        self.audioAnalyzer = audioAnalyzer
        self.notificationManager = notificationManager
        self.overlayManager = overlayManager
        self.repository = repository
        super.init()

        // Observe Protocol Changes
        Task {
            for await protocolName in repository.selectedProtocol {
                let newProtocol = (protocolName == "SRT") ? StreamingProtocol.srt: StreamingProtocol.rtmp
                if self.streamingProtocol != newProtocol {
                    self.streamingProtocol = newProtocol
                    await self.handleHardwareRestart()
                }
            }
        }

        // Observe Stream Key Changes
        Task {
            for await newKey in repository.currentStreamKey {
                self.endpoint = newKey
            }
        }
    }

    func handleHardwareRestart() {
        let wasStreaming = isStreaming.value.boolValue
        let wasReady = isReady.value.boolValue

        guard wasReady || wasStreaming else {
            return
        }
        Task {
            do {
                if wasStreaming {
                    try await stopStreaming()
                }
                await MainActor.run {
                    self.rtmpCamera?.stopPreview()
                    self.rtmpCamera = nil
                    self.isFilterApplied = false
                }
                try await prepare(endpoint: self.endpoint)
                if wasStreaming {
                    try await startStreaming()
                }

            } catch {
                print("Hardware restart failed: \(error)")
                Task {
                    try ? await self.notificationManager.sendNotification(message: "Camera restart failed", durationMs: 5000)
                }
            }
        }
    }

    // MARK: - ConnectChecker

    func onConnectionSuccess() {
        DispatchQueue.main.async {
            self.isStreaming.value = KotlinBoolean(bool: true)
            self.streamerContext.startTime = Date()
        }
    }

    func onConnectionFailed(reason: String) {
        DispatchQueue.main.async {
            self.isStreaming.value = KotlinBoolean(bool: false)
            Task {
                try ? await self.notificationManager.sendNotification(message: "Stream failed: \(reason)", durationMs: 5000)
            }
        }
    }

    func onDisconnect() {
        DispatchQueue.main.async {
            self.isStreaming.value = KotlinBoolean(bool: false)
            self.streamerContext.startTime = nil
            Task {
                try ? await self.notificationManager.sendNotification(message: "Disconnected from server", durationMs: 5000)
            }
        }
    }

    func onNewBitrate(bitrate: UInt64) {
        self.bitrate = Int64(bitrate)
    }

    func onAuthError() {
        Task {
            try ? await self.notificationManager.sendNotification(message: "Auth failed. Check credentials.", durationMs: 5000)
        }
    }

    func onAuthSuccess() {
    }

    // MARK: - Streamer Core

    func prepare(endpoint: String) async throws {
        self.endpoint = endpoint
        #if targetEnvironment(simulator)
        isReady.value = KotlinBoolean(bool: false)
        try ? await self.notificationManager.sendNotification(message: "Camera not supported on simulator", durationMs: 4000)
        return
        #endif

        await MainActor.run {
            if self.rtmpCamera == nil {
                let view = self.previewView ?? MetalView(frame: CGRect(x: 0, y: 0, width: 1280, height: 720))
                self.previewView = view
                self.rtmpCamera = RtmpCamera(view: view, connectChecker: self)
            }

            let v = rtmpCamera?.prepareVideo(width: 1280, height: 720, fps: 30, bitrate: 2000 * 1024) ?? false
            let a = rtmpCamera?.prepareAudio() ?? false
            isReady.value = KotlinBoolean(bool: v && a)

            if isReady.value.boolValue {
                self.rtmpCamera?.startPreview(width: 1280, height: 720)
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.2) {
                    self.startAudioAnalysis()
                }
                self.reapplyOverlays()
            }
        }
    }

    func startStreaming() async throws {
        guard !endpoint.isEmpty && isReady.value.boolValue else {
            try ? await self.notificationManager.sendNotification(message: "Streamer not ready.", durationMs: 5000)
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

    func providePreviewView() -> Any {
        if let existing = self.previewView {
            startAudioAnalysis()
            return existing
        }

        let metalView = MetalView(frame: CGRect(x: 0, y: 0, width: 1280, height: 720))
        metalView.transform = CGAffineTransform(rotationAngle: .pi)
        self.previewView = metalView

        let controller = UIApplication.shared.windows.first?.rootViewController
        let hiddenHost = UIView(frame: CGRect(x: -2000, y: -2000, width: 1280, height: 720))
        hiddenHost.addSubview(overlayContainer)
        controller?.view.addSubview(hiddenHost)

        if self.rtmpCamera == nil {
            self.rtmpCamera = RtmpCamera(view: metalView, connectChecker: self)
        }

        self.rtmpCamera?.startPreview(width: 1280, height: 720)
        startAudioAnalysis()
        return metalView
    }

    // MARK: - Audio Analysis

    private func startAudioAnalysis() {
        guard !isAnalysisActive else {
            return
        }
        let session = AVAudioSession.sharedInstance()
        do {
            try session.setCategory(.playAndRecord, mode: .videoRecording, options: [.defaultToSpeaker, .mixWithOthers, .allowBluetooth])
            try session.setActive(true)

            let inputNode = audioEngine.inputNode
            let bus = 0
            inputNode.removeTap(onBus: bus)
            inputNode.installTap(onBus: bus, bufferSize: 1024, format: inputNode.inputFormat(forBus: bus)) {
                [weak self] (buffer, _) in
                self?.processBuffer(buffer: buffer)
            }
            audioEngine.prepare()
            if !audioEngine.isRunning {
                try audioEngine.start()
            }
            isAnalysisActive = true
        } catch {
            print("Audio Analysis Error: \(error)")
        }
    }

    private func processBuffer(buffer: AVAudioPCMBuffer) {
        let frameLength = Int(buffer.frameLength)
        guard frameLength > 0, let floatData = buffer.floatChannelData else {
            return
        }
        let leftRms = sqrt(floatData[0].take(frameLength).reduce(0) {
            $0 + $1 * $1
        } / Float(frameLength))
        var rightRms = leftRms
        if buffer.format.channelCount > 1 {
            rightRms = sqrt(floatData[1].take(frameLength).reduce(0) {
                $0 + $1 * $1
            } / Float(frameLength))
        }
        DispatchQueue.main.async {
            self.audioAnalyzer.analyzePcmData(leftRms: leftRms, rightRms: rightRms)
        }
    }

    // MARK: - Control Methods

    func stopPreview() {
        rtmpCamera?.stopPreview()
        audioEngine.stop()
        isAnalysisActive = false
    }

    func setStreamEndpoint(uriString: String) {
        self.endpoint = uriString
    }

    // MARK: - SKIE Async Wrappers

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

// Extension to help with buffer processing

extension UnsafeMutablePointer where Pointee == Float {
    func take(_ count: Int) -> [Float] {
        return Array(UnsafeBufferPointer(start: self, count: count))
    }
}
