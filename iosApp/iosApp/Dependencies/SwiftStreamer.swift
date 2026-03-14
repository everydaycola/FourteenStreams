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
    
    private var overlayCanvases: [String: UIView] = [:]
    private var hiddenHost: UIView?

    var isReady: SkieSwiftMutableStateFlow<KotlinBoolean> =
    FlowHelper.shared.createMutableBoolFlow(initialValue: false) as! SkieSwiftMutableStateFlow<KotlinBoolean>

    var isStreaming: SkieSwiftMutableStateFlow<KotlinBoolean> =
    FlowHelper.shared.createMutableBoolFlow(initialValue: false) as! SkieSwiftMutableStateFlow<KotlinBoolean>

    var bitrate: Int64 = 0

    // MARK: - ConnectChecker
    func onConnectionSuccess() {
        DispatchQueue.main.async { self.isStreaming.value = KotlinBoolean(bool: true); self.startTime = Date() }
    }
    func onConnectionFailed(reason: String) {
        DispatchQueue.main.async { self.isStreaming.value = KotlinBoolean(bool: false) }
    }
    func onDisconnect() {
        DispatchQueue.main.async { self.isStreaming.value = KotlinBoolean(bool: false) }
    }
    func onNewBitrate(bitrate: UInt64) { self.bitrate = Int64(bitrate) }

    // MARK: - Streamer Setup
    func prepare(endpoint: String) async throws {
        self.endpoint = endpoint
        #if targetEnvironment(simulator)
        return
        #endif
        
        await MainActor.run {
            if self.rtmpCamera == nil {
                self.rtmpCamera = (self.previewView != nil) ? RtmpCamera(view: self.previewView!, connectChecker: self) : RtmpCamera(connectChecker: self)
            }
            let v = rtmpCamera?.prepareVideo(width: 1280, height: 720, fps: 30, bitrate: 2000 * 1024) ?? false
            let a = rtmpCamera?.prepareAudio() ?? false
            isReady.value = KotlinBoolean(bool: v && a)
        }
    }

    func startStreaming() async throws {
        await MainActor.run { rtmpCamera?.startStream(endpoint: endpoint) }
    }

    func stopStreaming() async throws {
        await MainActor.run { rtmpCamera?.stopStream(); isStreaming.value = KotlinBoolean(bool: false) }
    }

    func providePreviewView() -> Any {
        if let existing = self.previewView { return existing }
        let metalView = MetalView(frame: CGRect(x: 0, y: 0, width: 1280, height: 720))
        metalView.transform = CGAffineTransform(rotationAngle: .pi)
        self.previewView = metalView
        
        //hiddden host for positioning map of overlays
        let host = UIView(frame: CGRect(x: -1, y: -1, width: 1, height: 1))
        host.clipsToBounds = true
        host.backgroundColor = .clear
        metalView.addSubview(host)
        self.hiddenHost = host
        
        self.rtmpCamera = RtmpCamera(view: metalView, connectChecker: self)
        self.rtmpCamera?.startPreview(width: 1280, height: 720)
        return metalView
    }

    // MARK: - Overlay Management
    func addOverlayFromBytes(imageBytes: KotlinByteArray, overlayType: ComposeApp.OverlayType, overlayPosition: ComposeApp.OverlayPosition, name: String) {
        guard let uiImage = imageFromKotlinBytes(imageBytes) else { return }
        
        if !appliedOverlays.contains(where: { $0.name == name }) {
            let newLayer = OverlayLayer(id: 0, imageBytes: imageBytes, type: overlayType, position: overlayPosition, name: name)
            appliedOverlays.append(newLayer)
        }
        
        DispatchQueue.main.async { [weak self] in
            guard let self = self, let camera = self.rtmpCamera, let host = self.hiddenHost else { return }
            
            let canvas = UIView(frame: CGRect(x: 0, y: 0, width: 1280, height: 720))
            canvas.backgroundColor = .clear
            
            let logoView = UIImageView(image: uiImage)
            logoView.contentMode = .scaleAspectFit
            let logoHeight = canvas.frame.height * 0.20
            let logoWidth = (uiImage.size.width / uiImage.size.height) * logoHeight
            logoView.frame = self.calculateRect(forWidth: logoWidth, height: logoHeight, position: overlayPosition)
            canvas.addSubview(logoView)
            
            host.addSubview(canvas)
            canvas.alpha = 1.0
            self.overlayCanvases[name] = canvas
            
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.1) {
                let filter = ViewFilterRender(view: canvas)
                filter.setScale(percentX: 100.0, percentY: 100.0)
                filter.translateTo(translation: .CENTER)
                camera.metalInterface.addFilter(baseFilterRender: filter)
            }
        }
    }

    private func calculateRect(forWidth w: CGFloat, height h: CGFloat, position: ComposeApp.OverlayPosition) -> CGRect {
        let padding: CGFloat = 30
        let canvasW: CGFloat = 1280
        let canvasH: CGFloat = 720
        switch position {
        case .topLeft:     return CGRect(x: padding, y: padding, width: w, height: h)
        case .topRight:    return CGRect(x: canvasW - w - padding, y: padding, width: w, height: h)
        case .bottomLeft:  return CGRect(x: padding, y: canvasH - h - padding, width: w, height: h)
        case .bottomRight: return CGRect(x: canvasW - w - padding, y: canvasH - h - padding, width: w, height: h)
        case .fullScreen:  return CGRect(x: 0, y: 0, width: canvasW, height: canvasH)
        default:           return CGRect(x: (canvasW - w)/2, y: (canvasH - h)/2, width: w, height: h)
        }
    }

    func clearOverlays() {
        appliedOverlays.removeAll()
        rtmpCamera?.metalInterface.clearFilters()
        overlayCanvases.values.forEach { $0.removeFromSuperview() }
        overlayCanvases.removeAll()
    }

    private func imageFromKotlinBytes(_ bytes: KotlinByteArray) -> UIImage? {
        let data = Data((0..<bytes.size).map { UInt8(bitPattern: bytes.get(index: $0)) })
        return UIImage(data: data)
    }

    // Required boilerplate
    func setVideoDevice(deviceId: String) {}
    func setAudioDevice(deviceId: String) {}
    func setStreamEndpoint(uriString: String) { self.endpoint = uriString }
    func switchCamera() { rtmpCamera?.switchCamera() }
    func stopPreview() { rtmpCamera?.stopPreview() }
    func getAppliedOverlays() -> [OverlayLayer] { return appliedOverlays }
    func reapplyOverlays() {
        let overlays = appliedOverlays
        clearOverlays()
        overlays.forEach { addOverlayFromBytes(imageBytes: $0.imageBytes, overlayType: $0.type, overlayPosition: $0.position, name: $0.name) }
    }
    func getStreamUptime() -> Int64 { return Int64((startTime != nil) ? Date().timeIntervalSince(startTime!) * 1000 : 0) }
    func getDroppedAudioFrames() -> Int64 { return 0 }
    func getDroppedVideoFrames() -> Int64 { return 0 }
    func onAuthError() {}
    func onAuthSuccess() {}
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
