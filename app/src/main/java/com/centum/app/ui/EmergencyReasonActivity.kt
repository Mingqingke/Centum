package com.centum.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.centum.app.data.Repo
import com.centum.app.ui.theme.CentumTheme
import com.centum.app.ui.theme.LocalCentum
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text as MText

class EmergencyReasonActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CentumTheme {
                EmergencyScreen(onFinish = { finish() })
            }
        }
    }
}

@Composable
private fun EmergencyScreen(onFinish: () -> Unit) {
    val c = LocalCentum.current
    val scope = rememberCoroutineScope()
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.page)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(20.dp))
        MText("紧急放行", fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        MText("每月只有 1 次  放行后当月不再放行", fontSize = 13.sp, color = c.secondary)
        Spacer(Modifier.height(22.dp))

        MText("写一句理由", fontSize = 13.sp, color = c.secondary)
        Spacer(Modifier.height(8.dp))
        top.yukonga.miuix.kmp.basic.TextField(
            value = TextFieldValue(reason, TextRange(reason.length)),
            onValueChange = { v -> reason = v.text.take(40); error = "" },
            modifier = Modifier.fillMaxWidth(),
            label = "比如 买药 或 回家的车费",
            singleLine = true,
        )
        Spacer(Modifier.height(22.dp))

        Button(
            onClick = {
                if (reason.isBlank()) {
                    error = "理由不能空"
                } else {
                    scope.launch {
                        val ok = Repo.grantRelease(reason)
                        if (ok) onFinish() else error = "本月已经用过了"
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            MText("确认放行", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }

        if (error.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            MText(error, fontSize = 13.sp, color = c.danger)
        }

        Spacer(Modifier.height(14.dp))
        MText(
            "放行后 3 分钟内这一笔付款会记成红色 并保存理由",
            fontSize = 12.sp,
            color = c.secondary,
        )
    }
}
