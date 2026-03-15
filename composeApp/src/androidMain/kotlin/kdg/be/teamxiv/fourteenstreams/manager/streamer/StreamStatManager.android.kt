package kdg.be.teamxiv.fourteenstreams.manager.streamer

class AndroidStreamStatManager(
    private val streamerContext: StreamerContext
) : StreamStatManager {
    override fun getDroppedAudioFrames(): Long {
        return streamerContext.stream?.getStreamClient()?.getDroppedAudioFrames() ?: 0
    }

    override fun getDroppedVideoFrames(): Long {
        return streamerContext.stream?.getStreamClient()?.getDroppedVideoFrames() ?: 0
    }

    override fun getStreamUptime(): Long {
        return System.currentTimeMillis() - streamerContext.startTime
    }
}