package com.centum.app.core

import kotlin.math.roundToInt

data class NotifyExpense(val amountFen: Int, val note: String, val dedupeKey: String)

/**
 * 微信支付成功通知解析（只认支出）。
 * 实测文案：title=「微信支付」 text=「已支付¥0.82」；分组时可能是「[2条]微信支付: 已支付¥0.82」。
 * 收款助手（收款到账…）、退款、营销汇总一律返回 null。
 */
object NotifParser {
    private val amountSymbol = Regex("[¥￥]\\s*([0-9]{1,6}(?:\\.[0-9]{1,2})?)")
    private val amountYuan = Regex("([0-9]{1,6}(?:\\.[0-9]{1,2})?)\\s*元")
    private val spendWords = listOf("已支付", "支付成功", "付款成功", "成功付款", "已付款", "已扣款")
    private val incomeWords = listOf(
        "收款", "到账", "已收款", "退款", "向你转账", "给你转账", "红包已领取", "领取了",
        "周账单", "月账单", "账单回顾", "积分",
    )
    private val merchantRegex = Regex("(?:收款方|商户)[：:]\\s*([^\\s，,。|]{1,20})")

    fun parse(
        pkg: String,
        title: String,
        text: String,
        bigText: String = "",
        subText: String = "",
        postTime: Long = 0L,
        key: String = "",
    ): NotifyExpense? {
        if (pkg != "com.tencent.mm") return null
        val full = listOf(title, text, bigText, subText)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        if (!full.contains("微信支付")) return null
        if (spendWords.none { full.contains(it) }) return null
        if (incomeWords.any { full.contains(it) }) return null
        val m = amountSymbol.find(full) ?: amountYuan.find(full) ?: return null
        val value = m.groupValues[1].toDoubleOrNull() ?: return null
        val fen = (value * 100).roundToInt()
        if (fen <= 0 || fen > 10_000_000) return null
        val note = merchantRegex.find(full)?.groupValues?.getOrNull(1).orEmpty()
        return NotifyExpense(fen, note, "$key|$postTime|$fen")
    }
}
