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

    actual var bitrate: Long
        get() = TODO("Not yet implemented")
        set(value) {}

    actual fun getDroppedAudioFrames(): Long {
        TODO("Not yet implemented")
    }

    actual fun getDroppedVideoFrames(): Long {
        TODO("Not yet implemented")
    }

    actual fun getStreamUptime(): Long {
        TODO("Not yet implemented")
    }

}