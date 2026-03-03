package kdg.be.teamxiv.fourteenstreams.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionsController
import kdg.be.teamxiv.fourteenstreams.config.BuildKonfig
import kdg.be.teamxiv.fourteenstreams.domain.MediaDevice
import kdg.be.teamxiv.fourteenstreams.manager.DeviceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MainViewModel (
    val controller: PermissionsController,
    private val deviceManager: DeviceManager
): ViewModel(){
    var streamUri by mutableStateOf(BuildKonfig.STREAM_URI)
    private val _allPermissionsGranted = MutableStateFlow(false)
    val isCameraGranted: StateFlow<Boolean> = _allPermissionsGranted

    var videoDevices by mutableStateOf<List<MediaDevice>>(emptyList())
    var audioDevices by mutableStateOf<List<MediaDevice>>(emptyList())
    var selectedVideoDevice by mutableStateOf("Default")
        private set
    var selectedAudioDevice by mutableStateOf("Default")
        private set

    fun onVideoDeviceChange(device: String) {
        selectedVideoDevice = device
    }

    fun onAudioDeviceChange(device: String) {
        selectedAudioDevice = device
    }

    fun loadDevices() {
        viewModelScope.launch {
            videoDevices = deviceManager.getVideoDevices()
            audioDevices = deviceManager.getAudioDevices()

            if (videoDevices.isNotEmpty()) onVideoDeviceChange(videoDevices.first().name)
            if (audioDevices.isNotEmpty()) onAudioDeviceChange(audioDevices.first().name)
        }
    }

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