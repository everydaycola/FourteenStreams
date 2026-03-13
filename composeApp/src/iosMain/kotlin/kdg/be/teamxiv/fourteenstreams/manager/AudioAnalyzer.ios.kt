package kdg.be.teamxiv.fourteenstreams.manager

import kotlin.math.log10
import kotlin.math.max

actual class AudioAnalyzer(){
    actual var leftLevel: Float = 0f
    actual var rightLevel: Float = 0f

    private val smoothing = 0.4f
    private val minDb = -45.0f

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