package kdg.be.teamxiv.fourteenstreams.data.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dev.icerock.moko.permissions.ios.PermissionsController
import dev.icerock.moko.permissions.ios.PermissionsControllerProtocol
import kdg.be.teamxiv.fourteenstreams.manager.AudioAnalyzer
import kdg.be.teamxiv.fourteenstreams.manager.DeviceManager
import kdg.be.teamxiv.fourteenstreams.manager.OverlayFileStorage
import kdg.be.teamxiv.fourteenstreams.manager.HardwareMonitor
import org.koin.core.module.dsl.singleOf
import kdg.be.teamxiv.fourteenstreams.data.dataStore.createDataStore
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamDeviceManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamOverlayManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamStatManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.Streamer
import kdg.be.teamxiv.fourteenstreams.manager.streamer.SwiftStreamerContext
import org.koin.dsl.module

/**
 * A Koin module that provides iOS-specific implementations for platform-agnostic interfaces.
 * Many dependencies are fulfilled by delegating to a [SwiftDependencyProvider], which bridges
 * Kotlin with the native Swift implementation.
 */
actual val platformModule = module {
    single<DataStore<Preferences>> { createDataStore() }
    singleOf(::OverlayFileStorage)
    singleOf(::AudioAnalyzer)
    single { SwiftStreamerContext() }
    single<StreamOverlayManager>{
        SwiftDependencyProvider.factory.provideOverlayManager(streamerContext=get())
    }
    single<StreamDeviceManager>{
        SwiftDependencyProvider.factory.provideStreamDeviceManager(streamerContext = get(), notificationManager = get())
    }
    single<StreamStatManager>{
        SwiftDependencyProvider.factory.provideStreamStatManager(streamerContext = get())
    }
    single<Streamer>{
        SwiftDependencyProvider.factory.provideStreamEncoder(streamerContext = get(),audioAnalyzer = get(), repository = get(),notificationManager = get(), overlayManager = get())
    }
    singleOf(::DeviceManager)
    singleOf(::HardwareMonitor)
    single<PermissionsControllerProtocol> { PermissionsController() }
}