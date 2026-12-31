package com.centum.app.core

import com.centum.app.data.Expense
import com.centum.app.data.LimitRule

object LimitMath {
    const val DEFAULT_LIMIT_FEN = 10000

    /** 取 <= monthKey 的最后一条规则，没有就是默认 100 元 */
    fun limitFor(rules: List<LimitRule>, monthKey: Int): Int {
        var best: LimitRule? = null
        for (r in rules) {
            if (r.monthKey <= monthKey && (best == null || r.monthKey > best.monthKey)) best = r
        }
        return best?.limitFen ?: DEFAULT_LIMIT_FEN
    }

    fun spentOf(expenses: List<Expense>, monthKey: Int): Int {
        var sum = 0
        for (e in expenses) {
            if (!e.voided && TimeX.monthKey(e.at) == monthKey) sum += e.amountFen
        }
        return sum
    }

    fun countOf(expenses: List<Expense>, monthKey: Int): Int =
        expenses.count { !it.voided && TimeX.monthKey(it.at) == monthKey }

    /** 守住的钱：限额 - 已花，最小 0 */
    fun kept(limitFen: Int, spentFen: Int): Int = (limitFen - spentFen).coerceAtLeast(0)

    fun isOver(spentFen: Int, limitFen: Int): Boolean = limitFen > 0 && spentFen >= limitFen

    /** 0 / 80 / 90 / 100 四档 */
    fun level(spentFen: Int, limitFen: Int): Int {
        if (limitFen <= 0) return 0
        val pct = spentFen * 100.0 / limitFen
        return when {
            pct >= 100.0 -> 100
            pct >= 90.0 -> 90
            pct >= 80.0 -> 80
            else -> 0
        }
    }

    /** 今年累计守住：只算 fromMonthKey（含）到 uptoMonthKey（含）的月份 */
    fun yearKept(
        rules: List<LimitRule>,
        expenses: List<Expense>,
        uptoMonthKey: Int,
        fromMonthKey: Int = TimeX.yearOf(uptoMonthKey) * 100 + 1,
    ): Int {
        val year = TimeX.yearOf(uptoMonthKey)
        var sum = 0
        for (m in 1..12) {
            val key = year * 100 + m
            if (key < fromMonthKey) continue
            if (key > uptoMonthKey) break
            val limit = limitFor(rules, key)
            val spent = spentOf(expenses, key)
            sum += kept(limit, spent)
        }
        return sum
    }
}
