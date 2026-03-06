package kdg.be.teamxiv.fourteenstreams.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionsController
import kdg.be.teamxiv.fourteenstreams.config.BuildKonfig
import kdg.be.teamxiv.fourteenstreams.dataStore.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    val controller: PermissionsController,
    private val repository: SettingsRepository
) : ViewModel() {
    private val _allPermissionsGranted = MutableStateFlow(false)
    val isCameraGranted: StateFlow<Boolean> = _allPermissionsGranted
    val streamKey: StateFlow<String> = repository.currentStreamKey
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = BuildKonfig.STREAM_URI
        )

    val protocols = repository.protocols
    val selectedProtocol: StateFlow<String> = repository.selectedProtocol
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "RTMP")

    fun grantPermissions() {
        viewModelScope.launch {
            try {
                controller.providePermission(Permission.CAMERA)
                controller.providePermission(Permission.RECORD_AUDIO)
                controller.providePermission(Permission.REMOTE_NOTIFICATION)
                _allPermissionsGranted.value = true
            } catch (e: Exception) {
                _allPermissionsGranted.value = false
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