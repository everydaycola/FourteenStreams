package kdg.be.teamxiv.fourteenstreams.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kdg.be.teamxiv.fourteenstreams.data.dataStore.SettingsRepository
import kdg.be.teamxiv.fourteenstreams.domain.OverlayLayer
import kdg.be.teamxiv.fourteenstreams.domain.OverlayMetadata
import kdg.be.teamxiv.fourteenstreams.domain.OverlayPosition
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kdg.be.teamxiv.fourteenstreams.manager.OverlayFileStorage
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamOverlayManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * [ViewModel] responsible for managing the state and configuration of stream overlays.
 * It handles loading, adding and removing overlay layers, as well as persisting
 * these changes to local storage.
 */
class OverlayViewModel(
    private val streamOverlayManager: StreamOverlayManager,
    private val repository: SettingsRepository,
    private val fileStorage: OverlayFileStorage
) : ViewModel() {
    private val _layers = MutableStateFlow<List<OverlayLayer>>(emptyList())
    val layers: StateFlow<List<OverlayLayer>> = _layers.asStateFlow()

    private var initialLayers: List<OverlayLayer> = emptyList()

    init {
        viewModelScope.launch {
            repository.overlays.first().let { metadataList ->
                val loadedLayers = if (metadataList.isEmpty()) {
                    val streamerOverlays = streamOverlayManager.getAppliedOverlays()
                    streamerOverlays.map { it.copy() }
                } else {
                    metadataList.mapNotNull { metadata ->
                        val bytes = fileStorage.loadOverlay(metadata.fileName)
                        if (bytes != null) {
                            OverlayLayer(
                                id = metadata.id,
                                imageBytes = bytes,
                                type = metadata.type,
                                position = metadata.position,
                                name = metadata.name
                            )
                        } else {
                            null
                        }
                    }
                }
                _layers.value = loadedLayers
                initialLayers = loadedLayers.map { it.copy() }
            }
        }
    }

    fun addLayer(name: String, imageBytes: ByteArray) {
        viewModelScope.launch {
            val newId = (_layers.value.maxOfOrNull { it.id } ?: -1) + 1
            fileStorage.saveOverlay(newId, imageBytes)
            val isGif = imageBytes.size >= 3 &&
                    imageBytes[0] == 'G'.code.toByte() &&
                    imageBytes[1] == 'I'.code.toByte() &&
                    imageBytes[2] == 'F'.code.toByte()

            val type = if (isGif || name.endsWith(".gif", ignoreCase = true)) {
                OverlayType.GIF
            } else {
                OverlayType.STATIC
            }

            val newLayer = OverlayLayer(
                id = newId,
                imageBytes = imageBytes,
                type = type,
                position = OverlayPosition.TOP_LEFT,
                name = name
            )
            _layers.value += newLayer
        }
    }

    fun removeLayer(layerId: Int) {
        val layerToRemove = _layers.value.find { it.id == layerId }
        _layers.value = _layers.value.filter { it.id != layerId }
        viewModelScope.launch {
            layerToRemove?.let {
                fileStorage.deleteOverlay("overlay_${it.id}.bin")
            }
        }
    }

    fun updateLayerPosition(layerId: Int, newPosition: OverlayPosition) {
        _layers.value = _layers.value.map {
            if (it.id == layerId) it.copy(position = newPosition) else it
        }
    }

    fun reorderLayers(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex || fromIndex !in _layers.value.indices || toIndex !in _layers.value.indices) return
        val newList = _layers.value.toMutableList()
        val item = newList.removeAt(fromIndex)
        newList.add(toIndex, item)
        _layers.value = newList
    }

    fun hasChanges(): Boolean {
        if (_layers.value.size != initialLayers.size) return true
        return _layers.value != initialLayers
    }

    fun applyChanges() {
        val currentLayers = _layers.value
        streamOverlayManager.clearOverlays()
        currentLayers.forEach { layer ->
            streamOverlayManager.addOverlayFromBytes(
                imageBytes = layer.imageBytes,
                overlayType = layer.type,
                overlayPosition = layer.position,
                name = layer.name
            )
        }
        streamOverlayManager.reapplyOverlays()
        viewModelScope.launch {
            val metadataList = currentLayers.map { layer ->
                OverlayMetadata(
                    id = layer.id,
                    type = layer.type,
                    position = layer.position,
                    name = layer.name,
                    fileName = "overlay_${layer.id}.bin"
                )
            }
            repository.saveOverlays(metadataList)
        }
        initialLayers = currentLayers.map { it.copy() }
    }

    fun discardChanges() {
        _layers.value = initialLayers
    }
}
