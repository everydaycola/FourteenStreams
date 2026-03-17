import Foundation
import ComposeApp
import RootEncoder
import UIKit
import MetalKit
import ImageIO
import AVFoundation

class SwiftStreamer: NSObject, Streamer, ConnectChecker {
    private var rtmpCamera: RtmpCamera?
    private var endpoint: String = ""
    private var previewView: MetalView?
    var streamingProtocol: ComposeApp.StreamingProtocol = StreamingProtocol.rtmp

    private let streamerContext: SwiftStreamerContext
    private let audioAnalyzer: AudioAnalyzer
    private let repository: SettingsRepository
    private let notificationManager: NotificationManager
    private let overlayManager: StreamOverlayManager
    
    private let audioEngine = AVAudioEngine()
    private var isAnalysisActive = false
    private var hiddenHost: UIView?

    var isReady: SkieSwiftMutableStateFlow<KotlinBoolean> {
        return streamerContext.isReady as! SkieSwiftMutableStateFlow<KotlinBoolean>
    }
    var isStreaming: SkieSwiftMutableStateFlow<KotlinBoolean> {
        return streamerContext.isStreaming as! SkieSwiftMutableStateFlow<KotlinBoolean>
    }
    var bitrate: Int64 = 0

    init(streamerContext: SwiftStreamerContext, audioAnalyzer: AudioAnalyzer, repository: SettingsRepository, notificationManager: NotificationManager, overlayManager: StreamOverlayManager) {
        self.streamerContext = streamerContext
        self.audioAnalyzer = audioAnalyzer
        self.notificationManager = notificationManager
        self.overlayManager = overlayManager
        self.repository = repository
        super.init()

        Task {
            for await protocolName in repository.selectedProtocol {
                let newProtocol = (protocolName == "SRT") ? StreamingProtocol.srt : StreamingProtocol.rtmp
                if self.streamingProtocol != newProtocol {
                    self.streamingProtocol = newProtocol
                    self.handleHardwareRestart()
                }
            }
        }
        Task { for await newKey in repository.currentStreamKey { self.endpoint = newKey } }
    }

    func handleHardwareRestart() {
        let wasStreaming = isStreaming.value.boolValue
        guard isReady.value.boolValue || wasStreaming else { return }
        
        Task {
            do {
                if wasStreaming { try await stopStreaming() }
                await MainActor.run {
                    self.rtmpCamera?.stopPreview()
                    self.rtmpCamera = nil
                    self.streamerContext.rtmpCamera = nil
                    self.streamerContext.isFilterApplied = false
                }
                try await prepare(endpoint: self.endpoint)
                if wasStreaming { try await startStreaming() }
            } catch {
                print("Hardware restart failed")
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
        DispatchQueue.main.async { self.isStreaming.value = KotlinBoolean(bool: false) }
    }
    func onDisconnect() {
        DispatchQueue.main.async {
            self.isStreaming.value = KotlinBoolean(bool: false)
            self.streamerContext.startTime = nil
        }
    }
    func onNewBitrate(bitrate: UInt64) { self.bitrate = Int64(bitrate) }
    func onAuthError() {}
    func onAuthSuccess() {}

    // MARK: - Streamer Core
    func prepare(endpoint: String) async throws {
        self.endpoint = endpoint
        #if targetEnvironment(simulator)
        isReady.value = KotlinBoolean(bool: false)
        return
        #endif

        await MainActor.run {
            if self.rtmpCamera == nil {
                let view = self.previewView ?? MetalView(frame: CGRect(x: 0, y: 0, width: 1280, height: 720))
                self.previewView = view
                let camera = RtmpCamera(view: view, connectChecker: self)
                self.rtmpCamera = camera
                self.streamerContext.rtmpCamera = camera
            }

            let v = rtmpCamera?.prepareVideo(width: 1280, height: 720, fps: 30, bitrate: 2000 * 1024) ?? false
            let a = rtmpCamera?.prepareAudio() ?? false
            isReady.value = KotlinBoolean(bool: v && a)

            if isReady.value.boolValue {
                self.rtmpCamera?.startPreview(width: 1280, height: 720)
                self.overlayManager.reapplyOverlays()
                self.startAudioAnalysis()
            }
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

        if self.hiddenHost == nil {
            let host = UIView(frame: CGRect(x: -2000, y: -2000, width: 1280, height: 720))
            host.addSubview(self.streamerContext.overlayContainer)
            
            let window = UIApplication.shared.windows.first { $0.isKeyWindow } ?? UIApplication.shared.windows.first
            window?.rootViewController?.view.addSubview(host)
            self.hiddenHost = host
        }

        if self.rtmpCamera == nil {
            let camera = RtmpCamera(view: metalView, connectChecker: self)
            self.rtmpCamera = camera
            self.streamerContext.rtmpCamera = camera
        }

        self.rtmpCamera?.startPreview(width: 1280, height: 720)
        startAudioAnalysis()
        return metalView
    }

    private func startAudioAnalysis() {
        guard !isAnalysisActive else { return }
        let session = AVAudioSession.sharedInstance()
        do {
            try session.setCategory(.playAndRecord, mode: .videoRecording, options: [.defaultToSpeaker, .mixWithOthers, .allowBluetooth])
            try session.setActive(true)
            let inputNode = audioEngine.inputNode
            inputNode.removeTap(onBus: 0)
            inputNode.installTap(onBus: 0, bufferSize: 1024, format: inputNode.inputFormat(forBus: 0)) { [weak self] (buffer, _) in
                self?.processBuffer(buffer: buffer)
            }
            audioEngine.prepare()
            try audioEngine.start()
            isAnalysisActive = true
        } catch { print("Audio Error: \(error)") }
    }

    private func processBuffer(buffer: AVAudioPCMBuffer) {
        let frameLength = Int(buffer.frameLength)
        guard frameLength > 0, let floatData = buffer.floatChannelData else { return }
        let leftRms = sqrt(floatData[0].take(frameLength).reduce(0) { $0 + $1 * $1 } / Float(frameLength))
        let rightRms = buffer.format.channelCount > 1 ? sqrt(floatData[1].take(frameLength).reduce(0) { $0 + $1 * $1 } / Float(frameLength)) : leftRms
        DispatchQueue.main.async { self.audioAnalyzer.analyzePcmData(leftRms: leftRms, rightRms: rightRms) }
    }

    func startStreaming() async throws {
        guard !endpoint.isEmpty else { return }
        await MainActor.run {
            let v = rtmpCamera?.prepareVideo(width: 1280, height: 720, fps: 30, bitrate: 2000 * 1024) ?? false
            let a = rtmpCamera?.prepareAudio() ?? false
            
            if v && a {
                rtmpCamera?.startStream(endpoint: endpoint)
            }
        }
    }

    func stopStreaming() async throws {
        await MainActor.run {
            rtmpCamera?.stopStream()
            isStreaming.value = KotlinBoolean(bool: false)
            self.streamerContext.startTime = nil
            self.bitrate = 0
        }
    }

    func stopPreview() {
        rtmpCamera?.stopPreview()
        audioEngine.stop()
        audioEngine.inputNode.removeTap(onBus: 0)
        isAnalysisActive = false
    }

    func setStreamEndpoint(uriString: String) { self.endpoint = uriString }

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

extension UnsafeMutablePointer where Pointee == Float {
    func take(_ count: Int) -> [Float] {
        return Array(UnsafeBufferPointer(start: self, count: count))
    }
}
