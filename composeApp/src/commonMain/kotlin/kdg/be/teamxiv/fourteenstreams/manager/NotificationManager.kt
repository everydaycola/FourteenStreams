package kdg.be.teamxiv.fourteenstreams.manager

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A class that handles the creation of notifications visualised in [kdg.be.teamxiv.fourteenstreams.ui.components.notification.ToastNotification]
 */
class NotificationManager {
    /**
     * The current internal value of the notification message
     * Null for empty messages aka no notification.
     */
    private val _message = MutableStateFlow<String?>(null)

    /**
     * [_message] exposed as a state.
     */
    val message = _message.asStateFlow()
    /*
    * Function for adding a visual notification to the user.
    */
    suspend fun sendNotification(message: String, durationMs:Long= 5000){
        _message.value = message
        delay(durationMs)
        if (_message.value == message) {
            _message.value = null
        }
    }
}