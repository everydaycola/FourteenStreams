package kdg.be.teamxiv.fourteenstreams.dataStore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kdg.be.teamxiv.fourteenstreams.config.BuildKonfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsRepository(
    private val dataStore: DataStore<Preferences>,
) {
    private val PROTOCOL_KEY = stringPreferencesKey("stream_protocol")
    private val STREAM_KEY = stringPreferencesKey("stream_key")
    val protocols = listOf("RTMP", "SRT")
    val selectedProtocol: Flow<String> = dataStore.data
        .map { preferences -> preferences[PROTOCOL_KEY] ?: "RTMP" }

    val currentStreamKey: Flow<String> = dataStore.data
        .map { preferences ->
            preferences[STREAM_KEY] ?: BuildKonfig.STREAM_URI
        }

    suspend fun saveProtocol(protocol: String) {
        dataStore.edit { it[PROTOCOL_KEY] = protocol }
    }
    suspend fun saveStreamKey(key: String) {
        dataStore.edit { it[STREAM_KEY] = key }
    }
}