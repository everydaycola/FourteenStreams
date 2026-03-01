package kdg.be.teamxiv.fourteenstreams.di

import dev.icerock.moko.permissions.ios.PermissionsController
import dev.icerock.moko.permissions.ios.PermissionsControllerProtocol
import kdg.be.teamxiv.fourteenstreams.manager.IosStreamer
import org.koin.dsl.module

actual val platformModule = module {
    single<IosStreamer>{
        SwiftDependencyProvider.factory.provideStreamEncoder()
    }
    single<PermissionsControllerProtocol> { PermissionsController() }
}