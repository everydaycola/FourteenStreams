package kdg.be.teamxiv.fourteenstreams.manager

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType

class IosStreamer: Streamer {
    override var isReady by mutableStateOf(false)
    override var isStreaming by mutableStateOf(false)

    override suspend fun startStreaming() {
    }

    override suspend fun stopStreaming() {
    }

    override suspend fun prepare(endpoint: String) {
    }

    override fun setStreamEndpoint(uriString: String) {
    }

    override fun setOverlayFromBytes(imageBytes: ByteArray, overlayType: OverlayType) {
    }

}