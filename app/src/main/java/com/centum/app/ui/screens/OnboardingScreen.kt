package com.centum.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centum.app.core.Perms
import com.centum.app.ui.components.resumeTick
import com.centum.app.ui.theme.LocalCentum
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text as MText
import top.yukonga.miuix.kmp.basic.TextButton

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val c = LocalCentum.current
    val ctx = LocalContext.current
    val tick = resumeTick()

    val accessOn = remember(tick) { Perms.accessibilityEnabled(ctx) }
    val overlayOn = remember(tick) { Perms.overlay(ctx) }
    val listenerOn = remember(tick) { Perms.notifyListener(ctx) }
    val notifyOn = remember(tick) { Perms.notifications(ctx) }
    val batteryOn = remember(tick) { Perms.battery(ctx) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    val missing = listOf(accessOn, overlayOn, listenerOn, notifyOn, batteryOn).count { !it }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        MText(
            "开始之前",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp, top = 10.dp),
        )
        Spacer(Modifier.height(6.dp))
        MText(
            "Centum 只用下面这些权限守住每月额度 全部手动开启 不用电脑 不用 ADB",
            fontSize = 13.sp,
            color = c.secondary,
            modifier = Modifier.padding(start = 4.dp, bottom = 16.dp),
        )

        PermCard(
            n = 1, title = "无障碍", desc = "检测到微信付款页 超限时自动退出",
            on = accessOn,
            onOpen = { Perms.jumpAccessibility(ctx) },
        )
        PermCard(
            n = 2, title = "悬浮窗", desc = "超限时全屏弹窗提示",
            on = overlayOn,
            onOpen = { Perms.jumpOverlay(ctx) },
        )
        PermCard(
            n = 3, title = "通知使用权", desc = "读取微信支付成功通知 自动记一笔",
            on = listenerOn,
            onOpen = { Perms.jumpNotifyListener(ctx) },
        )
        PermCard(
            n = 4, title = "通知权限", desc = "花到 80 和 90 时提醒",
            on = notifyOn,
            onOpen = {
                if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else Perms.jumpNotificationSettings(ctx)
            },
        )
        PermCard(
            n = 5, title = "电池无限制", desc = "防止后台被系统清掉",
            on = batteryOn,
            onOpen = { Perms.jumpBattery(ctx) },
        )
        PermCard(
            n = 6, title = "自启动", desc = "重启后服务自己回来",
            on = null,
            onOpen = { Perms.jumpAutoStart(ctx) },
        )

        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onDone,
            modifier = Modifier.fillMaxWidth(),
        ) {
            MText(
                if (missing > 0) "还有 $missing 项没开 先开始使用" else "全部就绪 开始使用",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(12.dp))
        MText(
            "所有记录只存在这台手机里 不注册 不联网",
            fontSize = 11.5.sp,
            color = c.secondary,
            modifier = Modifier.padding(bottom = 28.dp),
        )
    }
}

@Composable
private fun PermCard(n: Int, title: String, desc: String, on: Boolean?, onOpen: () -> Unit) {
    val c = LocalCentum.current
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        cornerRadius = 22.dp,
        colors = CardDefaults.defaultColors(color = c.card),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MText("$n", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.secondary)
                    Spacer(Modifier.height(0.dp))
                    MText(
                        "  $title",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (on != null) {
                        MText(
                            if (on) "  已开启" else "  未开启",
                            fontSize = 12.sp,
                            color = if (on) c.green else c.secondary,
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                MText(desc, fontSize = 12.sp, color = c.secondary)
            }
            TextButton(
                text = if (on == true) "已开" else "去开启",
                onClick = onOpen,
            )
        }
    }
}
