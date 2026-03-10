package kdg.be.teamxiv.fourteenstreams.manager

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

    actual fun setOverlayFromBytes(imageBytes: ByteArray, overlayType: OverlayType) {
    }

    actual fun stopPreview() {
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

}