package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.domain.OverlayType

expect class Streamer {
    var isReady: Boolean
        private set
    var isStreaming: Boolean
        private set

    fun setVideoDevice(deviceId: String)
    fun setAudioDevice(deviceId: String)
    suspend fun startStreaming()
    suspend fun stopStreaming()
    suspend fun prepare(endpoint: String)
    fun setStreamEndpoint(uriString : String)
    fun setOverlayFromBytes(imageBytes: ByteArray,overlayType: OverlayType)
}
