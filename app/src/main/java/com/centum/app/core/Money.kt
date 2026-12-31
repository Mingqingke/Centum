package com.centum.app.core

object Money {
    /** 分 -> 元文本，整数不带小数，小数保留两位 例 2350 -> 23.50  10000 -> 100 */
    fun yuan(fen: Int): String {
        val sign = if (fen < 0) "-" else ""
        val a = kotlin.math.abs(fen)
        val whole = a / 100
        val frac = a % 100
        return if (frac == 0) "$sign$whole" else "$sign$whole.${frac.toString().padStart(2, '0')}"
    }

    fun symbol(fen: Int): String = "¥ " + yuan(fen)

    fun csv(fen: Int): String {
        val a = kotlin.math.abs(fen)
        return (if (fen < 0) "-" else "") + "${a / 100}." + (a % 100).toString().padStart(2, '0')
    }

    /** 字符串元 -> 分（最多两位小数），非法返回 null */
    fun parseYuan(input: String): Int? {
        val s = input.trim().replace("¥", "").replace("￥", "").replace(" ", "")
        if (s.isEmpty() || !Regex("^[0-9]{1,6}(\\.[0-9]{0,2})?$").matches(s)) return null
        val parts = s.split(".")
        val whole = parts[0].toIntOrNull() ?: return null
        val fracStr = if (parts.size > 1) parts[1].padEnd(2, '0') else "00"
        val frac = fracStr.toIntOrNull() ?: 0
        return whole * 100 + frac
    }
}
