package com.centum.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centum.app.core.LimitMath
import com.centum.app.core.Money
import com.centum.app.data.Repo
import com.centum.app.ui.components.CentumSheet
import com.centum.app.ui.components.tickMonth
import com.centum.app.ui.theme.LocalCentum
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text as MText

@Composable
fun AddExpenseSheet(onDismiss: () -> Unit, onSaved: (String) -> Unit) {
    val c = LocalCentum.current
    val scope = rememberCoroutineScope()
    val month = tickMonth()
    val expenses by Repo.expensesFlow().collectAsState(initial = emptyList())
    val limits by Repo.limitsFlow().collectAsState(initial = emptyList())

    val limit = LimitMath.limitFor(limits, month)
    val spent = LimitMath.spentOf(expenses, month)
    val left = LimitMath.kept(limit, spent)

    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val fen = Money.parseYuan(amount)

    CentumSheet(onDismiss = onDismiss) {
        MText("记一笔", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        MText("本月还剩 ${Money.symbol(left)}", fontSize = 12.sp, color = c.secondary)
        Spacer(Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            MText("¥", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = c.secondary)
            Spacer(Modifier.padding(start = 8.dp))
            top.yukonga.miuix.kmp.basic.TextField(
                value = TextFieldValue(amount, TextRange(amount.length)),
                onValueChange = { v -> amount = v.text.filter { it.isDigit() || it == '.' }.take(9) },
                modifier = Modifier.weight(1f),
                label = "",
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, color = c.ink),
            )
        }
        Spacer(Modifier.height(12.dp))

        top.yukonga.miuix.kmp.basic.TextField(
            value = TextFieldValue(note, TextRange(note.length)),
            onValueChange = { v -> note = v.text.take(30) },
            modifier = Modifier.fillMaxWidth(),
            label = "用途 可空",
            singleLine = true,
        )
        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                val value = fen
                if (value == null || value <= 0) {
                    onSaved("金额不对")
                } else {
                    scope.launch {
                        Repo.addExpense(value, note, "MANUAL")
                        onSaved("已记一笔")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            MText("保存", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
