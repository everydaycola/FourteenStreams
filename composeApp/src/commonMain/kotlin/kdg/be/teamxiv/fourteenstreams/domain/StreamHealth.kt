package kdg.be.teamxiv.fourteenstreams.domain

/**
 * Represents health and performance statistics of a stream.
 * @property bitrateKbps The current output bitrate in kilobits per second.
 * @property droppedFrames The total number of video frames dropped since the stream started.
 * @property uptime A formatted string representing the total duration of the current stream session (e.g., "HH:MM:SS").
 */
data class StreamHealth(
    val bitrateKbps: Long = 0,
    val droppedFrames: Long = 0,
    val uptime: String = "00:00:00",
)
