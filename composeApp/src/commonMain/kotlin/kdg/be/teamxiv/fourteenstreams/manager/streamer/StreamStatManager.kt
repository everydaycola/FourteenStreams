package kdg.be.teamxiv.fourteenstreams.manager.streamer

interface StreamStatManager {
    fun getDroppedAudioFrames(): Long
    fun getDroppedVideoFrames(): Long
    fun getStreamUptime(): Long
}