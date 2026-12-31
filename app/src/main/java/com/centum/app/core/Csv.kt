package com.centum.app.core

import com.centum.app.data.Expense

object Csv {
    private fun esc(s: String): String {
        if (s.contains(',') || s.contains('"') || s.contains('\n')) {
            return "\"" + s.replace("\"", "\"\"") + "\""
        }
        return s
    }

    fun build(rows: List<Expense>): String {
        val sb = StringBuilder("\uFEFF")
        sb.append("时间,金额(元),用途,来源,状态,作废原因,紧急放行,放行理由,记录ID\n")
        for (e in rows.sortedBy { it.at }) {
            sb.append(TimeX.stamp(e.at)).append(',')
            sb.append(Money.csv(e.amountFen)).append(',')
            sb.append(esc(e.note)).append(',')
            sb.append(if (e.source == "WECHAT") "微信支付" else "手动").append(',')
            sb.append(if (e.voided) "已作废" else "有效").append(',')
            sb.append(esc(e.voidReason)).append(',')
            sb.append(if (e.emergency) "是" else "否").append(',')
            sb.append(esc(e.emergencyReason)).append(',')
            sb.append(e.id).append('\n')
        }
        return sb.toString()
    }
}
