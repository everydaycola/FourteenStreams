package kdg.be.teamxiv.fourteenstreams.dataStore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kdg.be.teamxiv.fourteenstreams.config.BuildKonfig
import kdg.be.teamxiv.fourteenstreams.domain.OverlayLayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SettingsRepository(
    val dataStore: DataStore<Preferences>,
): BaseSettings(dataStore){
    val protocols = listOf("RTMP", "SRT")

    val selectedProtocol: Flow<String> =
        getPreference(PROTOCOL_KEY, "RTMP")

    val currentStreamKey: Flow<String> =
        getPreference(STREAM_KEY, BuildKonfig.STREAM_URI)

    val showHardwareStats: Flow<Boolean> =
        getPreference(SHOW_STATS_KEY, false)

    suspend fun saveProtocol(protocol: String) = savePreference(PROTOCOL_KEY, protocol)
    suspend fun saveStreamKey(key: String) = savePreference(STREAM_KEY, key)

    suspend fun toggleHardwareStats(show: Boolean) =
        savePreference(SHOW_STATS_KEY, show)

    val overlays: Flow<List<OverlayLayer>> = dataStore.data
        .map { preferences ->
            val json = preferences[OVERLAYS_KEY] ?: "[]"
            try {
                Json.decodeFromString<List<OverlayLayer>>(json)
            } catch (e: Exception) {
                emptyList()
            }
        }

    suspend fun saveOverlays(overlays: List<OverlayLayer>) {
        val json = Json.encodeToString(overlays)
        dataStore.edit { it[OVERLAYS_KEY] = json }
    }
}