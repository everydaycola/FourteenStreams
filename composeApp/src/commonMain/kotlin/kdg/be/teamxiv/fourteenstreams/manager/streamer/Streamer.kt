package kdg.be.teamxiv.fourteenstreams.manager.streamer

import kdg.be.teamxiv.fourteenstreams.domain.StreamingProtocol
import kotlinx.coroutines.flow.MutableStateFlow

interface Streamer {
    val isReady: MutableStateFlow<Boolean>
    val isStreaming: MutableStateFlow<Boolean>
    var bitrate: Long
    var streamingProtocol: StreamingProtocol
    suspend fun startStreaming()
    suspend fun stopStreaming()
    suspend fun prepare(endpoint: String)
    fun setStreamEndpoint(uriString: String)
    fun providePreviewView(): Any
    fun stopPreview()
    fun handleHardwareRestart()
}