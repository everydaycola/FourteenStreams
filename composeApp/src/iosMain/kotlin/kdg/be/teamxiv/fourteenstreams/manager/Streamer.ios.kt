package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.domain.OverlayLayer
import kdg.be.teamxiv.fourteenstreams.domain.OverlayPosition
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kdg.be.teamxiv.fourteenstreams.domain.StreamingProtocol

actual class Streamer {
    actual var isReady: Boolean = false

    actual var isStreaming: Boolean = false
    actual var streamingProtocol: StreamingProtocol = StreamingProtocol.RTMP

    actual suspend fun startStreaming() {
        isStreaming = true
    }

    actual suspend fun stopStreaming() {
        isStreaming = false
    }

    actual suspend fun prepare(endpoint: String) {
        isReady = true
    }

    actual fun setStreamEndpoint(uriString: String) {
    }

    actual fun getAppliedOverlays(): List<OverlayLayer> {
        return emptyList()
    }

    actual fun stopPreview() {
    }

    actual fun clearOverlays() {
    }

    actual fun reapplyOverlays() {
    }

    actual fun setVideoDevice(deviceId: String) {
    }

    actual fun setAudioDevice(deviceId: String) {
    }

    actual var bitrate: Long =0



    actual fun getDroppedAudioFrames(): Long {
        //("Not yet implemented")
        return 0
    }

    actual fun getDroppedVideoFrames(): Long {
        //("Not yet implemented")
        return 0
    }

    actual fun getStreamUptime(): Long {
        //("Not yet implemented")
        return 0
    }

    actual fun addOverlayFromBytes(
        imageBytes: ByteArray,
        overlayType: OverlayType,
        overlayPosition: OverlayPosition,
        name: String
    ) {
    }

}