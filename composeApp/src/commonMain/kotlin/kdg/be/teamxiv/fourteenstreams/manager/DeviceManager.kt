package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.domain.MediaDevice

/**
 * An abstraction layer for managing media input devices(Input and Output devices)
 * @see MediaDevice for details on what data for devices is made available.
 */
expect class DeviceManager {
    /**
     * Retrieves a list of available video capture devices (e.g., cameras).
     *
     * @return A list of [MediaDevice] objects representing available video devices.
     */
    suspend fun getVideoDevices(): List<MediaDevice>
    /**
     * Retrieves a list of available audio input devices (e.g., microphones).
     * @return A list of [MediaDevice] objects representing available audio devices.
     */
    suspend fun getAudioDevices(): List<MediaDevice>
}