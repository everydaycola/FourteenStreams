package kdg.be.teamxiv.fourteenstreams.data.dataStore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath

/**
 * Factory function to create a [DataStore] instance using a platform-specific path.
 *
 * @param producePath A lambda that returns the absolute path where the DataStore file should be created.
 * @return A configured [DataStore] instance.
 */
fun createDataStore(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        produceFile = { producePath().toPath() }
    )

/**
 * The default filename used for the streaming settings DataStore.
 */
internal const val dataStoreFileName = "stream.settings.preferences_pb"
