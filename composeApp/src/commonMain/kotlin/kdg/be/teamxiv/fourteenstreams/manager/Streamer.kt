package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kotlinx.coroutines.flow.StateFlow

public interface Streamer {
    val isReady: StateFlow<Boolean>
    val isStreaming: StateFlow<Boolean>
    suspend fun startStreaming()
    suspend fun stopStreaming()
    suspend fun prepare(endpoint: String)
    fun setStreamEndpoint(uriString: String)
    fun providePreviewView():Any
    fun setOverlayFromBytes(imageBytes: ByteArray, overlayType: OverlayType)
}