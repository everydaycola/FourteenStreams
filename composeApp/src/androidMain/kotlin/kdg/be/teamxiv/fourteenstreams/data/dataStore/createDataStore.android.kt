package kdg.be.teamxiv.fourteenstreams.data.dataStore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

/**
 * Creates an Android-specific [DataStore] instance.
 *
 * @param context The Android context used to locate the internal files directory.
 * @return A configured [DataStore] for storing user preferences.
 */
fun createDataStore(context: Context): DataStore<Preferences> = createDataStore(
    producePath = {
        context.filesDir.resolve(dataStoreFileName).absolutePath
    }
)
