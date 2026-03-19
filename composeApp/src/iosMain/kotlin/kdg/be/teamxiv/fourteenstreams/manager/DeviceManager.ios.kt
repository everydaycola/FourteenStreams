package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.domain.MediaDevice
import platform.AVFoundation.*

/**
 * iOS-specific implementation of [DeviceManager].
 * This class uses the native AVFoundation framework to discover available cameras and microphones
 * on the iOS device.
 */
actual class DeviceManager {
    /**
     * Retrieves a list of available video capture devices using [AVCaptureDeviceDiscoverySession].
     * It maps native iOS camera types to the shared [MediaDevice] domain model.
     *
     * @return A list of [MediaDevice] objects representing available cameras.
     */
    actual suspend fun getVideoDevices(): List<MediaDevice> {
        val deviceTypes = listOf(
            AVCaptureDeviceTypeBuiltInWideAngleCamera,
            AVCaptureDeviceTypeBuiltInUltraWideCamera,
            AVCaptureDeviceTypeBuiltInTelephotoCamera
        )

        val discoverySession = AVCaptureDeviceDiscoverySession.discoverySessionWithDeviceTypes(
            deviceTypes = deviceTypes,
            mediaType = AVMediaTypeVideo,
            position = AVCaptureDevicePositionUnspecified
        )

        val devices = discoverySession.devices.map { device ->
            val d = device as AVCaptureDevice
            val name = when (d.position) {
                AVCaptureDevicePositionBack -> "Back Camera"
                AVCaptureDevicePositionFront -> "Front Camera"
                else -> d.localizedName
            }
            MediaDevice(id = d.uniqueID, name = name)
        }

        val result = mutableListOf<MediaDevice>()
        if (devices.any { it.name.contains("Back") || it.name.contains("Front") }) {
            result.add(MediaDevice(id = "internal", name = "Internal Camera"))
        }
        return result
    }

    /**
     * Retrieves a list of available audio input devices (microphones) using [AVCaptureDeviceDiscoverySession].
     *
     * @return A list of [MediaDevice] objects representing available audio inputs.
     */
    actual suspend fun getAudioDevices(): List<MediaDevice> {
        val discoverySession = AVCaptureDeviceDiscoverySession.discoverySessionWithDeviceTypes(
            deviceTypes = listOf(AVCaptureDeviceTypeBuiltInMicrophone),
            mediaType = AVMediaTypeAudio,
            position = AVCaptureDevicePositionUnspecified
        )

        return discoverySession.devices.map { device ->
            val d = device as AVCaptureDevice
            MediaDevice(
                id = d.uniqueID,
                name = d.localizedName
            )
        }
    }
}