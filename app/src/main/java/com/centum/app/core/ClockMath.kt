package com.centum.app.core

import kotlin.math.abs

data class ClockResult(
    val monthKey: Int,
    val anchorWall: Long,
    val anchorElapsed: Long,
    val highWaterMonth: Int,
    val lastSkew: Long,
    val tampered: Boolean,
    val tamperEvent: Boolean,
)

/**
 * 单调时钟锚定（纯函数，便于单测）：
 * 以 (anchorWall, anchorElapsed) 为锚，用 elapsedRealtime 推算真实时间。
 * 系统日期被回拨或前调时真实时间照常流逝，月份只进不退，当月限额不会被重置。
 */
object ClockMath {
    const val TOLERANCE_MS = 60_000L

    fun step(
        anchorWall: Long,
        anchorElapsed: Long,
        highWaterMonth: Int,
        lastSkew: Long,
        nowWall: Long,
        nowElapsed: Long,
        monthOf: (Long) -> Int,
    ): ClockResult {
        var aw = anchorWall
        var ae = anchorElapsed
        var ls = lastSkew
        // 首次启动或设备重启（elapsedRealtime 归零）→ 重新锚定，高水位月份继续保留
        if (aw == 0L || nowElapsed < ae) {
            aw = nowWall
            ae = nowElapsed
            ls = 0L
        }
        val trusted = aw + (nowElapsed - ae)
        val skew = nowWall - trusted
        var tampered = false
        var tamperEvent = false
        if (abs(skew) > TOLERANCE_MS) {
            tampered = true
            if (abs(skew - ls) > TOLERANCE_MS) {
                tamperEvent = true
                ls = skew
            }
        } else if (ls != 0L) {
            ls = 0L
        }
        val m = monthOf(trusted)
        val hw = maxOf(highWaterMonth, m)
        return ClockResult(hw, aw, ae, hw, ls, tampered, tamperEvent)
    }

    fun trustedNow(anchorWall: Long, anchorElapsed: Long, nowWall: Long, nowElapsed: Long): Long {
        if (anchorWall == 0L || nowElapsed < anchorElapsed) return nowWall
        return anchorWall + (nowElapsed - anchorElapsed)
    }

    fun describe(skew: Long): String {
        val mins = abs(skew) / 60_000L
        val span = if (mins >= 60) "${mins / 60} 小时 ${mins % 60} 分钟" else "$mins 分钟"
        return if (skew < 0) "系统日期被回拨约 $span" else "系统日期被前调约 $span"
    }
}
