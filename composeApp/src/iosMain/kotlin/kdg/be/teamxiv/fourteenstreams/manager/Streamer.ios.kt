package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kdg.be.teamxiv.fourteenstreams.domain.StreamingProtocol

actual class Streamer {
    actual var isReady: Boolean
        get() = TODO("Not yet implemented")
        set(value) {}
    actual var isStreaming: Boolean
        get() = TODO("Not yet implemented")
        set(value) {}

    actual suspend fun startStreaming() {
    }

    actual suspend fun stopStreaming() {
    }

    actual suspend fun prepare(endpoint: String) {
    }

    actual fun setStreamEndpoint(uriString: String) {
    }

    actual fun setOverlayFromBytes(imageBytes: ByteArray, overlayType: OverlayType) {
    }

    actual var streamingProtocol: StreamingProtocol
        get() = TODO("Not yet implemented")
        set(value) {}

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