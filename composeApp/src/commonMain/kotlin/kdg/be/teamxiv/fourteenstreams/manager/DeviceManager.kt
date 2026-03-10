package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.domain.MediaDevice

expect class DeviceManager {
    suspend fun getVideoDevices(): List<MediaDevice>
    suspend fun getAudioDevices(): List<MediaDevice>
}