package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.domain.MediaDevice

actual class DeviceManager {
    actual suspend fun getVideoDevices(): List<MediaDevice> {
        TODO("Not yet implemented")
    }

    actual suspend fun getAudioDevices(): List<MediaDevice> {
        TODO("Not yet implemented")
    }
}