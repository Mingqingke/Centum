package com.centum.app.service

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.centum.app.core.AppPrefs
import com.centum.app.core.PaymentPageDetector
import com.centum.app.data.Repo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 只监听微信（清单里已用 packageNames 限定）。
 * 检测到付款类页面且本月已超限 → 按返回退出付款页 + 全屏悬浮窗提示。
 */
class CentumAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var running: Boolean = false
            private set
        @Volatile
        private var lastBlockAt: Long = 0L
        private const val COOLDOWN_MS = 15_000L
        private const val THROTTLE_MS = 350L
        private const val MAX_NODES = 500
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastHandleAt = 0L
    private var lastLogAt = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        running = true
    }

    override fun onDestroy() {
        running = false
        scope.cancel()
        super.onDestroy()
    }

    override fun onInterrupt() {}

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (event.packageName?.toString() != "com.tencent.mm") return
        if (!AppPrefs.guardEnabled) return
        val now = SystemClock.uptimeMillis()
        if (now - lastHandleAt < THROTTLE_MS) return
        lastHandleAt = now

        val texts = readTexts(rootInActiveWindow)
        if (texts.isEmpty()) return
        val rule = PaymentPageDetector.detect(texts, event.className?.toString().orEmpty()) ?: return

        if (now - lastLogAt > 3000) {
            lastLogAt = now
            AppPrefs.lastDetectAt = System.currentTimeMillis()
            AppPrefs.lastDetectRule = rule
            AppPrefs.lastDetectText = texts.take(14).joinToString(" | ").take(300)
        }

        scope.launch {
            val snap = Repo.guardNow()
            if (!snap.over) return@launch
            if (Repo.releaseActive()) return@launch
            val wall = System.currentTimeMillis()
            if (wall - lastBlockAt < COOLDOWN_MS) return@launch
            lastBlockAt = wall
            if (AppPrefs.blockMonth != snap.monthKey) {
                AppPrefs.blockMonth = snap.monthKey
                AppPrefs.blockCount = 1
            } else {
                AppPrefs.blockCount = AppPrefs.blockCount + 1
            }
            val used = Repo.releaseUsed(snap.monthKey)
            withContext(Dispatchers.Main) {
                performGlobalAction(GLOBAL_ACTION_BACK)
                OverlayController.show(this@CentumAccessibilityService, snap.spentFen, snap.limitFen, !used)
            }
        }
    }

    private fun readTexts(root: AccessibilityNodeInfo?): List<String> {
        root ?: return emptyList()
        val out = ArrayList<String>()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_NODES && out.size < 160) {
            val n = queue.removeFirst()
            visited++
            n.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { if (out.size < 160) out.add(it) }
            n.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { if (out.size < 160) out.add(it) }
            val cc = n.childCount
            for (i in 0 until cc) {
                val c = n.getChild(i) ?: continue
                queue.add(c)
            }
        }
        return out
    }
}
