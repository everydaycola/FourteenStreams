//
//  SwiftStreamStatManager.swift
//  iosApp
//
//  Created by kdgitlab on 15/03/2026.
//
import Foundation
import ComposeApp
import RootEncoder
import UIKit
import MetalKit
import ImageIO
import AVFoundation

class SwiftStreamOverlayManager :NSObject, StreamOverlayManager{
    private let streamerContext: SwiftStreamerContext
    
    init(streamerContext: SwiftStreamerContext) {
        self.streamerContext = streamerContext
    }
    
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
    
    func clearOverlays() {
        appliedOverlays.removeAll()
        overlayViews.values.forEach { $0.removeFromSuperview() }
        overlayViews.removeAll()
    }
    
    func getAppliedOverlays() -> [OverlayLayer] { return appliedOverlays }
    
    func reapplyOverlays() {
        let current = appliedOverlays
        overlayViews.values.forEach { $0.removeFromSuperview() }
        overlayViews.removeAll()
        isFilterApplied = false
        current.forEach { addOverlayFromBytes(imageBytes: $0.imageBytes, overlayType: $0.type, overlayPosition: $0.position, name: $0.name) }
    }
    
    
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
