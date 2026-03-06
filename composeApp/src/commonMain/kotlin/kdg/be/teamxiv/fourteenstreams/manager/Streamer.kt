package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kdg.be.teamxiv.fourteenstreams.domain.StreamingProtocol

expect class Streamer {
    var isReady: Boolean
        private set
    var isStreaming: Boolean
        private set

    var streamingProtocol: StreamingProtocol

    suspend fun startStreaming()
    suspend fun stopStreaming()
    suspend fun prepare(endpoint: String)
    fun setStreamEndpoint(uriString : String)
    fun setOverlayFromBytes(imageBytes: ByteArray,overlayType: OverlayType)
    fun stopPreview()
}