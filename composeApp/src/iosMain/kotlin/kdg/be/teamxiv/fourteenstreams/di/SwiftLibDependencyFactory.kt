package kdg.be.teamxiv.fourteenstreams.di

import kdg.be.teamxiv.fourteenstreams.manager.AudioAnalyzer
import kdg.be.teamxiv.fourteenstreams.manager.Streamer

interface SwiftLibDependencyFactory{
    fun provideStreamEncoder(audioAnalyzer: AudioAnalyzer): Streamer
}

object SwiftDependencyProvider {
    lateinit var factory: SwiftLibDependencyFactory
}