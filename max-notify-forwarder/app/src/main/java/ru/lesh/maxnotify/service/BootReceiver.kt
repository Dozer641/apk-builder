package ru.lesh.maxnotify.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        // NotificationListenerService is managed by the system once permission is granted.
        // Receiver kept for future expansion and to satisfy the v1 requirement for reboot resilience.
    }
}
