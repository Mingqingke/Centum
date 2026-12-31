package com.centum.app.core

import android.os.SystemClock

/** 把 [ClockMath] 的结果落到 AppPrefs，并把可疑改动记进 tamper 记录 */
object MonthClock {
    data class State(val monthKey: Int, val tampered: Boolean)

    fun tick(
        nowWall: Long = System.currentTimeMillis(),
        nowElapsed: Long = SystemClock.elapsedRealtime(),
    ): State {
        val r = ClockMath.step(
            anchorWall = AppPrefs.anchorWall,
            anchorElapsed = AppPrefs.anchorElapsed,
            highWaterMonth = AppPrefs.highWaterMonth,
            lastSkew = AppPrefs.lastSkew,
            nowWall = nowWall,
            nowElapsed = nowElapsed,
            monthOf = TimeX::monthKey,
        )
        if (r.anchorWall != AppPrefs.anchorWall) AppPrefs.anchorWall = r.anchorWall
        if (r.anchorElapsed != AppPrefs.anchorElapsed) AppPrefs.anchorElapsed = r.anchorElapsed
        if (r.highWaterMonth != AppPrefs.highWaterMonth) AppPrefs.highWaterMonth = r.highWaterMonth
        if (r.lastSkew != AppPrefs.lastSkew) AppPrefs.lastSkew = r.lastSkew
        if (r.tamperEvent) {
            val trusted = ClockMath.trustedNow(r.anchorWall, r.anchorElapsed, nowWall, nowElapsed)
            AppPrefs.tamperCount = AppPrefs.tamperCount + 1
            AppPrefs.tamperAt = nowWall
            AppPrefs.tamperNote = ClockMath.describe(nowWall - trusted)
        }
        return State(r.monthKey, r.tampered)
    }

    fun trustedNow(
        nowWall: Long = System.currentTimeMillis(),
        nowElapsed: Long = SystemClock.elapsedRealtime(),
    ): Long = ClockMath.trustedNow(AppPrefs.anchorWall, AppPrefs.anchorElapsed, nowWall, nowElapsed)
}
