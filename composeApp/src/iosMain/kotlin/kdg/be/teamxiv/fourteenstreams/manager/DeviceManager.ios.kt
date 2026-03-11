package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.domain.MediaDevice

actual class DeviceManager {
    actual suspend fun getVideoDevices(): List<MediaDevice> {
        return emptyList()
    }

    actual suspend fun getAudioDevices(): List<MediaDevice> {
        return emptyList()
    }
}