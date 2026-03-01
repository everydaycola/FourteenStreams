package kdg.be.teamxiv.fourteenstreams.di

import dev.icerock.moko.permissions.ios.PermissionsController
import dev.icerock.moko.permissions.ios.PermissionsControllerProtocol
import kdg.be.teamxiv.fourteenstreams.manager.AudioAnalyzer
import kdg.be.teamxiv.fourteenstreams.manager.NotificationManager
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

actual val platformModule = module {
    singleOf(::NotificationManager)
    singleOf(::AudioAnalyzer)
    single<Streamer>{
        SwiftDependencyProvider.factory.provideStreamEncoder()
    }
    single<PermissionsControllerProtocol> { PermissionsController() }
}