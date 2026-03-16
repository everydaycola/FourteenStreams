package kdg.be.teamxiv.fourteenstreams.data.dataStore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

abstract class BaseSettings(private val dataStore: DataStore<Preferences>) {
    protected val PROTOCOL_KEY = stringPreferencesKey("stream_protocol")
    protected val STREAM_KEY = stringPreferencesKey("stream_key")
    protected val SHOW_STATS_KEY = booleanPreferencesKey("hardware_stats_showing")
    protected val OVERLAYS_KEY = stringPreferencesKey("overlays_json")

    protected fun <T> getPreference(key: Preferences.Key<T>, defaultValue: T): Flow<T> =
        dataStore.data.map { it[key] ?: defaultValue }

    protected suspend fun <T> savePreference(key: Preferences.Key<T>, value: T) {
        dataStore.edit { it[key] = value }
    }
}