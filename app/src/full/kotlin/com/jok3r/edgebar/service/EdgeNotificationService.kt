package com.jok3r.edgebar.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.jok3r.edgebar.security.EdgeInternalEventBus
import com.jok3r.edgebar.security.NotificationPrivacyGuard

class EdgeNotificationService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return
        // Ignorar notificaciones propias del servicio
        if (sbn.packageName == packageName) return

        val isCall = sbn.notification.category == Notification.CATEGORY_CALL
        if (sbn.isOngoing && !isCall) return

        if (isCall) {
            // Comunicación estrictamente en memoria (sin Broadcast IPC expuesto a terceros)
            EdgeInternalEventBus.postCallStarted()
            return
        }

        val safeContent = NotificationPrivacyGuard.sanitizeNotification(this, sbn)
        if (!safeContent.isNullOrEmpty()) {
            EdgeInternalEventBus.postNotification(sbn.packageName, safeContent)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        if (sbn?.notification?.category == Notification.CATEGORY_CALL) {
            EdgeInternalEventBus.postCallEnded()
        }
    }
}
