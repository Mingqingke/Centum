package com.centum.app

import com.centum.app.core.ClockMath
import com.centum.app.core.TimeX
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ClockTest {

    private val day = 24 * 3600 * 1000L

    private fun at(y: Int, m: Int, d: Int): Long {
        val c = Calendar.getInstance()
        c.clear()
        c.set(y, m - 1, d, 12, 0, 0)
        return c.timeInMillis
    }

    @Test
    fun tamperBackwardDoesNotResetMonth() {
        val jan10 = at(2026, 1, 10)
        var r = ClockMath.step(0, 0, 0, 0, jan10, 1000, TimeX::monthKey)
        assertEquals(202601, r.monthKey)

        // 把日期回拨到去年 12 月，真实只过了 1 分钟
        r = ClockMath.step(r.anchorWall, r.anchorElapsed, r.highWaterMonth, r.lastSkew, at(2025, 12, 20), 1000 + 60_000, TimeX::monthKey)
        assertEquals(202601, r.monthKey)
        assertTrue(r.tampered)
        assertTrue(r.tamperEvent)
    }

    @Test
    fun tamperForwardDoesNotJumpToNextMonth() {
        val jan31 = at(2026, 1, 31)
        var r = ClockMath.step(0, 0, 0, 0, jan31, 1000, TimeX::monthKey)
        assertEquals(202601, r.monthKey)

        // 把日期前调到 2 月，真实只过了 5 分钟
        r = ClockMath.step(r.anchorWall, r.anchorElapsed, r.highWaterMonth, r.lastSkew, at(2026, 2, 15), 1000 + 5 * 60_000, TimeX::monthKey)
        assertEquals(202601, r.monthKey)
        assertTrue(r.tampered)
    }

    @Test
    fun realTimeCrossesMonthNormally() {
        val jan31 = at(2026, 1, 31)
        var r = ClockMath.step(0, 0, 0, 0, jan31, 1000, TimeX::monthKey)
        assertEquals(202601, r.monthKey)
        // 真实过了 3 天
        r = ClockMath.step(r.anchorWall, r.anchorElapsed, r.highWaterMonth, r.lastSkew, jan31 + 3 * day, 1000 + 3 * day, TimeX::monthKey)
        assertEquals(202602, r.monthKey)
        assertFalse(r.tampered)
    }

    @Test
    fun rebootKeepsHighWaterMonth() {
        val feb10 = at(2026, 2, 10)
        var r = ClockMath.step(0, 0, 0, 0, feb10, 50_000_000, TimeX::monthKey)
        assertEquals(202602, r.monthKey)
        // 重启：elapsedRealtime 重新从 0 开始，此时用户把日期改回 1 月
        r = ClockMath.step(r.anchorWall, r.anchorElapsed, r.highWaterMonth, r.lastSkew, at(2026, 1, 12), 5000, TimeX::monthKey)
        assertEquals(202602, r.monthKey)
    }

    @Test
    fun trustedNowIgnoresWallChange() {
        val jan10 = at(2026, 1, 10)
        val t = ClockMath.trustedNow(jan10, 1000, at(2025, 12, 1), 1000 + 2 * day)
        assertEquals(jan10 + 2 * day, t)
    }
}
