package kdg.be.teamxiv.fourteenstreams.di

import dev.icerock.moko.permissions.ios.PermissionsController
import dev.icerock.moko.permissions.ios.PermissionsControllerProtocol
import org.koin.dsl.module

actual val platformModule = module {
    single<PermissionsControllerProtocol> { PermissionsController() }
}