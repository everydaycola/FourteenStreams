package kdg.be.teamxiv.fourteenstreams.manager.streamer

import kdg.be.teamxiv.fourteenstreams.domain.OverlayLayer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.MutableStateFlow
import platform.Foundation.NSDate
import platform.UIKit.UIImageView
import platform.UIKit.UIView

/**
 * A data holder class that maintains the shared state of the streaming session on iOS.
 * This context is designed to be shared between Kotlin and Swift implementations
 * to ensure consistency across hardware management, overlay rendering, and stream control.
 *
 * @property startTime The timestamp when the current stream session started, used for uptime calculation.
 * @property isReady A [MutableStateFlow] indicating if the stream has been successfully prepared.
 * @property isStreaming A [MutableStateFlow] indicating if the stream is currently live.
 * @property overlayContainer A native iOS [UIView] that serves as the parent container for all visual overlays.
 * @property appliedOverlays A mutable list of [OverlayLayer]s currently configured for the stream.
 * @property overlayViews A mapping of overlay names to their corresponding native [UIImageView]s.
 * @property isFilterApplied A flag indicating if the overlay container has been successfully added as a camera filter.
 * @property rtmpCamera The underlying native camera object (e.g., RtmpCamera from RootEncoder).
 */
data class SwiftStreamerContext
    @OptIn(ExperimentalForeignApi::class) constructor(
        var startTime: NSDate? = null,
        val isReady: MutableStateFlow<Boolean> = MutableStateFlow(false),
        val isStreaming: MutableStateFlow<Boolean> = MutableStateFlow(false),
        val overlayContainer: UIView = UIView().apply {
        setFrame(platform.CoreGraphics.CGRectMake(0.0, 0.0, 1280.0, 720.0))
        setBackgroundColor(platform.UIKit.UIColor.clearColor)
        setOpaque(false)
    },
        var appliedOverlays: MutableList<OverlayLayer> = mutableListOf(),
        var overlayViews: MutableMap<String, UIImageView> = mutableMapOf(),
        var isFilterApplied: Boolean = false,
        var rtmpCamera: Any? = null //defined as any since package can configure this itself.
)