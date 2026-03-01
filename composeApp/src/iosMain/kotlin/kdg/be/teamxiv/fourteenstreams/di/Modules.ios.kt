package kdg.be.teamxiv.fourteenstreams.di

import dev.icerock.moko.permissions.ios.PermissionsController
import dev.icerock.moko.permissions.ios.PermissionsControllerProtocol
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import org.koin.dsl.module

actual val platformModule = module {
    single<Streamer>{
        SwiftDependencyProvider.factory.provideStreamEncoder()
    }
    single<PermissionsControllerProtocol> { PermissionsController() }
}