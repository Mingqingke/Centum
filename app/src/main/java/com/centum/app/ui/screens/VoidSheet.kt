package com.centum.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centum.app.core.Money
import com.centum.app.core.TimeX
import com.centum.app.data.Expense
import com.centum.app.data.Repo
import com.centum.app.ui.components.CentumSheet
import com.centum.app.ui.theme.LocalCentum
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text as MText

@Composable
fun VoidSheet(e: Expense, onDismiss: () -> Unit, onDone: () -> Unit) {
    val c = LocalCentum.current
    val scope = rememberCoroutineScope()
    var reason by remember { mutableStateOf("") }

    CentumSheet(onDismiss = onDismiss) {
        MText("这笔支出", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        MText(
            "-" + Money.symbol(e.amountFen),
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = if (e.emergency) c.danger else c.ink,
        )
        Spacer(Modifier.height(4.dp))
        MText(
            listOf(
                TimeX.stamp(e.at),
                e.note.ifBlank { if (e.source == "WECHAT") "微信支付" else "手动记账" },
                if (e.source == "WECHAT") "自动记账" else "手动",
            ).joinToString("  "),
            fontSize = 12.sp,
            color = c.secondary,
        )
        if (e.emergency) {
            Spacer(Modifier.height(6.dp))
            MText("紧急放行  ${e.emergencyReason}", fontSize = 12.sp, color = c.danger)
        }
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = c.hairline)

        if (e.voided) {
            Spacer(Modifier.height(14.dp))
            MText("已作废", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.secondary)
            Spacer(Modifier.height(4.dp))
            MText("作废原因  ${e.voidReason}", fontSize = 13.sp, color = c.secondary)
            Spacer(Modifier.height(18.dp))
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                MText("关闭", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Spacer(Modifier.height(12.dp))
            MText("记录不能删除 只能作废 作废后会保留痕迹和原因", fontSize = 12.sp, color = c.secondary)
            Spacer(Modifier.height(14.dp))
            top.yukonga.miuix.kmp.basic.TextField(
                value = TextFieldValue(reason, TextRange(reason.length)),
                onValueChange = { v -> reason = v.text.take(30) },
                modifier = Modifier.fillMaxWidth(),
                label = "作废原因 必填",
                singleLine = true,
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    if (reason.isBlank()) return@Button
                    scope.launch {
                        Repo.voidExpense(e.id, reason)
                        onDone()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = reason.isNotBlank(),
            ) {
                MText("确认作废", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
