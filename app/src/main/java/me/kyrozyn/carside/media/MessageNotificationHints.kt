package me.kyrozyn.carside.media

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class IncomingMessageHint(
    val key: String,
    val packageName: String,
    val sender: String,
    val preview: String,
    val count: Int,
    val postedAtMs: Long,
)

/**
 * Menangkap notifikasi pesan masuk (WhatsApp, Telegram, SMS, dll.) dari NotificationListenerService
 * untuk ditampilkan di kartu kanan atas gaya Android Auto Coolwalk.
 */
object MessageNotificationHints {

    private val messagingPackages = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "com.google.android.apps.messaging",
        "com.android.mms",
        "com.samsung.android.messaging",
        "com.facebook.orca",
        "jp.naver.line.android",
        "com.instagram.android",
        "org.thoughtcrime.securesms",
        "com.discord",
        "com.viber.voip",
    )

    private val lock = Any()
    private val activeMessages = LinkedHashMap<String, IncomingMessageHint>()
    private val dismissedKeys = HashSet<String>()

    private val _latestMessage = MutableStateFlow<IncomingMessageHint?>(null)
    val latestMessage: StateFlow<IncomingMessageHint?> = _latestMessage.asStateFlow()

    fun reconcileAll(service: NotificationListenerService) {
        val all = runCatching { service.activeNotifications }.getOrNull().orEmpty()
        synchronized(lock) {
            activeMessages.clear()
            for (sbn in all) {
                parseMessage(sbn)?.let { msg ->
                    if (!dismissedKeys.contains(msg.key)) {
                        activeMessages[msg.key] = msg
                    }
                }
            }
            emitLatestLocked()
        }
    }

    fun record(sbn: StatusBarNotification) {
        val msg = parseMessage(sbn) ?: return
        synchronized(lock) {
            dismissedKeys.remove(msg.key)
            activeMessages[msg.key] = msg
            emitLatestLocked()
        }
    }

    fun remove(sbn: StatusBarNotification) {
        synchronized(lock) {
            activeMessages.remove(sbn.key)
            dismissedKeys.remove(sbn.key)
            emitLatestLocked()
        }
    }

    fun dismissCurrent() {
        synchronized(lock) {
            val current = _latestMessage.value ?: return
            activeMessages.remove(current.key)
            dismissedKeys.add(current.key)
            emitLatestLocked()
        }
    }

    private fun emitLatestLocked() {
        val newest = activeMessages.values.maxByOrNull { it.postedAtMs }
        _latestMessage.value = newest?.copy(count = activeMessages.size)
    }

    private fun parseMessage(sbn: StatusBarNotification): IncomingMessageHint? {
        val notif = sbn.notification ?: return null
        if (sbn.isOngoing) return null
        if ((notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return null

        val pkg = sbn.packageName ?: return null
        if (pkg == "me.kyrozyn.carside") return null

        val isMsgCategory = notif.category == Notification.CATEGORY_MESSAGE
        val isKnownMsgApp = messagingPackages.contains(pkg)
        if (!isMsgCategory && !isKnownMsgApp) return null

        val extras = notif.extras ?: return null
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isBlank() && text.isBlank()) return null

        return IncomingMessageHint(
            key = sbn.key,
            packageName = pkg,
            sender = title.ifBlank { "Pesan baru" },
            preview = text.ifBlank { "Pesan baru" },
            count = 1,
            postedAtMs = sbn.postTime,
        )
    }
}
