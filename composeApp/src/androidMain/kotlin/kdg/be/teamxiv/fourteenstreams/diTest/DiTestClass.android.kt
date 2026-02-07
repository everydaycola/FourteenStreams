package kdg.be.teamxiv.fourteenstreams.diTest

import android.content.Context

actual class DiTestClass(
    private val context: Context
) {
    actual fun hello(): String {
        return "Hello from Android!"
    }
}