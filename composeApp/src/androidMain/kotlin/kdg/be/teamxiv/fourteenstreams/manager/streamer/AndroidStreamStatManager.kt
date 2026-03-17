package kdg.be.teamxiv.fourteenstreams.manager.streamer

/**
 * Android-specific implementation of [StreamStatManager].
 * This class retrieves real-time statistics based on the current streaming session manager in [streamerContext]
 */
class AndroidStreamStatManager(
    private val streamerContext: StreamerContext
) : StreamStatManager {

    /**
     * Retrieves the total number of audio frames dropped by the encoder or network.
     * @return The count of dropped audio frames, or 0 if the stream is not initialized.
     */
    override fun getDroppedAudioFrames(): Long {
        return streamerContext.stream?.getStreamClient()?.getDroppedAudioFrames() ?: 0
    }

    /**
     * Retrieves the total number of video frames dropped due to congestion or processing lag.
     * @return The count of dropped video frames, or 0 if the stream is not initialized.
     */
    override fun getDroppedVideoFrames(): Long {
        return streamerContext.stream?.getStreamClient()?.getDroppedVideoFrames() ?: 0
    }

    /**
     * Calculates the duration for which the current stream session has been active.
     * @return The uptime in milliseconds. Returns a negative value or 0 if not currently streaming.
     */
    override fun getStreamUptime(): Long {
        return System.currentTimeMillis() - streamerContext.startTime
    }
}