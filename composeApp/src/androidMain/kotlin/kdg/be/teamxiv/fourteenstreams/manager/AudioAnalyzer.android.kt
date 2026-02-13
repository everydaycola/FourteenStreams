package kdg.be.teamxiv.fourteenstreams.manager

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.nio.ByteBuffer
import kotlin.math.log10
import kotlin.math.max

actual class AudioAnalyzer(
) {
    actual var leftLevel by mutableStateOf(0.5f)
    actual var rightLevel by mutableStateOf(0.5f)

    private val smoothing = 0.4f
    private val minDb = -60.0f

    fun analyzeStereoChannels(buffer: ByteBuffer) {
        val shortBuffer = buffer.asShortBuffer()
        var maxL = 0
        var maxR = 0

        while (shortBuffer.remaining() >= 2) {
            val left = shortBuffer.get().toInt()
            val right = shortBuffer.get().toInt()
            maxL = maxOf(maxL, kotlin.math.abs(left))
            maxR = maxOf(maxR, kotlin.math.abs(right))
        }

        val linearL = max(maxL / 32767f, 0.00001f) // offset (1e-5f) to avoid log10(0)
        val linearR = max(maxR / 32767f, 0.00001f)

        val dbL = 20f * log10(linearL)
        val dbR = 20f * log10(linearR)


        val targetL = ((dbL - minDb) / (0f - minDb)).coerceIn(0f, 1f)
        val targetR = ((dbR - minDb) / (0f - minDb)).coerceIn(0f, 1f)

        leftLevel = (leftLevel * smoothing) + (targetL * (1f - smoothing))
        rightLevel = (rightLevel * smoothing) + (targetR * (1f - smoothing))

        buffer.rewind()
    }
}