package com.bliziagent.system

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class BliziNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        if (packageName == "com.whatsapp") {
            // Post to brain for contextual awareness
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // Handle removal
    }
}
