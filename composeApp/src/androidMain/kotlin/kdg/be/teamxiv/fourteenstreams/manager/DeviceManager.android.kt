package kdg.be.teamxiv.fourteenstreams.manager

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import kdg.be.teamxiv.fourteenstreams.domain.MediaDevice

/**
 * Android-specific implementation of [DeviceManager].
 * This class uses the Android [CameraManager] and [AudioManager] to discover and list
 * available media hardware on the device.
 */
actual class DeviceManager(private val context: Context) {

    /**
     * Retrieves a list of available video capture devices using the Android Camera2 API.
     * It distinguishes between internal (front/back) and external cameras.
     *
     * @return A list of [MediaDevice] objects representing available cameras.
     */
    actual suspend fun getVideoDevices(): List<MediaDevice> {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        return try {
            val allIds = cameraManager.cameraIdList
            val devices = mutableListOf<MediaDevice>()

            val hasInternal = allIds.any { id ->
                val facing = cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING)
                facing == CameraCharacteristics.LENS_FACING_BACK || facing == CameraCharacteristics.LENS_FACING_FRONT
            }
            if (hasInternal) {
                devices.add(MediaDevice(id = "internal", name = "Internal Camera"))
            }
            allIds.forEach { id ->
                val facing = cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING)
                if (facing == CameraCharacteristics.LENS_FACING_EXTERNAL) {
                    devices.add(MediaDevice(id = id, name = "External Camera ($id)"))
                }
            }

            devices
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Retrieves a list of available audio input devices using the Android [AudioManager].
     * It filters for built-in microphones, USB devices, and wired headsets.
     *
     * @return A list of [MediaDevice] objects representing available audio inputs.
     */
    actual suspend fun getAudioDevices(): List<MediaDevice> {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)

        val allowedTypes = setOf(
            AudioDeviceInfo.TYPE_BUILTIN_MIC,
            AudioDeviceInfo.TYPE_USB_DEVICE,
            AudioDeviceInfo.TYPE_WIRED_HEADSET
        )

        return devices
            .filter { it.type in allowedTypes }
            .map { info ->
                val name = when (info.type) {
                    AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Built-in Mic"
                    AudioDeviceInfo.TYPE_USB_DEVICE,
                    AudioDeviceInfo.TYPE_USB_HEADSET -> info.productName?.toString() ?: "USB Mic"
                    AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Headset Mic"
                    else -> "Unknown Hardware"
                }
                MediaDevice(id = info.id.toString(), name = name)
            }
            .distinctBy { it.name }
    }
}
