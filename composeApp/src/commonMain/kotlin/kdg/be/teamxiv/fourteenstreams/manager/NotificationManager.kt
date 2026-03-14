package kdg.be.teamxiv.fourteenstreams.manager

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class NotificationManager {
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    suspend fun sendNotification(message: String, durationMs:Long= 5000){
        _message.value = message
        delay(durationMs)
        if (_message.value == message) {
            _message.value = null
        }
    }
}