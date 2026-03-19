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

/**
 * Native Swift implementation of the `StreamDeviceManager` interface.
 * This class handles iOS-specific hardware device management for the streaming session.
 */
class SwiftStreamDeviceManager : NSObject, StreamDeviceManager {
    private let streamerContext: SwiftStreamerContext
    private let notificationManager: NotificationManager
    
    init(streamerContext: SwiftStreamerContext, notificationManager: NotificationManager) {
        self.streamerContext = streamerContext
        self.notificationManager = notificationManager
    }
    
    /**
     * Currently not implemented on iOS.
     */
    func setVideoDevice(deviceId: String) {}

    /**
     * Currently not implemented on iOS.
     */
    func setAudioDevice(deviceId: String) {}
    
    /**
     * Toggles between the front and back cameras.
     * Displays a notification if the user attempts to switch cameras while a stream is live.
     */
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
