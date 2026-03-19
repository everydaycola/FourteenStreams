package kdg.be.teamxiv.fourteenstreams.utils

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Formats a float value to a string with exactly one decimal place.
 * This is a manual implementation to avoid platform-specific formatting issues in common code.
 *
 * @param value The float value to format.
 * @return A string representation of the value with one decimal place (e.g., "1.0", "15.5").
 */
fun format1dp(value: Float): String {
    val scaled = (value * 10f).roundToInt()
    val whole = scaled / 10
    val frac = abs(scaled % 10)
    return "$whole.$frac"
}