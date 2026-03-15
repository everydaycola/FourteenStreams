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

class SwiftStreamDeviceManager :NSObject, StreamDeviceManager{
    private let streamerContext: SwiftStreamerContext
    
    init(streamerContext: SwiftStreamerContext) {
        self.streamerContext = streamerContext
    }
    
    func setVideoDevice(deviceId: String) {}
    func setAudioDevice(deviceId: String) {}
    
    func switchCamera() {
        if isStreaming.value.boolValue {
            Task { try? await self.notificationManager.sendNotification(message: "Cannot switch camera while streaming.", durationMs: 3000) }
        } else {
            rtmpCamera?.switchCamera()
        }
    }
}
