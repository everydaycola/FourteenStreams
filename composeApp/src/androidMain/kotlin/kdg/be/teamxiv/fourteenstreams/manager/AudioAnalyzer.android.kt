package kdg.be.teamxiv.fourteenstreams.manager

import java.nio.ByteBuffer

class AudioAnalyzer(
){
    var leftLevel = 0.0f
    var rightLevel = 0.0f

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