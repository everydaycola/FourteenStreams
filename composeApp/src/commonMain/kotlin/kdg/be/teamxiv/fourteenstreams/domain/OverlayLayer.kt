package kdg.be.teamxiv.fourteenstreams.domain
import kotlinx.serialization.Serializable

@Serializable
data class OverlayMetadata(
    val id: Int,
    val type: OverlayType,
    val position: OverlayPosition,
    val name: String,
    val fileName: String
)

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
