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
    private var overlayViews: [String: UIImageView] = [:]
    private var isFilterApplied = false

    // Single container for all overlays to minimize "Snapshot" overhead
    private let overlayContainer: UIView = {
        let view = UIView(frame: CGRect(x: 0, y: 0, width: 1280, height: 720))
        view.backgroundColor = .clear
        view.clipsToBounds = true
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
        await MainActor.run {
            rtmpCamera?.stopStream()
            isStreaming.value = KotlinBoolean(bool: false)
        }
    }

    func providePreviewView() -> Any {
        if let existing = self.previewView { return existing }
        
        let metalView = MetalView(frame: CGRect(x: 0, y: 0, width: 1280, height: 720))
        // Standardizing rotation
        metalView.transform = CGAffineTransform(rotationAngle: .pi)
        self.previewView = metalView
        
        // Host the overlay container in the UI tree so ViewFilterRender can capture it
        let host = UIView(frame: CGRect(x: -1, y: -1, width: 1, height: 1))
        host.alpha = 0.01 // Nearly invisible but technically "on screen"
        host.isUserInteractionEnabled = false
        host.addSubview(overlayContainer)
        metalView.addSubview(host)
        
        self.rtmpCamera = RtmpCamera(view: metalView, connectChecker: self)
        self.rtmpCamera?.startPreview(width: 1280, height: 720)
        return metalView
    }

    // MARK: - Overlay Management
    func addOverlayFromBytes(imageBytes: KotlinByteArray, overlayType: ComposeApp.OverlayType, overlayPosition: ComposeApp.OverlayPosition, name: String) {
        
        // Step 1: Process bytes on a background Task to prevent UI stutter
        Task(priority: .userInitiated) {
            guard let uiImage = self.imageFromKotlinBytes(imageBytes) else { return }
            
            // Step 2: Update UI and Filters on the Main Thread
            await MainActor.run {
                if !self.appliedOverlays.contains(where: { $0.name == name }) {
                    let newLayer = OverlayLayer(id: 0, imageBytes: imageBytes, type: overlayType, position: overlayPosition, name: name)
                    self.appliedOverlays.append(newLayer)
                }

                // Remove previous version if updating
                self.overlayViews[name]?.removeFromSuperview()
                
                let logoView = UIImageView(image: uiImage)
                logoView.contentMode = .scaleAspectFit
                
                let canvasH: CGFloat = 720
                let logoHeight = (overlayPosition == .fullScreen) ? canvasH : canvasH * 0.20
                let logoWidth = (uiImage.size.width / uiImage.size.height) * logoHeight
                
                logoView.frame = self.calculateRect(forWidth: logoWidth, height: logoHeight, position: overlayPosition)
                
                self.overlayContainer.addSubview(logoView)
                self.overlayViews[name] = logoView
                
                // Step 3: Only add the filter once.
                // Once applied, the Encoder monitors the view for any changes automatically.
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
        overlayViews.values.forEach { $0.removeFromSuperview() }
        overlayViews.removeAll()
        // We leave the filter attached to overlayContainer; it's now just rendering transparency.
    }

    private func imageFromKotlinBytes(_ bytes: KotlinByteArray) -> UIImage? {
        let count = Int(bytes.size)
        var data = Data(count: count)
        data.withUnsafeMutableBytes { (ptr: UnsafeMutableRawBufferPointer) in
            let basePtr = ptr.baseAddress?.assumingMemoryBound(to: UInt8.self)
            for i in 0..<count {
                basePtr?[i] = UInt8(bitPattern: bytes.get(index: Int32(i)))
            }
        }
        return UIImage(data: data)
    }

    // MARK: - Required Boilerplate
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
    
    func getStreamUptime() -> Int64 {
        return Int64((startTime != nil) ? Date().timeIntervalSince(startTime!) * 1000 : 0)
    }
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
