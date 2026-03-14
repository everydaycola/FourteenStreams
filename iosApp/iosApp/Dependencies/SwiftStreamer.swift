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
    private var startTime: Date?
    var streamingProtocol: ComposeApp.StreamingProtocol = StreamingProtocol.rtmp

    private var audioAnalyzer: AudioAnalyzer
    private let audioEngine = AVAudioEngine()
    private var isAnalysisActive = false
    private var appliedOverlays: [OverlayLayer] = []
    private var overlayViews: [String: UIImageView] = [:]
    private var isFilterApplied = false

    private let overlayContainer: UIView = {
        let view = UIView(frame: CGRect(x: 0, y: 0, width: 1280, height: 720))
        view.backgroundColor = .clear
        view.isOpaque = false
        return view
    }()

    // SKIE State Flows
    var isReady: SkieSwiftMutableStateFlow<KotlinBoolean> =
    FlowHelper.shared.createMutableBoolFlow(initialValue: false) as! SkieSwiftMutableStateFlow<KotlinBoolean>

    var isStreaming: SkieSwiftMutableStateFlow<KotlinBoolean> =
    FlowHelper.shared.createMutableBoolFlow(initialValue: false) as! SkieSwiftMutableStateFlow<KotlinBoolean>

    var bitrate: Int64 = 0

    // MARK: - Initialization
    init(audioAnalyzer: AudioAnalyzer) {
        self.audioAnalyzer = audioAnalyzer
        super.init()
    }

    // MARK: - ConnectChecker
    func onConnectionSuccess() {
        DispatchQueue.main.async {
            self.isStreaming.value = KotlinBoolean(bool: true)
            self.startTime = Date()
        }
    }
    func onConnectionFailed(reason: String) {
        DispatchQueue.main.async { self.isStreaming.value = KotlinBoolean(bool: false) }
    }
    func onDisconnect() {
        DispatchQueue.main.async {
            self.isStreaming.value = KotlinBoolean(bool: false)
            self.startTime = nil
        }
    }
    func onNewBitrate(bitrate: UInt64) { self.bitrate = Int64(bitrate) }
    func onAuthError() {}
    func onAuthSuccess() {}

    // MARK: - Streamer Core
    func prepare(endpoint: String) async throws {
        self.endpoint = endpoint
        #if targetEnvironment(simulator)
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
            let v = rtmpCamera?.prepareVideo(width: 1280, height: 720, fps: 30, bitrate: 2500 * 1000) ?? false
            let a = rtmpCamera?.prepareAudio() ?? false
            isReady.value = KotlinBoolean(bool: v && a)

            DispatchQueue.main.asyncAfter(deadline: .now() + 0.2) {
                self.startAudioAnalysis()
            }
        }
    }

    func startStreaming() async throws {
        guard !endpoint.isEmpty && isReady.value.boolValue else { return }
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

    // MARK: - Audio Analysis (Remote Logic)
    private func startAudioAnalysis() {
        guard !isAnalysisActive else { return }
        let session = AVAudioSession.sharedInstance()
        do {
            try session.setCategory(.playAndRecord, mode: .videoRecording, options: [.defaultToSpeaker, .mixWithOthers, .allowBluetooth])
            try session.setActive(true)

            let inputNode = audioEngine.inputNode
            let bus = 0
            let inputFormat = inputNode.inputFormat(forBus: bus)

            inputNode.removeTap(onBus: bus)
            inputNode.installTap(onBus: bus, bufferSize: 1024, format: inputFormat) { [weak self] (buffer, _) in
                self?.processBuffer(buffer: buffer)
            }

            audioEngine.prepare()
            if !audioEngine.isRunning { try audioEngine.start() }
            isAnalysisActive = true
        } catch { print("Audio Analysis Error: \(error)") }
    }

    private func processBuffer(buffer: AVAudioPCMBuffer) {
        let frameLength = Int(buffer.frameLength)
        guard frameLength > 0, let floatData = buffer.floatChannelData else { return }

        let leftPtr = floatData[0]
        var leftSum: Float = 0
        for i in 0..<frameLength { leftSum += leftPtr[i] * leftPtr[i] }
        let leftRms = sqrt(leftSum / Float(frameLength))

        var rightRms = leftRms
        if buffer.format.channelCount > 1 {
            let rightPtr = floatData[1]
            var rightSum: Float = 0
            for i in 0..<frameLength { rightSum += rightPtr[i] * rightPtr[i] }
            rightRms = sqrt(rightSum / Float(frameLength))
        }

        DispatchQueue.main.async { self.audioAnalyzer.analyzePcmData(leftRms: leftRms, rightRms: rightRms) }
    }

    private func stopAudioAnalysis() {
        audioEngine.stop()
        audioEngine.inputNode.removeTap(onBus: 0)
        isAnalysisActive = false
    }

    // MARK: - Overlay Management (Local Logic)
    func addOverlayFromBytes(imageBytes: KotlinByteArray, overlayType: ComposeApp.OverlayType, overlayPosition: ComposeApp.OverlayPosition, name: String) {
        Task(priority: .userInitiated) {
            let data = self.dataFromKotlinBytes(imageBytes)
            let uiImage = self.imageFromData(data)

            await MainActor.run {
                if let existingView = self.overlayViews[name] { existingView.removeFromSuperview() }

                if !self.appliedOverlays.contains(where: { $0.name == name }) {
                    let newLayer = OverlayLayer(id: 0, imageBytes: imageBytes, type: overlayType, position: overlayPosition, name: name)
                    self.appliedOverlays.append(newLayer)
                }

                let logoView = UIImageView(image: uiImage)
                logoView.contentMode = .scaleAspectFit
                if let count = uiImage?.images?.count, count > 1 { logoView.startAnimating() }

                let canvasH: CGFloat = 720
                let logoHeight = (overlayPosition == .fullScreen) ? canvasH : canvasH * 0.25
                let logoWidth = (uiImage != nil) ? (uiImage!.size.width / uiImage!.size.height) * logoHeight : 200

                logoView.frame = self.calculateRect(forWidth: logoWidth, height: logoHeight, position: overlayPosition)
                self.overlayContainer.addSubview(logoView)
                self.overlayViews[name] = logoView

                if !self.isFilterApplied, let camera = self.rtmpCamera {
                    let filter = ViewFilterRender(view: self.overlayContainer)
                    filter.setScale(percentX: 100.0, percentY: 100.0)
                    filter.translateTo(translation: .CENTER)
                    camera.metalInterface.addFilter(baseFilterRender: filter)
                    self.isFilterApplied = true
                }
            }
        }
    }

    private func calculateRect(forWidth w: CGFloat, height h: CGFloat, position: ComposeApp.OverlayPosition) -> CGRect {
        let padding: CGFloat = 40
        let (canvasW, canvasH): (CGFloat, CGFloat) = (1280, 720)
        let (centerX, centerY) = ((canvasW - w) / 2, (canvasH - h) / 2)

        switch position {
        case .topLeft:     return CGRect(x: padding, y: padding, width: w, height: h)
        case .topRight:    return CGRect(x: canvasW - w - padding, y: padding, width: w, height: h)
        case .bottomLeft:  return CGRect(x: padding, y: canvasH - h - padding, width: w, height: h)
        case .bottomRight: return CGRect(x: canvasW - w - padding, y: canvasH - h - padding, width: w, height: h)
        case .left:        return CGRect(x: padding, y: centerY, width: w, height: h)
        case .right:       return CGRect(x: canvasW - w - padding, y: centerY, width: w, height: h)
        case .top:         return CGRect(x: centerX, y: padding, width: w, height: h)
        case .bottom:      return CGRect(x: centerX, y: canvasH - h - padding, width: w, height: h)
        case .fullScreen:  return CGRect(x: 0, y: 0, width: canvasW, height: canvasH)
        default:           return CGRect(x: centerX, y: centerY, width: w, height: h)
        }
    }

    func clearOverlays() {
        appliedOverlays.removeAll()
        overlayViews.values.forEach { $0.removeFromSuperview() }
        overlayViews.removeAll()
    }

    func reapplyOverlays() {
        let current = appliedOverlays
        overlayViews.values.forEach { $0.removeFromSuperview() }
        overlayViews.removeAll()
        current.forEach { addOverlayFromBytes(imageBytes: $0.imageBytes, overlayType: $0.type, overlayPosition: $0.position, name: $0.name) }
    }

    // MARK: - Helpers
    private func dataFromKotlinBytes(_ bytes: KotlinByteArray) -> Data {
        let count = Int(bytes.size)
        var data = Data(count: count)
        data.withUnsafeMutableBytes { ptr in
            let basePtr = ptr.baseAddress?.assumingMemoryBound(to: Int8.self)
            for i in 0..<count { basePtr?[i] = bytes.get(index: Int32(i)) }
        }
        return data
    }

    private func imageFromData(_ data: Data) -> UIImage? {
        guard let source = CGImageSourceCreateWithData(data as CFData, nil) else { return UIImage(data: data) }
        let count = CGImageSourceGetCount(source)
        if count <= 1 { return UIImage(data: data) }
        var images: [UIImage] = []; var duration: Double = 0
        for i in 0..<count {
            if let cgImage = CGImageSourceCreateImageAtIndex(source, i, nil) {
                images.append(UIImage(cgImage: cgImage))
                let props = CGImageSourceCopyPropertiesAtIndex(source, i, nil) as? [String: Any]
                let gifDict = props?[kCGImagePropertyGIFDictionary as String] as? [String: Any]
                duration += gifDict?[kCGImagePropertyGIFDelayTime as String] as? Double ?? 0.1
            }
        }
        return UIImage.animatedImage(with: images, duration: duration)
    }

    // MARK: - Boilerplate / Control
    func setVideoDevice(deviceId: String) {}
    func setAudioDevice(deviceId: String) {}
    func setStreamEndpoint(uriString: String) { self.endpoint = uriString }
    func switchCamera() { rtmpCamera?.switchCamera() }
    func stopPreview() {
        rtmpCamera?.stopPreview()
        stopAudioAnalysis()
    }
    func getAppliedOverlays() -> [OverlayLayer] { return appliedOverlays }
    func getStreamUptime() -> Int64 { return Int64((startTime != nil) ? Date().timeIntervalSince(startTime!) * 1000 : 0) }
    func getDroppedAudioFrames() -> Int64 { return 0 }
    func getDroppedVideoFrames() -> Int64 { return 0 }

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