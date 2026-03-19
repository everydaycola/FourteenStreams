package kdg.be.teamxiv.fourteenstreams.utils.iosHelpers

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * A helper object providing utility functions for working with Kotlin Coroutines Flow in Swift code.
 * This is primarily used to bridge the gap between Kotlin's [MutableStateFlow] and Swift code.
 */
@SwiftImplementation("Should verify if this is required since implementation of SKIE")
object FlowHelper {
    /**
     * Creates a new [MutableStateFlow] of type [Boolean] with the specified [initialValue].
     *
     * @param initialValue The starting value of the boolean flow.
     * @return A [MutableStateFlow] instance initialized with [initialValue].
     */
    fun createMutableBoolFlow(initialValue: Boolean): MutableStateFlow<Boolean> {
        return MutableStateFlow(initialValue)
    }
}