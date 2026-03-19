package kdg.be.teamxiv.fourteenstreams.manager

/**
 * An abstraction layer that provides audio analysis functionality for both left and right channels.
 * It is used to monitor audio levels, typically for UI visualizations like volume meters like [kdg.be.teamxiv.fourteenstreams.ui.components.monitoring.AudioVisualiser].
 */
expect class AudioAnalyzer {
    /**
     * The current audio level for the left channel, ranging from 0.0 to 1.0.
     */
    var leftLevel: Float

    /**
     * The current audio level for the right channel, ranging from 0.0 to 1.0.
     */
    var rightLevel: Float
}
