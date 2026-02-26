package kdg.be.teamxiv.fourteenstreams.di

import dev.icerock.moko.permissions.PermissionsController
import kdg.be.teamxiv.fourteenstreams.manager.AudioAnalyzer
import kdg.be.teamxiv.fourteenstreams.manager.HardwareMonitor
import kdg.be.teamxiv.fourteenstreams.manager.NotificationManager
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

actual val platformModule = module {
    singleOf(::Streamer)
    singleOf(::NotificationManager)
    singleOf(::AudioAnalyzer)
    single {
        HardwareMonitor(get())
    }
    single {
        PermissionsController(get())
    }
}