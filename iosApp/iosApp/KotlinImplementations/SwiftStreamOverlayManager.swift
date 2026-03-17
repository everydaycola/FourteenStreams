import Foundation
import ComposeApp
import RootEncoder
import UIKit
import ImageIO

/**
 * Native Swift implementation of the `StreamOverlayManager` interface.
 * This class handles the rendering and positioning of visual overlays (images/GIFs) on the iOS stream.
 */
class SwiftStreamOverlayManager: NSObject, StreamOverlayManager {
    private let streamerContext: SwiftStreamerContext
    
    init(streamerContext: SwiftStreamerContext) {
        self.streamerContext = streamerContext
    }
    
    /**
     * Adds a new overlay to the stream by converting Kotlin bytes to a `UIImage`.
     * The overlay is added to a native `UIView` container which is then applied as a filter to the camera.
     *
     * @param imageBytes The raw image data provided by Kotlin.
     * @param overlayType Whether the overlay is a static image or a GIF.
     * @param overlayPosition The desired screen position.
     * @param name A unique identifier for the overlay.
     */
    func addOverlayFromBytes(imageBytes: KotlinByteArray, overlayType: ComposeApp.OverlayType, overlayPosition: ComposeApp.OverlayPosition, name: String) {
        Task(priority: .userInitiated) {
            let data = self.dataFromKotlinBytes(imageBytes)
            let uiImage = self.imageFromData(data)

            await MainActor.run {
                if let existingView = self.streamerContext.overlayViews[name] as? UIImageView {
                    existingView.removeFromSuperview()
                }

                let currentLayers = self.streamerContext.appliedOverlays as! [OverlayLayer]
                if !currentLayers.contains(where: { $0.name == name }) {
                    let newLayer = OverlayLayer(id: 0, imageBytes: imageBytes, type: overlayType, position: overlayPosition, name: name)
                    self.streamerContext.appliedOverlays.add(newLayer)
                }

                let logoView = UIImageView(image: uiImage)
                logoView.contentMode = .scaleAspectFit
                // Only animate if necessary; animation can cause lag in filters
                if let count = uiImage?.images?.count, count > 1 { logoView.startAnimating() }

                let (canvasW, canvasH): (CGFloat, CGFloat) = (1280, 720)
                let logoHeight = (overlayPosition == .fullScreen) ? canvasH : canvasH * 0.25
                let logoWidth = (uiImage != nil) ? (uiImage!.size.width / uiImage!.size.height) * logoHeight : 200

                logoView.frame = self.calculateRect(forWidth: logoWidth, height: logoHeight, position: overlayPosition)
                
                self.streamerContext.overlayContainer.addSubview(logoView)
                self.streamerContext.overlayViews[name] = logoView

                // PERFORMANCE OPTIMIZATION: Rasterize the container
                // This prevents the filter from re-rendering the UI tree every frame
                self.streamerContext.overlayContainer.layer.shouldRasterize = true
                self.streamerContext.overlayContainer.layer.rasterizationScale = UIScreen.main.scale

                self.applyFilterToCamera()
            }
        }
    }
    
    /**
     * Applies the overlay container view as an OpenGL/Metal filter to the active camera session.
     */
    private func applyFilterToCamera() {
        guard let camera = self.streamerContext.rtmpCamera as? RtmpCamera,
              !self.streamerContext.isFilterApplied else { return }

        let filter = ViewFilterRender(view: self.streamerContext.overlayContainer)
        filter.setScale(percentX: 100.0, percentY: 100.0)
        filter.translateTo(translation: .CENTER)
        
        camera.metalInterface.addFilter(baseFilterRender: filter)
        self.streamerContext.isFilterApplied = true
    }
    
    /**
     * Removes all overlays from the stream session and clears the UI container.
     */
    func clearOverlays() {
        self.streamerContext.appliedOverlays.removeAllObjects()
        if let views = self.streamerContext.overlayViews.allValues as? [UIImageView] {
            views.forEach { $0.removeFromSuperview() }
        }
        self.streamerContext.overlayViews.removeAllObjects()
        self.streamerContext.overlayContainer.layer.shouldRasterize = false
    }
    
    /**
     * Returns the list of overlays currently applied to the session.
     */
    func getAppliedOverlays() -> [OverlayLayer] {
        return self.streamerContext.appliedOverlays as! [OverlayLayer]
    }
    
    /**
     * Re-initializes and re-renders all overlays stored in the current session.
     */
    func reapplyOverlays() {
        let current = self.streamerContext.appliedOverlays as! [OverlayLayer]
        if let views = self.streamerContext.overlayViews.allValues as? [UIImageView] {
            views.forEach { $0.removeFromSuperview() }
        }
        self.streamerContext.overlayViews.removeAllObjects()
        self.streamerContext.isFilterApplied = false
        
        current.forEach { layer in
            addOverlayFromBytes(imageBytes: layer.imageBytes, overlayType: layer.type, overlayPosition: layer.position, name: layer.name)
        }
    }
    
    // MARK: - Helpers

    /**
     * Converts a `KotlinByteArray` to native Swift `Data`.
     */
    private func dataFromKotlinBytes(_ bytes: KotlinByteArray) -> Data {
        let count = Int(bytes.size)
        var data = Data(count: count)
        data.withUnsafeMutableBytes { ptr in
            let basePtr = ptr.baseAddress?.assumingMemoryBound(to: Int8.self)
            for i in 0..<count { basePtr?[i] = bytes.get(index: Int32(i)) }
        }
        return data
    }

    /**
     * Creates a `UIImage` from `Data`, supporting both static images and animated GIFs.
     */
    private func imageFromData(_ data: Data) -> UIImage? {
        guard let source = CGImageSourceCreateWithData(data as CFData, nil) else { return UIImage(data: data) }
        let count = CGImageSourceGetCount(source)
        if count <= 1 { return UIImage(data: data) }
        var images: [UIImage] = []
        var duration: Double = 0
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
    
    /**
     * Calculates the `CGRect` for an overlay based on its requested position and the target canvas size.
     */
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
}
