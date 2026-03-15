package kdg.be.teamxiv.fourteenstreams.data.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dev.icerock.moko.permissions.PermissionsController
import kdg.be.teamxiv.fourteenstreams.data.dataStore.createDataStore
import kdg.be.teamxiv.fourteenstreams.manager.AndroidStreamer
import kdg.be.teamxiv.fourteenstreams.manager.AudioAnalyzer
import kdg.be.teamxiv.fourteenstreams.manager.DeviceManager
import kdg.be.teamxiv.fourteenstreams.manager.HardwareMonitor
import kdg.be.teamxiv.fourteenstreams.manager.OverlayFileStorage
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

actual val platformModule = module{
    single<DataStore<Preferences>> { createDataStore(context = get()) }
    singleOf(::OverlayFileStorage)
    single<Streamer> {
        AndroidStreamer(
            get(),
            get(),
            get(),
            get()
        )
    }
    singleOf(::AudioAnalyzer)
    singleOf(::DeviceManager)
    single {
        HardwareMonitor(get())
    }
    single {
        PermissionsController(get())
    }
}