package com.iqoominimal.launcher.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LivePillState(
    val title: String = "",
    val subtitle: String = "",
    val packageName: String = "",
    val isActive: Boolean = false
)

class LivePillNotificationService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshActivePill()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshActivePill()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshActivePill()
    }

    private fun refreshActivePill() {
        val active = runCatching { activeNotifications?.toList().orEmpty() }.getOrDefault(emptyList())
        val priority = active.firstOrNull { sbn ->
            val extras = sbn.notification.extras
            val hasMedia = extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
            val isOngoing = (sbn.notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            (hasMedia || isOngoing) && title.isNotBlank() && sbn.packageName != packageName
        }

        if (priority == null) {
            _pillState.value = LivePillState(isActive = false)
            return
        }

        val extras = priority.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        _pillState.value = LivePillState(
            title = title,
            subtitle = text,
            packageName = priority.packageName,
            isActive = true
        )
    }

    companion object {
        private val _pillState = MutableStateFlow(LivePillState())
        val pillState: StateFlow<LivePillState> = _pillState.asStateFlow()
    }
}
