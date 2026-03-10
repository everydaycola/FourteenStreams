package kdg.be.teamxiv.fourteenstreams.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dev.icerock.moko.permissions.ios.PermissionsController
import kdg.be.teamxiv.fourteenstreams.dataStore.createDataStore
import kdg.be.teamxiv.fourteenstreams.manager.DeviceManager
import kdg.be.teamxiv.fourteenstreams.manager.OverlayFileStorage
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

actual val platformModule = module {
    single { PermissionsController() }
    single<DataStore<Preferences>>{ createDataStore() }
    singleOf(::OverlayFileStorage)
    singleOf(::DeviceManager)
}