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
    private var appliedOverlays: [OverlayLayer] = []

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

    // MARK: - Streamer Implementation
    func setVideoDevice(deviceId: String) {}
    func setAudioDevice(deviceId: String) {}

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
        guard !endpoint.isEmpty, isReady.value.boolValue else { return }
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

    func switchCamera() {
        DispatchQueue.main.async {
            self.rtmpCamera?.switchCamera()
        }
    }

    func stopPreview() {
        DispatchQueue.main.async {
            self.rtmpCamera?.stopPreview()
            self.previewView = nil
        }
    }

    func providePreviewView() -> Any {
        if let existingView = self.previewView { return existingView }
        let metalView = MetalView(frame: .zero)
        metalView.transform = CGAffineTransform(rotationAngle: .pi)
        self.previewView = metalView
        if self.rtmpCamera == nil {
            self.rtmpCamera = RtmpCamera(view: metalView, connectChecker: self)
        }
        self.rtmpCamera?.startPreview(width: 1280, height: 720)
        return metalView
    }

    // MARK: - Overlay Management
    func addOverlayFromBytes(
        imageBytes: KotlinByteArray,
        overlayType: ComposeApp.OverlayType,
        overlayPosition: ComposeApp.OverlayPosition,
        name: String
    ) {
        guard var uiImage = imageFromKotlinBytes(imageBytes) else { return }
        uiImage = fitImageToAspectRatio(uiImage)
        
        if !appliedOverlays.contains(where: { $0.name == name }) {
            let newId = (appliedOverlays.map { $0.id }.max() ?? -1) + 1
            let newLayer = OverlayLayer(id: newId, imageBytes: imageBytes, type: overlayType, position: overlayPosition, name: name)
            appliedOverlays.append(newLayer)
        }
        
        if let camera = self.rtmpCamera {
            let imageView = UIImageView(image: uiImage)
            imageView.frame = CGRect(x: 0, y: 0, width: uiImage.size.width, height: uiImage.size.height)
            let filter = ViewFilterRender(view: imageView)
            let translation = translateOverlayPosition(overlayPosition)
            filter.translateTo(translation: translation)
            let scale: Double = (overlayPosition == .fullScreen) ? 100.0 : 33.3
            filter.setScale(percentX: scale, percentY: scale)
            camera.metalInterface.addFilter(baseFilterRender: filter)
        }
    }

    func clearOverlays() {
        appliedOverlays.removeAll()
        rtmpCamera?.metalInterface.clearFilters()
    }

    func getAppliedOverlays() -> [OverlayLayer] {
        return appliedOverlays
    }

    func reapplyOverlays() {
        rtmpCamera?.metalInterface.clearFilters()
        for layer in appliedOverlays {
            addOverlayFromBytes(imageBytes: layer.imageBytes, overlayType: layer.type, overlayPosition: layer.position, name: layer.name)
        }
    }

    // MARK: - Helpers
    private func translateOverlayPosition(_ position: ComposeApp.OverlayPosition) -> TranslateTo {
        switch position {
        case .topLeft: return .TOP_LEFT
        case .topRight: return .TOP_RIGHT
        case .bottomLeft: return .BOTTOM_LEFT
        case .bottomRight: return .BOTTOM_RIGHT
        case .center: return .CENTER
        default: return .CENTER
        }
    }

    private func imageFromKotlinBytes(_ bytes: KotlinByteArray) -> UIImage? {
        let size = Int(bytes.size)
        var data = Data(count: size)
        for i in 0..<Int32(size) {
            let byte = UInt8(bitPattern: bytes.get(index: i))
            data[Int(i)] = byte
        }
        return UIImage(data: data)
    }

    private func fitImageToAspectRatio(_ image: UIImage, targetAspectRatio: CGFloat = 16.0 / 9.0) -> UIImage {
        let sourceWidth = image.size.width
        let sourceHeight = image.size.height
        let sourceAspectRatio = sourceWidth / sourceHeight
        var targetSize = CGSize.zero
        var drawRect = CGRect.zero

        if sourceAspectRatio > targetAspectRatio {
            targetSize.width = sourceWidth
            targetSize.height = sourceWidth / targetAspectRatio
            drawRect = CGRect(x: 0, y: (targetSize.height - sourceHeight) / 2.0, width: sourceWidth, height: sourceHeight)
        } else {
            targetSize.height = sourceHeight
            targetSize.width = sourceHeight * targetAspectRatio
            drawRect = CGRect(x: (targetSize.width - sourceWidth) / 2.0, y: 0, width: sourceWidth, height: sourceHeight)
        }
        
        return UIGraphicsImageRenderer(size: targetSize).image { _ in
            UIColor.clear.setFill()
            UIRectFill(CGRect(origin: .zero, size: targetSize))
            image.draw(in: drawRect)
        }
    }

    // MARK: - Metrics & SKIE
    func getStreamUptime() -> Int64 {
        guard let start = startTime else { return 0 }
        return Int64(Date().timeIntervalSince(start) * 1000)
    }
    
    func getDroppedAudioFrames() -> Int64 { return 0 }
    func getDroppedVideoFrames() -> Int64 { return 0 }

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
