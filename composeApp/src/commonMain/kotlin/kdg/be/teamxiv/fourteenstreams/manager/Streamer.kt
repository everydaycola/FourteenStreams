package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.domain.OverlayLayer
import kdg.be.teamxiv.fourteenstreams.domain.OverlayPosition
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kdg.be.teamxiv.fourteenstreams.domain.StreamingProtocol
import kotlinx.coroutines.flow.MutableStateFlow


public interface Streamer {
    val isReady: MutableStateFlow<Boolean>
    val isStreaming: MutableStateFlow<Boolean>

    var bitrate: Long
    var streamingProtocol: StreamingProtocol
    fun setVideoDevice(deviceId: String)
    fun setAudioDevice(deviceId: String)

    suspend fun startStreaming()
    suspend fun stopStreaming()
    suspend fun prepare(endpoint: String)
    fun setStreamEndpoint(uriString: String)
    fun addOverlayFromBytes(
        imageBytes: ByteArray,
        overlayType: OverlayType,
        overlayPosition: OverlayPosition,
        name: String
    )
    fun getAppliedOverlays(): List<OverlayLayer>
    fun providePreviewView():Any
    fun setOverlayFromBytes(imageBytes: ByteArray,overlayType: OverlayType)
    fun stopPreview()
    fun clearOverlays()
    fun reapplyOverlays()

    fun getDroppedAudioFrames(): Long
    fun getDroppedVideoFrames(): Long
    fun getStreamUptime(): Long
}