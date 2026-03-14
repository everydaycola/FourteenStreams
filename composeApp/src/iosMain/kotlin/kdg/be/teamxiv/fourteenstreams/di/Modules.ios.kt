package kdg.be.teamxiv.fourteenstreams.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dev.icerock.moko.permissions.ios.PermissionsController
import dev.icerock.moko.permissions.ios.PermissionsControllerProtocol
import kdg.be.teamxiv.fourteenstreams.manager.AudioAnalyzer
import kdg.be.teamxiv.fourteenstreams.manager.DeviceManager
import kdg.be.teamxiv.fourteenstreams.manager.OverlayFileStorage
import kdg.be.teamxiv.fourteenstreams.manager.HardwareMonitor
import kdg.be.teamxiv.fourteenstreams.manager.NotificationManager
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import org.koin.core.module.dsl.singleOf
import kdg.be.teamxiv.fourteenstreams.dataStore.createDataStore
import org.koin.dsl.module

actual val platformModule = module {
    single<DataStore<Preferences>> { createDataStore() }
    singleOf(::OverlayFileStorage)
    singleOf(::AudioAnalyzer)
    single<Streamer>{
        SwiftDependencyProvider.factory.provideStreamEncoder(audioAnalyzer = get())
    }
    singleOf(::NotificationManager)
    singleOf(::DeviceManager)
    singleOf(::HardwareMonitor)
    single<PermissionsControllerProtocol> { PermissionsController() }
}