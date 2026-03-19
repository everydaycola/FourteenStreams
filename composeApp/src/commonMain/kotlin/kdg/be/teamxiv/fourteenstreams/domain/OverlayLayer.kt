package kdg.be.teamxiv.fourteenstreams.domain
import kotlinx.serialization.Serializable

/**
 * Metadata for an overlay layer, used for persistence.
 *
 * @property id Unique identifier for the overlay.
 * @property type The [OverlayType] (STATIC or GIF).
 * @property position The [OverlayPosition] on the screen.
 * @property name User-defined name for the overlay.
 * @property fileName The name of the file in local storage.
 */
@Serializable
data class OverlayMetadata(
    val id: Int,
    val type: OverlayType,
    val position: OverlayPosition,
    val name: String,
    val fileName: String
)

/**
 * Represents a visual layer to be drawn on top of the stream.
 *
 * @property id Unique identifier for the overlay.
 * @property imageBytes The raw image data.
 * @property type The [OverlayType] (STATIC or GIF).
 * @property position The [OverlayPosition] on the screen.
 * @property name User-defined name for the overlay.
 */
@Serializable
data class OverlayLayer(
    val id: Int,
    val imageBytes: ByteArray,
    val type: OverlayType,
    val position: OverlayPosition,
    val name: String
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is OverlayLayer) return false

        if (id != other.id) return false
        if (!imageBytes.contentEquals(other.imageBytes)) return false
        if (type != other.type) return false
        if (position != other.position) return false
        if (name != other.name) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + imageBytes.contentHashCode()
        result = 31 * result + type.hashCode()
        result = 31 * result + position.hashCode()
        result = 31 * result + name.hashCode()
        return result
    }
}
