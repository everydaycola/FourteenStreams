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
    private let notificationManager: NotificationManager
    
    init(streamerContext: SwiftStreamerContext, notificationManager: NotificationManager) {
        self.streamerContext = streamerContext
        self.notificationManager = notificationManager
    }
    
    func setVideoDevice(deviceId: String) {}
    func setAudioDevice(deviceId: String) {}
    
    func switchCamera() {
        if self.streamerContext.isStreaming.value.boolValue {
            Task { try? await self.notificationManager.sendNotification(message: "Cannot switch camera while streaming.", durationMs: 3000) }
        } else {
            if let camera = self.streamerContext.rtmpCamera as? RtmpCamera {
                            camera.switchCamera()
            }
        }
    }
}
