package kdg.be.teamxiv.fourteenstreams.manager.streamer

import com.pedro.encoder.input.sources.audio.MicrophoneSource
import com.pedro.extrasources.CameraXSource
import com.pedro.library.base.StreamBase
import kdg.be.teamxiv.fourteenstreams.domain.OverlayLayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * A data holder class that maintains the shared state of the streaming session on Android.
 * This context is shared between [AndroidStreamer], [AndroidStreamDeviceManager],[StreamStatManager] and [AndroidStreamOverlayManager]
 * to ensure consistency across hardware management, overlay rendering, and stream control.
 *
 * @property scope The [CoroutineScope] used for launching asynchronous tasks related to the stream.
 * @property videoSource The current [CameraXSource] providing video frames.
 * @property audioSource The current [MicrophoneSource] providing audio samples.
 * @property appliedOverlays A mutable list of [OverlayLayer]s currently configured for the stream.
 * @property isReady A [MutableStateFlow] indicating if the stream has been successfully prepared and is ready to start.
 * @property isStreaming A [MutableStateFlow] indicating if the stream is currently outputting data to a server.
 * @property isPreviewing A [MutableStateFlow] indicating if the camera preview is currently active on screen.
 * @property stream The underlying [StreamBase] instance from the Pedro library (e.g., RtmpStream or SrtStream).
 * @property startTime The timestamp (in milliseconds) when the current stream session started.
 * @property videoWidth The configured width for the video encoder.
 * @property videoHeight The configured height for the video encoder.
 */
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