package com.centum.app.core

import java.util.Calendar

object TimeX {
    /** 年月键 202601 */
    fun monthKey(time: Long): Int {
        val c = Calendar.getInstance()
        c.timeInMillis = time
        return c.get(Calendar.YEAR) * 100 + c.get(Calendar.MONTH) + 1
    }

    fun yearOf(key: Int): Int = key / 100
    fun monthOf(key: Int): Int = key % 100

    fun nextMonthKey(key: Int): Int =
        if (key % 100 == 12) (key / 100 + 1) * 100 + 1 else key + 1

    fun prevMonthKey(key: Int): Int =
        if (key % 100 == 1) (key / 100 - 1) * 100 + 12 else key - 1

    fun startOf(key: Int): Long {
        val c = Calendar.getInstance()
        c.clear()
        c.set(key / 100, key % 100 - 1, 1, 0, 0, 0)
        return c.timeInMillis
    }

    fun endOf(key: Int): Long = startOf(nextMonthKey(key))

    fun label(key: Int): String = "${key / 100} 年 ${key % 100} 月"
    fun shortLabel(key: Int): String = "${key % 100} 月"

    fun dayKey(time: Long): Int {
        val c = Calendar.getInstance()
        c.timeInMillis = time
        return c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH)
    }

    fun dayLabel(time: Long): String {
        val c = Calendar.getInstance()
        c.timeInMillis = time
        val m = c.get(Calendar.MONTH) + 1
        val d = c.get(Calendar.DAY_OF_MONTH)
        return "$m 月 $d 日"
    }

    fun dayOfMonth(time: Long): Int {
        val c = Calendar.getInstance()
        c.timeInMillis = time
        return c.get(Calendar.DAY_OF_MONTH)
    }

    fun timeLabel(time: Long): String {
        val c = Calendar.getInstance()
        c.timeInMillis = time
        return String.format("%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
    }

    fun stamp(time: Long): String {
        val c = Calendar.getInstance()
        c.timeInMillis = time
        return String.format(
            "%04d-%02d-%02d %02d:%02d",
            c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH),
            c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE),
        )
    }

    fun daysInMonth(key: Int): Int {
        val c = Calendar.getInstance()
        c.clear()
        c.set(key / 100, key % 100 - 1, 1)
        return c.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
}
