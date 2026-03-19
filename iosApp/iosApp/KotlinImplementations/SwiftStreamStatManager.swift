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
 * Native Swift implementation of the `StreamStatManager` interface.
 * This class provides real-time statistics for the iOS streaming session.
 */
class SwiftStreamStatManager : NSObject, StreamStatManager {
    private let streamerContext: SwiftStreamerContext
    
    init(streamerContext: SwiftStreamerContext) {
        self.streamerContext = streamerContext
    }
    
    /**
     * Retrieves the count of dropped audio frames.
     * Currently returns 0 as it's not implemented for the current iOS encoder.
     */
    func getDroppedAudioFrames() -> Int64 { return 0 }

    /**
     * Retrieves the count of dropped video frames.
     * Currently returns 0 as it's not implemented for the current iOS encoder.
     */
    func getDroppedVideoFrames() -> Int64 { return 0 }

    /**
     * Calculates the total time the stream has been live.
     *
     * @return Uptime in milliseconds.
     */
    func getStreamUptime() -> Int64 {
        guard let start = streamerContext.startTime else { return 0 }
        return Int64(Date().timeIntervalSince(start) * 1000)
    }


}
