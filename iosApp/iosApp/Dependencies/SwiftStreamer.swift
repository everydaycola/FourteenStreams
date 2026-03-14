import Foundation
import ComposeApp
import RootEncoder
import UIKit
import MetalKit
import ImageIO

class SwiftStreamer: NSObject, Streamer, ConnectChecker {
    private var rtmpCamera: RtmpCamera?
    private var endpoint: String = ""
    private var previewView: MetalView?
    private var startTime: Date?
    var streamingProtocol: ComposeApp.StreamingProtocol = StreamingProtocol.rtmp
    
    private var appliedOverlays: [OverlayLayer] = []
    private var overlayViews: [String: UIImageView] = [:]
    private var isFilterApplied = false

    private let overlayContainer: UIView = {
        let view = UIView(frame: CGRect(x: 0, y: 0, width: 1280, height: 720))
        view.backgroundColor = .clear
        view.isOpaque = false
        return view
    }()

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
                if let view = self.previewView {
                    self.rtmpCamera = RtmpCamera(view: view, connectChecker: self)
                } else {
                    self.rtmpCamera = RtmpCamera(connectChecker: self)
                }
            }
            let v = rtmpCamera?.prepareVideo(width: 1280, height: 720, fps: 30, bitrate: 2500 * 1000) ?? false
            let a = rtmpCamera?.prepareAudio() ?? false
            isReady.value = KotlinBoolean(bool: v && a)
        }
    }

    func startStreaming() async throws {
        await MainActor.run { rtmpCamera?.startStream(endpoint: endpoint) }
    }

    func stopStreaming() async throws {
        await MainActor.run {
            rtmpCamera?.stopStream()
            isStreaming.value = KotlinBoolean(bool: false)
        }
    }

    func providePreviewView() -> Any {
        if let existing = self.previewView { return existing }
        
        let metalView = MetalView(frame: CGRect(x: 0, y: 0, width: 1280, height: 720))
        metalView.transform = CGAffineTransform(rotationAngle: .pi)
        self.previewView = metalView
        
        overlayContainer.alpha = 1.0
        overlayContainer.backgroundColor = .clear
        
        let controller = UIApplication.shared.windows.first?.rootViewController
        let hiddenHost = UIView(frame: CGRect(x: -2000, y: -2000, width: 1280, height: 720))
        hiddenHost.addSubview(overlayContainer)
        controller?.view.addSubview(hiddenHost)
        
        self.rtmpCamera = RtmpCamera(view: metalView, connectChecker: self)
        self.rtmpCamera?.startPreview(width: 1280, height: 720)
        return metalView
    }

    // MARK: - Overlay Management
    func addOverlayFromBytes(imageBytes: KotlinByteArray, overlayType: ComposeApp.OverlayType, overlayPosition: ComposeApp.OverlayPosition, name: String) {
        Task(priority: .userInitiated) {
            let data = self.dataFromKotlinBytes(imageBytes)
            let uiImage = self.imageFromData(data)
            
            await MainActor.run {
                if let existingView = self.overlayViews[name] {
                    existingView.removeFromSuperview()
                }

                if !self.appliedOverlays.contains(where: { $0.name == name }) {
                    let newLayer = OverlayLayer(id: 0, imageBytes: imageBytes, type: overlayType, position: overlayPosition, name: name)
                    self.appliedOverlays.append(newLayer)
                }
                
                let logoView = UIImageView(image: uiImage)
                logoView.contentMode = .scaleAspectFit
                
                if let count = uiImage?.images?.count, count > 1 {
                    logoView.startAnimating()
                }
                
                let canvasH: CGFloat = 720
                let logoHeight = (overlayPosition == .fullScreen) ? canvasH : canvasH * 0.25
                let logoWidth = (uiImage != nil) ? (uiImage!.size.width / uiImage!.size.height) * logoHeight : 200
                
                logoView.frame = self.calculateRect(forWidth: logoWidth, height: logoHeight, position: overlayPosition)
                
                self.overlayContainer.addSubview(logoView)
                self.overlayViews[name] = logoView
                
                self.overlayContainer.setNeedsLayout()
                self.overlayContainer.layoutIfNeeded()
                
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
        let canvasW: CGFloat = 1280
        let canvasH: CGFloat = 720
        
        let centerX = (canvasW - w) / 2
        let centerY = (canvasH - h) / 2
        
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
        
        case .center:      return CGRect(x: centerX, y: centerY, width: w, height: h)
        default:           return CGRect(x: centerX, y: centerY, width: w, height: h)
        }
    }

    func clearOverlays() {
        appliedOverlays.removeAll()
        overlayViews.values.forEach { $0.removeFromSuperview() }
        overlayViews.removeAll()
    }

    private func dataFromKotlinBytes(_ bytes: KotlinByteArray) -> Data {
        let count = Int(bytes.size)
        var data = Data(count: count)
        data.withUnsafeMutableBytes { (ptr: UnsafeMutableRawBufferPointer) in
            let basePtr = ptr.baseAddress?.assumingMemoryBound(to: Int8.self)
            for i in 0..<count {
                basePtr?[i] = bytes.get(index: Int32(i))
            }
        }
        return data
    }

    private func imageFromData(_ data: Data) -> UIImage? {
        guard let source = CGImageSourceCreateWithData(data as CFData, nil) else { return UIImage(data: data) }
        let count = CGImageSourceGetCount(source)
        if count <= 1 { return UIImage(data: data) }

        var images: [UIImage] = []
        var duration: Double = 0
        for i in 0..<count {
            if let cgImage = CGImageSourceCreateImageAtIndex(source, i, nil) {
                images.append(UIImage(cgImage: cgImage))
                let properties = CGImageSourceCopyPropertiesAtIndex(source, i, nil) as? [String: Any]
                let gifDict = properties?[kCGImagePropertyGIFDictionary as String] as? [String: Any]
                let frameDuration = gifDict?[kCGImagePropertyGIFDelayTime as String] as? Double ?? 0.1
                duration += frameDuration
            }
        }
        return UIImage.animatedImage(with: images, duration: duration)
    }

    // MARK: - Required Boilerplate
    func setVideoDevice(deviceId: String) {}
    func setAudioDevice(deviceId: String) {}
    func setStreamEndpoint(uriString: String) { self.endpoint = uriString }
    func switchCamera() { rtmpCamera?.switchCamera() }
    func stopPreview() { rtmpCamera?.stopPreview() }
    func getAppliedOverlays() -> [OverlayLayer] { return appliedOverlays }
    
    func reapplyOverlays() {
        let current = appliedOverlays
        overlayViews.values.forEach { $0.removeFromSuperview() }
        overlayViews.removeAll()
        current.forEach {
            addOverlayFromBytes(imageBytes: $0.imageBytes, overlayType: $0.type, overlayPosition: $0.position, name: $0.name)
        }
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
