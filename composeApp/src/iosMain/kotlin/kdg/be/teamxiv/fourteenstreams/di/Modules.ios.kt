package kdg.be.teamxiv.fourteenstreams.di
import dev.icerock.moko.permissions.ios.PermissionsController
import dev.icerock.moko.permissions.ios.PermissionsControllerProtocol
import kdg.be.teamxiv.fourteenstreams.manager.AudioAnalyzer
import kdg.be.teamxiv.fourteenstreams.manager.DeviceManager
import kdg.be.teamxiv.fourteenstreams.manager.HardwareMonitor
import kdg.be.teamxiv.fourteenstreams.manager.NotificationManager
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

actual val platformModule = module {
    singleOf(::Streamer)
    singleOf(::NotificationManager)
    singleOf(::AudioAnalyzer)
    singleOf(::DeviceManager)
    singleOf(::HardwareMonitor)
    single<PermissionsControllerProtocol> { PermissionsController() }
}