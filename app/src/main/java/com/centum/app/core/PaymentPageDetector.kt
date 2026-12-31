package com.centum.app.core

/**
 * 微信付款类页面识别。只用页面可见文字判断，不碰聊天与收款页面。
 * 规则：命中任一付款特征词（部分要求同时出现第二组词），且不含排除词。
 */
object PaymentPageDetector {

    data class Rule(val name: String, val any: List<String>, val also: List<String> = emptyList())

    private val rules = listOf(
        Rule("支付密码", listOf("请输入支付密码", "确认支付", "立即支付", "确认付款", "立即付款", "去支付")),
        Rule("付款码", listOf("付款码", "向商家付款", "出示付款码")),
        Rule("扫一扫", listOf("扫一扫"), listOf("扫码", "扫描", "相册", "我的二维码")),
        Rule("转账", listOf("转账给", "转账金额", "添加转账说明", "确认转账")),
        Rule("红包", listOf("发红包", "塞钱进红包", "红包金额")),
        Rule("收银台", listOf("微信支付"), listOf("支付方式", "零钱", "银行卡", "立即支付", "请输入支付密码")),
    )

    /** 收款、账单、聊天页的特征词 —— 命中即不拦 */
    private val excludes = listOf(
        "二维码收款", "收款到账", "收款成功", "已收款", "确认收款", "收款码", "收款记录", "发起收款",
        "零钱明细", "账单详情", "语音输入", "表情", "按住 说话",
    )

    fun detect(texts: List<String>, className: String = ""): String? {
        if (texts.isEmpty()) return null
        val joined = texts.joinToString("\n")
        if (joined.isBlank()) return null
        for (ex in excludes) if (joined.contains(ex)) return null
        for (r in rules) {
            val hit = r.any.any { joined.contains(it) }
            if (!hit) continue
            if (r.also.isNotEmpty() && r.also.none { joined.contains(it) }) continue
            return r.name
        }
        return null
    }
}
