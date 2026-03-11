package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

public interface Streamer {
    val isReady: MutableStateFlow<Boolean>
    val isStreaming: MutableStateFlow<Boolean>
    suspend fun startStreaming()
    suspend fun stopStreaming()
    suspend fun prepare(endpoint: String)
    fun setStreamEndpoint(uriString: String)
    fun providePreviewView():Any
    fun setOverlayFromBytes(imageBytes: ByteArray, overlayType: OverlayType)
}