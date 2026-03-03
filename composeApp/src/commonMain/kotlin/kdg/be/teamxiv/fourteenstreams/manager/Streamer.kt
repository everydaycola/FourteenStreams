package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.domain.OverlayType

public interface Streamer {
    var isReady: Boolean
    var isStreaming: Boolean
    suspend fun startStreaming()
    suspend fun stopStreaming()
    suspend fun prepare(endpoint: String)
    fun setStreamEndpoint(uriString: String)
    fun attachPreviewView(view: Any)
    fun setOverlayFromBytes(imageBytes: ByteArray, overlayType: OverlayType)
}