package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.domain.OverlayPosition
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType

expect class Streamer {
    var isReady: Boolean
        private set
    var isStreaming: Boolean
        private set

    suspend fun startStreaming()
    suspend fun stopStreaming()
    suspend fun prepare(endpoint: String)
    fun setStreamEndpoint(uriString : String)
    fun addOverlayFromBytes(
        id: Int,
        imageBytes: ByteArray,
        overlayType: OverlayType,
        overlayPosition: OverlayPosition
    )

    fun removeFilter(
        id: Int
    )
}