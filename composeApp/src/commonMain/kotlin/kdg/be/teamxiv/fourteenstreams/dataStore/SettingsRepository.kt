package kdg.be.teamxiv.fourteenstreams.dataStore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kdg.be.teamxiv.fourteenstreams.domain.StreamingProtocol
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

class SettingsRepository(
    private val streamer: Streamer,
    private val dataStore: DataStore<Preferences>,
) {
    private val PROTOCOL_KEY = stringPreferencesKey("stream_protocol")

    val protocols = listOf("RTMP", "SRT")

    val selectedProtocol: Flow<String> = dataStore.data
        .map { preferences -> preferences[PROTOCOL_KEY] ?: "RTMP" }
        .onEach { protocol ->
            streamer.streamingProtocol = StreamingProtocol.valueOf(protocol)
        }

    suspend fun saveProtocol(protocol: String) {
        dataStore.edit { it[PROTOCOL_KEY] = protocol }
        streamer.streamingProtocol = StreamingProtocol.valueOf(protocol)
    }
}