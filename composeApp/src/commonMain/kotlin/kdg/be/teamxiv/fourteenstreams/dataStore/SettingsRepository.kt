package kdg.be.teamxiv.fourteenstreams.dataStore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kdg.be.teamxiv.fourteenstreams.config.BuildKonfig
import kotlinx.coroutines.flow.Flow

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
}