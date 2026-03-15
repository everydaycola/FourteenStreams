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

class SwiftStreamStatManager :NSObject, StreamStatManager{
    private let streamerContext: SwiftStreamerContext
    
    init(streamerContext: SwiftStreamerContext) {
        self.streamerContext = streamerContext
    }
    
    func getDroppedAudioFrames() -> Int64 { return 0 }
    func getDroppedVideoFrames() -> Int64 { return 0 }

    func getStreamUptime() -> Int64 {
        guard let start = streamerContext.startTime else { return 0 }
        return Int64(Date().timeIntervalSince(start) * 1000)
    }
    
    
}
