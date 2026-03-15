package kdg.be.teamxiv.fourteenstreams.manager.streamer

import com.pedro.encoder.input.sources.audio.MicrophoneSource
import com.pedro.extrasources.CameraXSource
import com.pedro.library.base.StreamBase
import kdg.be.teamxiv.fourteenstreams.domain.OverlayLayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow

data class StreamerContext(
    var scope: CoroutineScope,
    var videoSource: CameraXSource? = null,
    var audioSource: MicrophoneSource? = null,
    val appliedOverlays: MutableList<OverlayLayer> = mutableListOf(),
    var isReady: MutableStateFlow<Boolean> = MutableStateFlow(false),
    var isStreaming: MutableStateFlow<Boolean> = MutableStateFlow(false),
    var isPreviewing: MutableStateFlow<Boolean> = MutableStateFlow(false),
    var stream: StreamBase? = null,
    var startTime: Long = 0,
    var videoWidth: Int = 1280,
    var videoHeight: Int = 720
)