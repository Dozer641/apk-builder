package ru.lesh.maxnotify.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import ru.lesh.maxnotify.data.AppStorage
import ru.lesh.maxnotify.data.MaxApiClient
import ru.lesh.maxnotify.data.NotificationForwarder

class PushNotificationListenerService : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val packageName = sbn.packageName ?: return
        if (packageName == this.packageName) return

        val forwarder = NotificationForwarder(
            context = applicationContext,
            storage = AppStorage(applicationContext),
            apiClient = MaxApiClient(),
        )
        val title = forwarder.extractTitle(notification.extras)
        val text = forwarder.extractText(notification.extras)
        if (title.isBlank() && text.isBlank()) return

        serviceScope.launch {
            forwarder.forwardIfMatched(
                packageName = packageName,
                title = title,
                text = text,
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
