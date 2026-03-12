package kdg.be.teamxiv.fourteenstreams.manager

import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter

actual class NotificationManager {
    actual fun sendNotification(message: String) {
        val content = UNMutableNotificationContent().apply {
            setBody(message)
            setTitle("New Update")
            // You can also setSound(UNNotificationSound.defaultSound)
        }

        // Trigger the notification in 1 second
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(1.0, false)

        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = "KMPNotification",
            content = content,
            trigger = trigger
        )

        UNUserNotificationCenter.currentNotificationCenter().addNotificationRequest(request) { error ->
            if (error != null) {
                println("Error sending notification: ${error.localizedDescription}")
            }
        }
    }
}