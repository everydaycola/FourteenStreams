package kdg.be.teamxiv.fourteenstreams.manager

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.nio.ByteBuffer
import kotlin.math.log10
import kotlin.math.max

/**
 * Android-specific implementation of [AudioAnalyzer].
 * It uses a [ByteBuffer] containing PCM data to calculate the audio levels for stereo channels.
 */
actual class AudioAnalyzer {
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
     * Analyzes stereo PCM data from the provided [buffer] and updates [leftLevel] and [rightLevel].
     *
     * @param buffer A [ByteBuffer] containing interleaved short-integer PCM samples.
     */
    fun analyzeStereoChannels(buffer: ByteBuffer) {
        val shortBuffer = buffer.asShortBuffer()
        val totalSamples = shortBuffer.remaining() / 2
        if (totalSamples == 0) return
        var sumSquareL = 0.0
        var sumSquareR = 0.0
        while (shortBuffer.remaining() >= 2) {
            val left = shortBuffer.get().toFloat() / 32767f
            val right = shortBuffer.get().toFloat() / 32767f

            sumSquareL += (left * left).toDouble()
            sumSquareR += (right * right).toDouble()
        }
        val rmsL = kotlin.math.sqrt(sumSquareL / totalSamples).toFloat()
        val rmsR = kotlin.math.sqrt(sumSquareR / totalSamples).toFloat()
        val dbL = 20f * log10(max(rmsL, 0.0001f))
        val dbR = 20f * log10(max(rmsR, 0.0001f))
        val range = 0f - minDb
        val targetL = ((dbL - minDb) / range).coerceIn(0f, 1f)
        val targetR = ((dbR - minDb) / range).coerceIn(0f, 1f)
        leftLevel = (leftLevel * smoothing) + (targetL * (1f - smoothing))
        rightLevel = (rightLevel * smoothing) + (targetR * (1f - smoothing))

        buffer.rewind()
    }
}
