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

/**
 * Android-specific implementation of [StreamDeviceManager].
 * This class handles the actual coupling of Android hardware devices (Camera, Mic) to the [Streamer] session.
 */
class AndroidStreamDeviceManager(
    private val context: Context,
    private val streamerContext: StreamerContext,
    private val streamer: Streamer,
    private val notificationManager: NotificationManager
) : StreamDeviceManager {

    /**
     * Configures a new video device input for the [Streamer].
     * On Android, it initializes a [CameraXSource] and triggers a hardware restart.
     * Note: This operation is ignored if a stream is currently active.
     *
     * @param deviceId The unique identifier of the camera device.
     */
    override fun setVideoDevice(deviceId: String) {
        if (streamerContext.isStreaming.value) return
        streamerContext.videoSource = CameraXSource(context)
        streamer.handleHardwareRestart()
    }

    /**
     * Configures a new audio device input for the [Streamer].
     * It identifies the physical device via [AudioManager] and sets it as the preferred source.
     * Note: This operation is ignored if a stream is currently active.
     *
     * @param deviceId The unique identifier of the audio input device.
     */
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

    /**
     * Toggles between the front and back cameras.
     * Displays a notification if the user attempts to switch cameras while a stream is live.
     */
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