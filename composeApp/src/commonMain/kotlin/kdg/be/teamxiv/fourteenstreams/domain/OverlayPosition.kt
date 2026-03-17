package kdg.be.teamxiv.fourteenstreams.domain
import kotlinx.serialization.Serializable

/**
 * Represents the predefined positions where an overlay can be placed on the stream canvas.
 *
 * @property displayName A user-friendly string representation of the position.
 */
@Serializable
enum class OverlayPosition(val displayName: String) {
    TOP_LEFT("Top Left"),
    TOP("Top"),
    TOP_RIGHT("Top Right"),
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM("Bottom"),
    BOTTOM_RIGHT("Bottom Right"),
    FULL_SCREEN("Full Screen")
}