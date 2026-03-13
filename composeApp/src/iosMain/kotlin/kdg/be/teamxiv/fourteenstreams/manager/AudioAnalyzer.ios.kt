package kdg.be.teamxiv.fourteenstreams.manager

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.log10
import kotlin.math.max

actual class AudioAnalyzer(){
    actual var leftLevel by mutableStateOf(0.5f)
    actual var rightLevel by mutableStateOf(0.5f)

    private val smoothing = 0.4f
    private val minDb = -45.0f
    //called from swift code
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