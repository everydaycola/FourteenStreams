package kdg.be.teamxiv.fourteenstreams.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionsController
import kdg.be.teamxiv.fourteenstreams.config.BuildKonfig
import kdg.be.teamxiv.fourteenstreams.dataStore.SettingsRepository
import kdg.be.teamxiv.fourteenstreams.domain.StreamingProtocol
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel (
    val controller: PermissionsController,
    private val repository: SettingsRepository
): ViewModel(){
    var streamUri by mutableStateOf(BuildKonfig.STREAM_URI)
    private val _allPermissionsGranted = MutableStateFlow(false)
    val isCameraGranted: StateFlow<Boolean> = _allPermissionsGranted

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
        fun updateProtocol(newProtocol: String) {
            viewModelScope.launch {
                repository.saveProtocol(newProtocol)
            }
        }
    }
}