package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.domain.OverlayLayer
import kdg.be.teamxiv.fourteenstreams.domain.OverlayPosition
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

    actual fun addOverlayFromBytes(
        imageBytes: ByteArray,
        overlayType: OverlayType,
        overlayPosition: OverlayPosition
    ) {
    }

    actual fun getAppliedOverlays(): List<OverlayLayer> {
        return emptyList()
    }

    actual var streamingProtocol: StreamingProtocol
        get() = TODO("Not yet implemented")
        set(value) {}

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

}