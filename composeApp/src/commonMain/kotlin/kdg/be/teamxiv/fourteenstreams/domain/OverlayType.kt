package kdg.be.teamxiv.fourteenstreams.domain
import kotlinx.serialization.Serializable

/**
 * Defines the supported types of overlays that can be added to a stream.
 */
@Serializable
enum class OverlayType {
    STATIC, GIF
}