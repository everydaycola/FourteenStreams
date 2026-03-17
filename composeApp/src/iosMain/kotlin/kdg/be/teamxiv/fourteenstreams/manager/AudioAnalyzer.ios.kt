package kdg.be.teamxiv.fourteenstreams.manager

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.log10
import kotlin.math.max

/**
 * iOS-specific implementation of [AudioAnalyzer].
 * It receives RMS values from native iOS code (e.g., Swift) and calculates normalized levels for display.
 */
actual class AudioAnalyzer() {
    /**
     * The current audio level for the left channel, ranging from 0.0 to 1.0.
     * Backed by Compose [mutableStateOf] for UI observability.
     */
    actual var leftLevel by mutableStateOf(0.5f)

    /**
     * The current audio level for the right channel, ranging from 0.0 to 1.0.
     * Backed by Compose [mutableStateOf] for UI observability.
     */
    actual var rightLevel by mutableStateOf(0.5f)

    private val smoothing = 0.4f
    private val minDb = -45.0f

    /**
     * Analyzes PCM data using provided RMS values and updates [leftLevel] and [rightLevel].
     * This function is intended to be called from Swift code after calculating RMS values from native buffers.
     *
     * @param leftRms The Root Mean Square (RMS) value for the left channel.
     * @param rightRms The Root Mean Square (RMS) value for the right channel.
     */
    fun analyzePcmData(leftRms: Float, rightRms: Float) {
        val dbL = 20f * log10(max(leftRms, 0.0001f))
        val dbR = 20f * log10(max(rightRms, 0.0001f))

        val range = 0f - minDb
        val targetL = ((dbL - minDb) / range).coerceIn(0f, 1f)
        val targetR = ((dbR - minDb) / range).coerceIn(0f, 1f)

        leftLevel = (leftLevel * smoothing) + (targetL * (1f - smoothing))
        rightLevel = (rightLevel * smoothing) + (targetR * (1f - smoothing))
    }
}
