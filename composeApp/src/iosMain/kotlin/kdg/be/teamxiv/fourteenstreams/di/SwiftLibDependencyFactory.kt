package kdg.be.teamxiv.fourteenstreams.di

import kdg.be.teamxiv.fourteenstreams.manager.IosStreamer

interface SwiftLibDependencyFactory{
    fun provideStreamEncoder(): IosStreamer
}

object SwiftDependencyProvider {
    lateinit var factory: SwiftLibDependencyFactory
}