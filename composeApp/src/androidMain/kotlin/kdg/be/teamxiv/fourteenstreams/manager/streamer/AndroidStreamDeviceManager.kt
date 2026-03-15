package kdg.be.teamxiv.fourteenstreams.manager.streamer

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRecorder
import android.util.Log
import com.pedro.encoder.input.sources.audio.MicrophoneSource
import com.pedro.extrasources.CameraXSource
import kdg.be.teamxiv.fourteenstreams.manager.NotificationManager
import kotlinx.coroutines.launch

private const val TAG = "AndroidStreamDeviceManager"


class AndroidStreamDeviceManager(
    private val context: Context,
    private val streamerContext: StreamerContext,
    private val streamer: Streamer,
    private val notificationManager: NotificationManager
) : StreamDeviceManager {
    override fun setVideoDevice(deviceId: String) {
        if (streamerContext.isStreaming.value) return
        streamerContext.videoSource = CameraXSource(context)
        streamer.handleHardwareRestart()
    }

    override fun setAudioDevice(deviceId: String) {
        if (streamerContext.isStreaming.value) return

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
        val selectedDevice = devices.find { it.id.toString() == deviceId }

        val sourceInt = when (selectedDevice?.type) {
            AudioDeviceInfo.TYPE_USB_DEVICE -> MediaRecorder.AudioSource.MIC
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> MediaRecorder.AudioSource.VOICE_COMMUNICATION
            else -> MediaRecorder.AudioSource.MIC
        }
        streamerContext.audioSource = MicrophoneSource(sourceInt)
        selectedDevice?.let {
            streamerContext.audioSource?.setPreferredDevice(it)
        }

        if (streamerContext.stream != null) {
            streamer.handleHardwareRestart()
        }
    }

    override fun switchCamera() {
        Log.i(TAG, "Switching camera")
        if (streamer.isStreaming.value) {
            streamerContext.scope.launch {
                notificationManager.sendNotification("Camera cannot be switched while streaming.")
            }
        } else {
            if (streamer.isReady.value) {
                streamerContext.videoSource?.switchCamera()
            } else {
                Log.w(TAG, "Cannot switch camera: Streamer not ready")
            }
        }
    }


}