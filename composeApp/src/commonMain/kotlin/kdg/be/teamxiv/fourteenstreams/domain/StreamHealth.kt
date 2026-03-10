package kdg.be.teamxiv.fourteenstreams.domain

data class StreamHealth(
    val bitrateKbps: Long = 0,
    val droppedAudioFrames: Long = 0,
    val droppedVideoFrames: Long = 0,
    val uptime: String = "00:00:00",
)
