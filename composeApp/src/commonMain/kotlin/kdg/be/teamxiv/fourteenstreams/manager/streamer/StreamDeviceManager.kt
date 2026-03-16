package kdg.be.teamxiv.fourteenstreams.manager.streamer

interface StreamDeviceManager {
    fun setVideoDevice(deviceId: String)
    fun setAudioDevice(deviceId: String)
    fun switchCamera()
}