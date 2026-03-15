package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.domain.StreamingProtocol
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamOverlayManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamStatManager
import kotlinx.coroutines.flow.MutableStateFlow


class StreamerManager(
    private val streamerImplementation: Streamer,
    private val statImplementation: StreamStatManager,
    private val overlayImplementation: StreamOverlayManager
) : Streamer by streamerImplementation,
    StreamStatManager by statImplementation,
    StreamOverlayManager by overlayImplementation
{
}


interface Streamer {
    val isReady: MutableStateFlow<Boolean>
    val isStreaming: MutableStateFlow<Boolean>
    var bitrate: Long
    var streamingProtocol: StreamingProtocol
    fun setVideoDevice(deviceId: String)
    fun setAudioDevice(deviceId: String)
    fun switchCamera()
    suspend fun startStreaming()
    suspend fun stopStreaming()
    suspend fun prepare(endpoint: String)
    fun setStreamEndpoint(uriString: String)
    fun providePreviewView():Any
    fun stopPreview()

}