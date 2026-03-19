package kdg.be.teamxiv.fourteenstreams.manager.streamer

/**
 * An abstraction layer that provides functionality for coupling devices to a stream and managing them.
 */
interface StreamDeviceManager {
    /**
     * A function to configure a new video device input for [Streamer]
     * @param deviceId The id of the device to be configured.
     */
    fun setVideoDevice(deviceId: String)
    /**
     * A function to configure a new audio device input for [Streamer]
     * @param deviceId The id of the device to be configured.
     */
    fun setAudioDevice(deviceId: String)
    /**
     * A function to flip between front and back camera for [Streamer]
     */
    fun switchCamera()
}