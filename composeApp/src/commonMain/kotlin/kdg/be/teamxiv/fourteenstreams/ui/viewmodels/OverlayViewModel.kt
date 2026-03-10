package kdg.be.teamxiv.fourteenstreams.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kdg.be.teamxiv.fourteenstreams.dataStore.SettingsRepository
import kdg.be.teamxiv.fourteenstreams.domain.OverlayLayer
import kdg.be.teamxiv.fourteenstreams.domain.OverlayPosition
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class OverlayViewModel(
    private val streamer: Streamer,
    private val repository: SettingsRepository
) : ViewModel() {
    private val _layers = MutableStateFlow<List<OverlayLayer>>(streamer.getAppliedOverlays())
    val layers: StateFlow<List<OverlayLayer>> = _layers.asStateFlow()

    private var initialLayers: List<OverlayLayer> = streamer.getAppliedOverlays()

    fun setInitialLayers(layers: List<OverlayLayer>) {
        _layers.value = layers
        initialLayers = layers
    }

    fun addLayer(name: String, imageBytes: ByteArray) {
        val newId = (_layers.value.maxOfOrNull { it.id } ?: -1) + 1
        val type = if (name.endsWith(".gif", ignoreCase = true)) OverlayType.GIF else OverlayType.STATIC
        val newLayer = OverlayLayer(
            id = newId,
            imageBytes = imageBytes,
            type = type,
            position = OverlayPosition.TOP_LEFT,
            name = name
        )
        _layers.value += newLayer
    }

    fun removeLayer(layerId: Int) {
        _layers.value = _layers.value.filter { it.id != layerId }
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
        streamer.clearOverlays()
        val currentLayers = _layers.value
        currentLayers.forEach { layer ->
            streamer.addOverlayFromBytes(
                imageBytes = layer.imageBytes,
                overlayType = layer.type,
                overlayPosition = layer.position
            )
        }
        viewModelScope.launch {
            repository.saveOverlays(currentLayers)
        }
        initialLayers = streamer.getAppliedOverlays()
        _layers.value = initialLayers
    }

    fun discardChanges() {
        _layers.value = initialLayers
    }
}
