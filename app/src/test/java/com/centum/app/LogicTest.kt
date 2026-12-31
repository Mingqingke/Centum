package com.centum.app

import com.centum.app.core.LimitMath
import com.centum.app.core.Money
import com.centum.app.core.NotifParser
import com.centum.app.core.PaymentPageDetector
import com.centum.app.core.TimeX
import com.centum.app.data.Expense
import com.centum.app.data.LimitRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class LogicTest {

    @Test
    fun moneyFormat() {
        assertEquals("23.50", Money.yuan(2350))
        assertEquals("100", Money.yuan(10000))
        assertEquals("0.05", Money.yuan(5))
        assertEquals("12.50", Money.csv(1250))
        assertEquals(1250, Money.parseYuan("12.5"))
        assertEquals(1250, Money.parseYuan("12.50"))
        assertEquals(10000, Money.parseYuan("100"))
        assertNull(Money.parseYuan("1.234"))
        assertNull(Money.parseYuan("abc"))
        assertNull(Money.parseYuan(""))
    }

    @Test
    fun wechatNotifyParse() {
        val a = NotifParser.parse("com.tencent.mm", "微信支付", "已支付¥0.82", postTime = 1000, key = "k1")
        assertNotNull(a)
        assertEquals(82, a!!.amountFen)
        assertEquals("k1|1000|82", a.dedupeKey)

        // 分组文案
        val b = NotifParser.parse("com.tencent.mm", "微信支付", "[2条]微信支付: 已支付¥12.50", key = "k2", postTime = 2)
        assertEquals(1250, b?.amountFen)

        // 收款不算支出
        assertNull(NotifParser.parse("com.tencent.mm", "微信收款助手", "[店员消息]收款到账0.01元"))
        // 聊天消息不算
        assertNull(NotifParser.parse("com.tencent.mm", "张三", "我已经支付了 100 元"))
        // 营销/退款不算
        assertNull(NotifParser.parse("com.tencent.mm", "微信支付", "已支付¥5.00 退款"))
        // 其他包不算
        assertNull(NotifParser.parse("com.eg.android.AlipayGphone", "微信支付", "已支付¥5.00"))
    }

    @Test
    fun notifyDedupeIsStable() {
        val a = NotifParser.parse("com.tencent.mm", "微信支付", "已支付¥3.00", postTime = 123, key = "N|0|1|a")
        val b = NotifParser.parse("com.tencent.mm", "微信支付", "已支付¥3.00", postTime = 123, key = "N|0|1|a")
        assertEquals(a?.dedupeKey, b?.dedupeKey)
    }

    @Test
    fun paymentPageDetect() {
        assertEquals("付款码", PaymentPageDetector.detect(listOf("付款码", "向商家付款")))
        assertEquals("支付密码", PaymentPageDetector.detect(listOf("请输入支付密码", "微信支付")))
        assertEquals("转账", PaymentPageDetector.detect(listOf("转账给", "张三", "添加转账说明")))
        assertEquals("红包", PaymentPageDetector.detect(listOf("发红包", "塞钱进红包")))
        assertEquals("扫一扫", PaymentPageDetector.detect(listOf("扫一扫", "相册", "我的二维码")))
        assertEquals("支付密码", PaymentPageDetector.detect(listOf("立即付款", "订单详情")))
        assertEquals("收银台", PaymentPageDetector.detect(listOf("微信支付", "支付方式", "零钱")))

        // 只出现 扫一扫 聊天字样不拦
        assertNull(PaymentPageDetector.detect(listOf("扫一扫")))
        // 收款页不拦
        assertNull(PaymentPageDetector.detect(listOf("二维码收款", "保存收款码")))
        assertNull(PaymentPageDetector.detect(listOf("收款到账", "付款码")))
        // 聊天页不拦
        assertNull(PaymentPageDetector.detect(listOf("张三", "转账", "表情", "语音输入")))
        assertNull(PaymentPageDetector.detect(listOf("账单详情", "确认支付")))
    }

    @Test
    fun limitMath() {
        val rules = listOf(LimitRule(202601, 10000, 0), LimitRule(202603, 20000, 0))
        assertEquals(10000, LimitMath.limitFor(rules, 202602))
        assertEquals(20000, LimitMath.limitFor(rules, 202603))
        assertEquals(20000, LimitMath.limitFor(rules, 202605))
        assertEquals(10000, LimitMath.limitFor(emptyList(), 202601))

        val m = monthMillis(2026, 2, 10)
        val list = listOf(
            Expense(id = 1, amountFen = 3000, at = m, dedupeKey = "a"),
            Expense(id = 2, amountFen = 5000, at = m, dedupeKey = "b"),
            Expense(id = 3, amountFen = 9000, at = m, dedupeKey = "c", voided = true),
        )
        assertEquals(8000, LimitMath.spentOf(list, 202602))
        assertEquals(2, LimitMath.countOf(list, 202602))
        assertEquals(2000, LimitMath.kept(10000, 8000))
        assertEquals(0, LimitMath.kept(10000, 12000))
        assertFalse(LimitMath.isOver(8000, 10000))
        assertTrue(LimitMath.isOver(10000, 10000))
        assertEquals(80, LimitMath.level(8000, 10000))
        assertEquals(90, LimitMath.level(9500, 10000))
        assertEquals(100, LimitMath.level(10000, 10000))
        assertEquals(0, LimitMath.level(7950, 10000))
    }

    @Test
    fun yearKept() {
        val rules = listOf(LimitRule(202601, 10000, 0))
        val jan = monthMillis(2026, 1, 5)
        val feb = monthMillis(2026, 2, 5)
        val list = listOf(
            Expense(id = 1, amountFen = 4000, at = jan, dedupeKey = "a"),
            Expense(id = 2, amountFen = 12000, at = feb, dedupeKey = "b"),
        )
        val kept = LimitMath.yearKept(rules, list, 202602)
        assertEquals(6000 + 0, kept)
    }

    private fun monthMillis(y: Int, m: Int, d: Int): Long {
        val c = Calendar.getInstance()
        c.clear()
        c.set(y, m - 1, d, 12, 0, 0)
        return c.timeInMillis
    }
}
