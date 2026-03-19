package kdg.be.teamxiv.fourteenstreams.manager.streamer

import kdg.be.teamxiv.fourteenstreams.domain.OverlayLayer
import kdg.be.teamxiv.fourteenstreams.domain.OverlayPosition
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType

/**
 * An abstraction layer that manages overlays for [Streamer]
 */
interface StreamOverlayManager {
    /**
     * A function that adds a new overlay based on the imagebyte array and type.
     * @param imageBytes the image data as a byte array.
     * @param overlayType the type of overlay to be added @see [OverlayType]
     * @param overlayPosition the position of the overlay on the screen @see [OverlayPosition]
     * @name the name of the overlay.
     */
    fun addOverlayFromBytes(
        imageBytes: ByteArray,
        overlayType: OverlayType,
        overlayPosition: OverlayPosition,
        name: String
    )
    /**
     * A function that returns the list of all currently configured overlays.
     */
    fun getAppliedOverlays(): List<OverlayLayer>
    /**
     * A function that removes all overlays VISUALY from the [Streamer] (they remain in the [kdg.be.teamxiv.fourteenstreams.manager.OverlayFileStorage])
     */
    fun clearOverlays()
    /**
     * A function that re-applies all overlays for the [Streamer].
     */
    fun reapplyOverlays()
}