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

class SwiftStreamStatManager :NSObject, StreamDeviceManager{
    private let streamerContext: SwiftStreamerContext
    
    init(streamerContext: SwiftStreamerContext) {
        self.streamerContext = streamerContext
    }

    
    
}
