package kdg.be.teamxiv.fourteenstreams.data.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dev.icerock.moko.permissions.PermissionsController
import kdg.be.teamxiv.fourteenstreams.data.dataStore.createDataStore
import kdg.be.teamxiv.fourteenstreams.manager.streamer.AndroidStreamer
import kdg.be.teamxiv.fourteenstreams.manager.AudioAnalyzer
import kdg.be.teamxiv.fourteenstreams.manager.DeviceManager
import kdg.be.teamxiv.fourteenstreams.manager.HardwareMonitor
import kdg.be.teamxiv.fourteenstreams.manager.OverlayFileStorage
import kdg.be.teamxiv.fourteenstreams.manager.streamer.AndroidStreamDeviceManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.AndroidStreamOverlayManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.AndroidStreamStatManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamDeviceManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamOverlayManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamStatManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.Streamer
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamerContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/**
 * A Koin module that provides Android-specific implementations for platform-agnostic interfaces.
 * This module includes definitions for data storage, stream management, hardware monitoring, and permissions.
 */
actual val platformModule = module {
    single<DataStore<Preferences>> { createDataStore(context = get()) }
    singleOf(::OverlayFileStorage)
    single { CoroutineScope(Dispatchers.Main + SupervisorJob()) }
    single { StreamerContext(scope= get() ) }

    single<StreamStatManager>{ AndroidStreamStatManager(streamerContext= get()) }
    single<StreamOverlayManager>{ AndroidStreamOverlayManager(streamerContext = get()) }

    single<Streamer> {
        AndroidStreamer(
            get(),
            get(),
            get(),
            get(),
            get(),
            get()
        )
    }

    single<StreamDeviceManager>{
        AndroidStreamDeviceManager(get(),get(),get(),get())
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
