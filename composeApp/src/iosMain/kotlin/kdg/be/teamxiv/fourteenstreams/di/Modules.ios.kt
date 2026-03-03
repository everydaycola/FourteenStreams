package kdg.be.teamxiv.fourteenstreams.di

import dev.icerock.moko.permissions.ios.PermissionsController
import kdg.be.teamxiv.fourteenstreams.manager.DeviceManager
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

actual val platformModule = module {
    single { PermissionsController() }
    singleOf(::DeviceManager)
}