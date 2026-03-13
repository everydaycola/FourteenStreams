import Foundation
import ComposeApp
import RootEncoder
import UIKit
import MetalKit

class SwiftStreamer: NSObject, Streamer, ConnectChecker, GetMicrophoneData {
    private var rtmpCamera: RtmpCamera?
    private var endpoint: String = ""
    private var previewView: MetalView?
    private var startTime: Date?
    var streamingProtocol: ComposeApp.StreamingProtocol = StreamingProtocol.rtmp
    private var audioAnalyzer: AudioAnalyzer
    
    init(audioAnalyzer: AudioAnalyzer) {
            self.audioAnalyzer = audioAnalyzer
            super.init()
    }
    
    var isReady: SkieSwiftMutableStateFlow<KotlinBoolean> =
    FlowHelper.shared.createMutableBoolFlow(initialValue: false) as! SkieSwiftMutableStateFlow<KotlinBoolean>

    var isStreaming: SkieSwiftMutableStateFlow<KotlinBoolean> =
    FlowHelper.shared.createMutableBoolFlow(initialValue: false) as! SkieSwiftMutableStateFlow<KotlinBoolean>

    var bitrate: Int64 = 0
    
    //monitor audio
    func getPcmData(frame: RootEncoder.PcmFrame) {
        let buffer = frame.buffer
        guard let channelData = buffer.int16ChannelData else { return }
        
        let frameLength = Int(buffer.frameLength)
        let channelCount = Int(buffer.format.channelCount)
        
        guard frameLength > 0 else { return }

        var sumSqLeft: Double = 0
        var sumSqRight: Double = 0

        if channelCount >= 2 {
            let leftPtr = channelData[0]
            let rightPtr = channelData[1]
            
            for i in 0..<frameLength {
                let leftSample = Double(leftPtr[i]) / 32768.0
                let rightSample = Double(rightPtr[i]) / 32768.0
                sumSqLeft += leftSample * leftSample
                sumSqRight += rightSample * rightSample
            }
        } else {
            let monoPtr = channelData[0]
            for i in 0..<frameLength {
                let sample = Double(monoPtr[i]) / 32768.0
                sumSqLeft += sample * sample
            }
            sumSqRight = sumSqLeft
        }
        let rmsLeft = Float(sqrt(sumSqLeft / Double(frameLength)))
        let rmsRight = Float(sqrt(sumSqRight / Double(frameLength)))
        DispatchQueue.main.async {
            self.audioAnalyzer.analyzePcmData(leftRms: rmsLeft, rightRms: rmsRight)
        }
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

            let videoReady = rtmpCamera?.prepareVideo(width: 1280, height: 720, fps: 30, bitrate: 2000 * 1024) ?? false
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
        metalView.transform = CGAffineTransform(rotationAngle: .pi)
        self.previewView = metalView

        if self.rtmpCamera == nil {
            self.rtmpCamera = RtmpCamera(view: metalView, connectChecker: self)
        }

        self.rtmpCamera?.startPreview(width: 1280, height: 720)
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
    func addOverlayFromBytes(imageBytes: KotlinByteArray, overlayType: ComposeApp.OverlayType, overlayPosition: ComposeApp.OverlayPosition, name: String) {
        // reauires implementation
    }
    
    func clearOverlays() {
        // reauires implementation
    }
    
    func getAppliedOverlays() -> [OverlayLayer] {
        // reauires implementation
        return []
    }
    
    func reapplyOverlays() {
        // reauires implementation
    }
    
    func switchCamera() {
        //requires implemetation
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
