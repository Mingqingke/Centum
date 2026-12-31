package com.centum.app.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.centum.app.core.AppPrefs
import com.centum.app.core.NotifParser
import com.centum.app.core.TimeX
import com.centum.app.data.Repo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** 通知使用权：只读微信（com.tencent.mm）的支付成功通知，自动入账并去重。 */
class WeChatNotifyListener : NotificationListenerService() {

    companion object {
        @Volatile
        var connected: Boolean = false
            private set
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        connected = true
    }

    override fun onListenerDisconnected() {
        connected = false
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (sbn.packageName != "com.tencent.mm") return
        if (!AppPrefs.autoBookEnabled) return
        val n = sbn.notification ?: return
        val ex = n.extras ?: return
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = ex.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val big = ex.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val sub = ex.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val parsed = NotifParser.parse(sbn.packageName, title, text, big, sub, sbn.postTime, sbn.key) ?: return
        AppPrefs.lastNotifyAt = System.currentTimeMillis()
        AppPrefs.lastNotifyText = "${TimeX.timeLabel(System.currentTimeMillis())}  ${parsed.amountFen / 100}.${(parsed.amountFen % 100).toString().padStart(2, '0')} 元"
        scope.launch {
            Repo.addExpense(parsed.amountFen, parsed.note, "WECHAT", parsed.dedupeKey)
        }
    }
}
