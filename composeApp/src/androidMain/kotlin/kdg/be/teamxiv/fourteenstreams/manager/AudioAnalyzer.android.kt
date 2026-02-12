package kdg.be.teamxiv.fourteenstreams.manager

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.nio.ByteBuffer

actual class AudioAnalyzer(
) {
    actual var leftLevel by mutableStateOf(0.0f)
    actual var rightLevel by mutableStateOf(0.0f)

    private fun analyzeStereoChannels(buffer: ByteBuffer) {
        val shortBuffer = buffer.asShortBuffer()
        var maxL = 0
        var maxR = 0

        while (shortBuffer.remaining() >= 2) {
            val left = shortBuffer.get().toInt()
            val right = shortBuffer.get().toInt()

            maxL = maxOf(maxL, kotlin.math.abs(left))
            maxR = maxOf(maxR, kotlin.math.abs(right))
        }

        leftLevel = maxL / 32767f
        rightLevel = maxR / 32767f

        buffer.rewind()
    }
}