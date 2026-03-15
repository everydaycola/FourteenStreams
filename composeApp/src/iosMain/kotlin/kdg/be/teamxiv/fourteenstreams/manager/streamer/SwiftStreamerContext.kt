package kdg.be.teamxiv.fourteenstreams.manager.streamer

import kdg.be.teamxiv.fourteenstreams.domain.OverlayLayer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.MutableStateFlow
import platform.Foundation.NSDate
import platform.UIKit.UIImageView
import platform.UIKit.UIView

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