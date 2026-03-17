package kdg.be.teamxiv.fourteenstreams.manager.streamer

/**
 * An abstraction layer that provides stream specific stats.
 */
interface StreamStatManager {
    /**
     * A function that returns a Long value with the amount of dropped audio frames.
     */
    fun getDroppedAudioFrames(): Long
    /**
     * A function that returns a Long value with the amount of dropped video frames.
     */
    fun getDroppedVideoFrames(): Long
    /**
     * A function that returns a Long value representing the amount of time the stream has been live (0 when not streaming)
     */
    fun getStreamUptime(): Long
}