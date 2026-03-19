package kdg.be.teamxiv.fourteenstreams.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionState
import dev.icerock.moko.permissions.PermissionsController
import dev.icerock.moko.permissions.camera.CAMERA
import dev.icerock.moko.permissions.gallery.GALLERY
import dev.icerock.moko.permissions.microphone.RECORD_AUDIO
import dev.icerock.moko.permissions.notifications.REMOTE_NOTIFICATION
import kdg.be.teamxiv.fourteenstreams.config.BuildKonfig
import kdg.be.teamxiv.fourteenstreams.data.dataStore.SettingsRepository
import kdg.be.teamxiv.fourteenstreams.domain.MediaDevice
import kdg.be.teamxiv.fourteenstreams.domain.StreamHealth
import kdg.be.teamxiv.fourteenstreams.manager.DeviceManager
import kdg.be.teamxiv.fourteenstreams.manager.OverlayFileStorage
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamDeviceManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamOverlayManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamStatManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.Streamer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * The primary [ViewModel] for the application, responsible for orchestrating the streaming session,
 * managing hardware devices, handling permissions, and monitoring stream health.
 */
class MainViewModel(
    val controller: PermissionsController,
    private val repository: SettingsRepository,
    private val deviceManager: DeviceManager,
    private val streamDeviceManager: StreamDeviceManager,
    private val streamOverlayManager: StreamOverlayManager,
    private val streamer: Streamer,
    private val streamStatManager: StreamStatManager,
    private val fileStorage: OverlayFileStorage
) : ViewModel() {

    var streamUri by mutableStateOf(BuildKonfig.STREAM_URI)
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
    val showHardwareStats : StateFlow<Boolean> = repository.showHardwareStats
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    var videoDevices by mutableStateOf<List<MediaDevice>>(emptyList())
    var audioDevices by mutableStateOf<List<MediaDevice>>(emptyList())
    var selectedVideoDevice by mutableStateOf<MediaDevice?>(null)
        private set
    var selectedAudioDevice by mutableStateOf<MediaDevice?>(null)
        private set

    fun onVideoDeviceChange(device: MediaDevice) {
        selectedVideoDevice = device
        streamDeviceManager.setVideoDevice(device.id)
    }

    fun onAudioDeviceChange(device: MediaDevice) {
        selectedAudioDevice = device
        streamDeviceManager.setAudioDevice(device.id)
    }

    fun loadDevices() {
        viewModelScope.launch {
            videoDevices = deviceManager.getVideoDevices()
            audioDevices = deviceManager.getAudioDevices()

            if (videoDevices.isNotEmpty()) onVideoDeviceChange(videoDevices.first())
            if (audioDevices.isNotEmpty()) onAudioDeviceChange(audioDevices.first())
        }
    }


    init {
        checkPermissions()
        loadDevices()
        loadAndApplyOverlays()
    }

    private fun loadAndApplyOverlays() {
        viewModelScope.launch {
            val overlaysMetadata = repository.overlays.first()
            if (overlaysMetadata.isEmpty()) {
                return@launch
            }
            overlaysMetadata.forEach { metadata ->
                val bytes = fileStorage.loadOverlay(metadata.fileName)
                if (bytes != null) {
                    streamOverlayManager.addOverlayFromBytes(
                        imageBytes = bytes,
                        overlayType = metadata.type,
                        overlayPosition = metadata.position,
                        name = metadata.name
                    )
                }
            }
            streamOverlayManager.reapplyOverlays()
        }
    }

    private fun checkPermissions() {
        viewModelScope.launch {
            val cameraState = controller.getPermissionState(Permission.CAMERA)
            val audioState = controller.getPermissionState(Permission.RECORD_AUDIO)

            _isCameraGranted.value = (cameraState == PermissionState.Granted &&
                    audioState == PermissionState.Granted)
        }
    }

    fun grantPermissions() {
        viewModelScope.launch {
            try {
                controller.providePermission(Permission.CAMERA)
                controller.providePermission(Permission.RECORD_AUDIO)

                try {
                    controller.providePermission(Permission.GALLERY)
                } catch (e: Exception) {
                    println("Gallery permission skipped or denied: ${e.message}")
                }
                try {
                    controller.providePermission(Permission.REMOTE_NOTIFICATION)
                } catch (e: Exception) {
                    println("Notification permission skipped or denied: ${e.message}")
                }

                val cameraState = controller.getPermissionState(Permission.CAMERA)
                val audioState = controller.getPermissionState(Permission.RECORD_AUDIO)

                _isCameraGranted.value = (cameraState == PermissionState.Granted &&
                        audioState == PermissionState.Granted)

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

    fun toggleHardwareStats(show: Boolean) =
        viewModelScope.launch {
            repository.toggleHardwareStats(show)
        }

    private val _health = MutableStateFlow(StreamHealth())
    val health = _health.asStateFlow()
    private var monitoringJob: Job? = null

    fun toggleMonitoring() {
        monitoringJob?.cancel()

        monitoringJob = viewModelScope.launch {
            while (isActive) {
                if (streamer.isStreaming.value) {
                    _health.update { current ->
                        current.copy(
                            bitrateKbps = streamer.bitrate / 1000,
                            droppedFrames = streamStatManager.getDroppedAudioFrames() + streamStatManager.getDroppedVideoFrames(),
                            uptime = formatTime(streamStatManager.getStreamUptime()),
                        )
                    }
                }
                delay(1000)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        monitoringJob?.cancel()
    }

    private fun formatTime(ms: Long): String {
        val seconds = (ms / 1000) % 60
        val minutes = ((ms / 1000) / 60) % 60
        val hours = ((ms / 1000) / 3600)

        fun Long.pad(): String = this.toString().padStart(2, '0')

        return "${hours.pad()}:${minutes.pad()}:${seconds.pad()}"
    }
}