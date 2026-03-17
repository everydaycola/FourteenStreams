package kdg.be.teamxiv.fourteenstreams.manager.streamer

import kdg.be.teamxiv.fourteenstreams.domain.OverlayLayer
import kdg.be.teamxiv.fourteenstreams.domain.OverlayPosition
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType

interface StreamOverlayManager {
    fun addOverlayFromBytes(
        imageBytes: ByteArray,
        overlayType: OverlayType,
        overlayPosition: OverlayPosition,
        name: String
    )
    fun getAppliedOverlays(): List<OverlayLayer>
    fun clearOverlays()
    fun reapplyOverlays()
}