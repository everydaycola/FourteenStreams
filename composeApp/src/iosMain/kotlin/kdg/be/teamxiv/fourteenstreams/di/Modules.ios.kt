package kdg.be.teamxiv.fourteenstreams.di

import dev.icerock.moko.permissions.ios.PermissionsController
import org.koin.dsl.module

actual val platformModule = module {
    single { PermissionsController() }
}