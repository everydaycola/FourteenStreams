package kdg.be.teamxiv.fourteenstreams.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionState
import dev.icerock.moko.permissions.PermissionsController
import kdg.be.teamxiv.fourteenstreams.config.BuildKonfig
import kdg.be.teamxiv.fourteenstreams.dataStore.SettingsRepository
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    val controller: PermissionsController,
    private val repository: SettingsRepository,
    private val streamer: Streamer
) : ViewModel() {
    private val _isCameraGranted = MutableStateFlow(false)
    val isCameraGranted: StateFlow<Boolean> = _isCameraGranted.asStateFlow()
    val streamKey: StateFlow<String> = repository.currentStreamKey
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = BuildKonfig.STREAM_URI
        )
    val protocols = repository.protocols
    val selectedProtocol: StateFlow<String> = repository.selectedProtocol
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "RTMP"
        )


    init {
        checkPermissions()
        loadAndApplyOverlays()
    }

    private fun loadAndApplyOverlays() {
        viewModelScope.launch {
            repository.overlays.collect { overlays ->
                streamer.clearOverlays()
                overlays.forEach { layer ->
                    streamer.addOverlayFromBytes(
                        imageBytes = layer.imageBytes,
                        overlayType = layer.type,
                        overlayPosition = layer.position
                    )
                }
                streamer.reapplyOverlays()
            }
        }
    }

    private fun checkPermissions() {
        viewModelScope.launch {
            val cameraState = controller.getPermissionState(Permission.CAMERA)
            val audioState = controller.getPermissionState(Permission.RECORD_AUDIO)
            _isCameraGranted.value = cameraState == PermissionState.Granted &&
                    audioState == PermissionState.Granted
        }
    }
    fun grantPermissions() {
        viewModelScope.launch {
            try {
                controller.providePermission(Permission.CAMERA)
                controller.providePermission(Permission.RECORD_AUDIO)

                try {
                    controller.providePermission(Permission.REMOTE_NOTIFICATION)
                } catch (e: Exception) {}
                _isCameraGranted.value = true
            } catch (e: Exception) {
                _isCameraGranted.value = false
            }
        }
    }

    fun updateProtocol(newProtocol: String) {
        viewModelScope.launch {
            repository.saveProtocol(newProtocol)
        }
    }

    fun updateStreamKey(newKey: String) {
        viewModelScope.launch {
            repository.saveStreamKey(newKey)
        }
    }
}