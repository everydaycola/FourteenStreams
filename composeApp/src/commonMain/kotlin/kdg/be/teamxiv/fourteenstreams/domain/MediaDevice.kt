package kdg.be.teamxiv.fourteenstreams.domain

/**
 * Represents a physical media device (e.g., a camera or microphone) available on the platform.
 *
 * @property id A unique identifier for the device, used to select it in the [kdg.be.teamxiv.fourteenstreams.manager.DeviceManager].
 * @property name A human-readable name for the device (e.g., "Internal Camera" or "USB Microphone").
 */
data class MediaDevice(
    val id: String,
    val name: String
)