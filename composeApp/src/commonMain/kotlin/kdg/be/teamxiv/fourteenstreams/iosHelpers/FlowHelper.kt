package kdg.be.teamxiv.fourteenstreams.iosHelpers

import kotlinx.coroutines.flow.MutableStateFlow

object FlowHelper {
    fun createMutableBoolFlow(initialValue: Boolean): MutableStateFlow<Boolean> {
        return MutableStateFlow(initialValue)
    }
}