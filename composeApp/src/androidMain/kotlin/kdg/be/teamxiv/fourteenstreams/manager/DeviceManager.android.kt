package kdg.be.teamxiv.fourteenstreams.manager

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import kdg.be.teamxiv.fourteenstreams.domain.MediaDevice

actual class DeviceManager(private val context: Context) {
    actual suspend fun getVideoDevices(): List<MediaDevice> {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        return try {
            cameraManager.cameraIdList.map { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                val facing = characteristics.get(CameraCharacteristics.LENS_FACING)

                val name = when (facing) {
                    CameraCharacteristics.LENS_FACING_FRONT -> "Front Camera ($id)"
                    CameraCharacteristics.LENS_FACING_BACK -> "Back Camera ($id)"
                    else -> "External Camera ($id)"
                }

                MediaDevice(id = id, name = name)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    actual suspend fun getAudioDevices(): List<MediaDevice> {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)

        return devices.map { info ->
            val name = when (info.type) {
                AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Built-in Mic"
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth Mic"
                AudioDeviceInfo.TYPE_USB_DEVICE -> "USB Mic"
                AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Headset Mic"
                else -> "Audio Input ${info.id}"
            }
            MediaDevice(id = info.id.toString(), name = name)
        }
    }
}