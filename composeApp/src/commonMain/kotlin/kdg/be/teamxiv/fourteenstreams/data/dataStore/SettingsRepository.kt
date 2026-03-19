package kdg.be.teamxiv.fourteenstreams.data.dataStore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kdg.be.teamxiv.fourteenstreams.config.BuildKonfig
import kdg.be.teamxiv.fourteenstreams.domain.OverlayMetadata
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

expect val platformProtocols: List<String>

/**
 * Repository class that provides access to the application settings stored in [DataStore].
 * It extends [BaseSettings] to leverage shared preference keys and helper methods.
 *
 * @property dataStore The underlying [DataStore] instance used for persistence.
 */
class SettingsRepository(
    val dataStore: DataStore<Preferences>,
) : BaseSettings(dataStore) {

    /**
     * A list of supported streaming protocols defined by each target.
     */
    val protocols = platformProtocols

    /**
     * A [Flow] of the currently selected streaming protocol. Defaults to "RTMP".
     */
    val selectedProtocol: Flow<String> =
        getPreference(PROTOCOL_KEY, "RTMP")

    /**
     * A [Flow] of the current stream URI or key. Defaults to the URI defined in [BuildKonfig].
     */
    val currentStreamKey: Flow<String> =
        getPreference(STREAM_KEY, BuildKonfig.STREAM_URI)

    /**
     * A [Flow] indicating whether the hardware statistics overlay should be shown.
     */
    val showHardwareStats: Flow<Boolean> =
        getPreference(SHOW_STATS_KEY, false)

    /**
     * Persists the selected [protocol] to the data store.
     */
    suspend fun saveProtocol(protocol: String) = savePreference(PROTOCOL_KEY, protocol)

    /**
     * Persists the current stream [key] to the data store.
     */
    suspend fun saveStreamKey(key: String) = savePreference(STREAM_KEY, key)

    /**
     * Persists the visibility state of hardware statistics.
     */
    suspend fun toggleHardwareStats(show: Boolean) =
        savePreference(SHOW_STATS_KEY, show)

    /**
     * A [Flow] of the list of [OverlayMetadata] currently saved.
     * Decodes the JSON string stored in preferences into a list of objects.
     */
    val overlays: Flow<List<OverlayMetadata>> = dataStore.data
        .map { preferences ->
            val json = preferences[OVERLAYS_KEY] ?: "[]"
            try {
                val metadata = Json.decodeFromString<List<OverlayMetadata>>(json)
                metadata
            } catch (_: Exception) {
                emptyList()
            }
        }

    /**
     * Persists a list of [overlays] by encoding them into a JSON string and saving it to preferences.
     */
    suspend fun saveOverlays(overlays: List<OverlayMetadata>) {
        val json = Json.encodeToString(overlays)
        dataStore.edit { it[OVERLAYS_KEY] = json }
    }
}