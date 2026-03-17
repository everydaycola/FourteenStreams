package kdg.be.teamxiv.fourteenstreams.utils.iosHelpers

import kotlinx.coroutines.flow.MutableStateFlow

@SwiftImplementation("Should verify if this is required since impelemnt of SKIE")
object FlowHelper {
    fun createMutableBoolFlow(initialValue: Boolean): MutableStateFlow<Boolean> {
        return MutableStateFlow(initialValue)
    }
}