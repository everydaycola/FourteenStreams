package kdg.be.teamxiv.fourteenstreams.manager

import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamDeviceManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamOverlayManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamStatManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.Streamer

@Deprecated("This class is deprecated. Use more specified interfaces for these functiosn please.")
class StreamerManager(
    private val streamerImplementation: Streamer,
    private val statImplementation: StreamStatManager,
    private val overlayImplementation: StreamOverlayManager,
    private val streamDeviceManager: StreamDeviceManager
) : Streamer by streamerImplementation,
    StreamStatManager by statImplementation,
    StreamOverlayManager by overlayImplementation,
    StreamDeviceManager by streamDeviceManager {
}