package kdg.be.teamxiv.fourteenstreams.utils.iosHelpers

import kotlin.math.abs
import kotlin.math.roundToInt

fun format1dp(value: Float): String {
    val scaled = (value * 10f).roundToInt()
    val whole = scaled / 10
    val frac = abs(scaled % 10)
    return "$whole.$frac"
}