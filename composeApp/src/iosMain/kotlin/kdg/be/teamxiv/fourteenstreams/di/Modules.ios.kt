package kdg.be.teamxiv.fourteenstreams.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dev.icerock.moko.permissions.ios.PermissionsController
import kdg.be.teamxiv.fourteenstreams.dataStore.createDataStore
import org.koin.dsl.module

actual val platformModule = module {
    single { PermissionsController() }
    single<DataStore<Preferences>>{ createDataStore() }
}