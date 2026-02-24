package kdg.be.teamxiv.fourteenstreams.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionsController
import kdg.be.teamxiv.fourteenstreams.config.BuildKonfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MainViewModel (
    val controller: PermissionsController
): ViewModel(){
    //Owncast
    //var streamUri by mutableStateOf("rtmp://localhost:1937/live/abc123")
    //Restreamer
    var streamUri by mutableStateOf(BuildKonfig.STREAM_URI)
    private val _allPermissionsGranted = MutableStateFlow(false)
    val isCameraGranted: StateFlow<Boolean> = _allPermissionsGranted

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
}