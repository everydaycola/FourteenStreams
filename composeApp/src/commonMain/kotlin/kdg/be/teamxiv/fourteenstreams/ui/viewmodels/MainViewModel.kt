package kdg.be.teamxiv.fourteenstreams.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionsController
import kdg.be.teamxiv.fourteenstreams.config.BuildKonfig
import kdg.be.teamxiv.fourteenstreams.domain.StreamingProtocol
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

class MainViewModel (
    val controller: PermissionsController
): ViewModel(){
    var streamUri by mutableStateOf(BuildKonfig.STREAM_URI)
    private val _allPermissionsGranted = MutableStateFlow(false)
    val isCameraGranted: StateFlow<Boolean> = _allPermissionsGranted
    val streamerManager = koinInject<Streamer>()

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

    fun updateProtocol(protocol: StreamingProtocol){
        streamerManager.streamingProtocol = protocol
    }
}