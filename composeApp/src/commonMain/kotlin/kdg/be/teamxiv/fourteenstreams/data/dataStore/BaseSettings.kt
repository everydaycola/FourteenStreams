package kdg.be.teamxiv.fourteenstreams.data.dataStore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Base class for managing DataStore preferences.
 * Provides common keys and helper methods for reading and writing preferences.
 */
abstract class BaseSettings(private val dataStore: DataStore<Preferences>) {
    /** Key for the selected streaming protocol. */
    protected val PROTOCOL_KEY = stringPreferencesKey("stream_protocol")
    /** Key for the current stream endpoint or key. */
    protected val STREAM_KEY = stringPreferencesKey("stream_key")
    /** Key for toggling the visibility of hardware statistics. */
    protected val SHOW_STATS_KEY = booleanPreferencesKey("hardware_stats_showing")
    /** Key for the JSON representation of applied overlays. */
    protected val OVERLAYS_KEY = stringPreferencesKey("overlays_json")

    /**
     * Retrieves a preference as a [Flow].
     * @param key The preference key to retrieve.
     * @param defaultValue The value to return if the key is not set.
     */
    protected fun <T> getPreference(key: Preferences.Key<T>, defaultValue: T): Flow<T> =
        dataStore.data.map { it[key] ?: defaultValue }

    /**
     * Saves a preference value.
     * @param key The preference key to update.
     * @param value The new value to store.
     */
    protected suspend fun <T> savePreference(key: Preferences.Key<T>, value: T) {
        dataStore.edit { it[key] = value }
    }
}