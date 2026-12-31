package com.centum.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centum.app.BuildConfig
import com.centum.app.R
import com.centum.app.core.AppPrefs
import com.centum.app.core.Csv
import com.centum.app.core.LimitMath
import com.centum.app.core.Money
import com.centum.app.core.Perms
import com.centum.app.core.PinLock
import com.centum.app.core.TimeX
import com.centum.app.data.Repo
import com.centum.app.ui.components.CentumSheet
import com.centum.app.ui.components.resumeTick
import com.centum.app.ui.components.tickMonth
import com.centum.app.ui.theme.LocalCentum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.basic.Text as MText
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.ChevronForward

private enum class SettingsPage { HOME, LIMIT, GUARD, PERMS, DATA, ABOUT }

private enum class PinStep { NONE, SET, CONFIRM, VERIFY, VERIFY_OLD, AMOUNT }

@Composable
fun SettingsScreen(bottomPadding: Dp, onToast: (String) -> Unit, onReplayGuide: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(SettingsPage.HOME) }
    BackHandler(enabled = page != SettingsPage.HOME) { page = SettingsPage.HOME }
    AnimatedContent(
        targetState = page,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
        label = "settingsPage",
    ) { current ->
        when (current) {
            SettingsPage.HOME -> SettingsHome(bottomPadding) { page = it }
            SettingsPage.LIMIT -> LimitPage(bottomPadding, onToast) { page = SettingsPage.HOME }
            SettingsPage.GUARD -> GuardPage(bottomPadding) { page = SettingsPage.HOME }
            SettingsPage.PERMS -> PermsPage(bottomPadding) { page = SettingsPage.HOME }
            SettingsPage.DATA -> DataPage(bottomPadding, onToast) { page = SettingsPage.HOME }
            SettingsPage.ABOUT -> AboutPage(bottomPadding, onToast, onReplayGuide) { page = SettingsPage.HOME }
        }
    }
}

/* ---------------- 设置首页 ---------------- */

@Composable
private fun SettingsHome(bottomPadding: Dp, onOpen: (SettingsPage) -> Unit) {
    val c = LocalCentum.current
    val ctx = LocalContext.current
    val tick = resumeTick()
    val month = tickMonth()
    val limits by Repo.limitsFlow().collectAsState(initial = emptyList())
    val releases by Repo.releasesFlow().collectAsState(initial = emptyList())

    val limit = LimitMath.limitFor(limits, month)
    val releaseUsed = releases.any { it.monthKey == month }
    val permOn = listOf(
        Perms.accessibilityEnabled(ctx), Perms.overlay(ctx), Perms.notifyListener(ctx),
        Perms.notifications(ctx), Perms.battery(ctx),
    ).count { it }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 14.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            MText("设置", fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            MText(
                "Centum ${BuildConfig.VERSION_NAME}",
                fontSize = 12.sp,
                color = c.secondary,
                modifier = Modifier.padding(bottom = 7.dp),
            )
        }

        Section("额度") {
            EntryRow("限额与放行", "本月 ${Money.symbol(limit)} · 放行${if (releaseUsed) "已用完" else "剩 1 次"}") {
                onOpen(SettingsPage.LIMIT)
            }
        }
        Section("自动化") {
            EntryRow("拦截与记账", "超限拦截 · 自动记账 · 自检") { onOpen(SettingsPage.GUARD) }
            EntryRow("权限", "$permOn / 5 已开启") { onOpen(SettingsPage.PERMS) }
        }
        Section("本机") {
            EntryRow("数据", "导出 CSV · 识别记录 · 日期异常") { onOpen(SettingsPage.DATA) }
            EntryRow("关于", "作者 青 · 版本 ${BuildConfig.VERSION_NAME}") { onOpen(SettingsPage.ABOUT) }
        }

        Spacer(Modifier.height(bottomPadding + 24.dp))
    }
}

/* ---------------- 限额与放行 ---------------- */

@Composable
private fun LimitPage(bottomPadding: Dp, onToast: (String) -> Unit, onBack: () -> Unit) {
    val c = LocalCentum.current
    val scope = rememberCoroutineScope()
    val month = tickMonth()
    val limits by Repo.limitsFlow().collectAsState(initial = emptyList())
    val releases by Repo.releasesFlow().collectAsState(initial = emptyList())

    val nextKey = TimeX.nextMonthKey(month)
    val currentLimit = LimitMath.limitFor(limits, month)
    val pendingExact = limits.firstOrNull { it.monthKey == nextKey }?.limitFen
    val hasPending = pendingExact != null && pendingExact != currentLimit
    val pendingLimit = pendingExact ?: currentLimit
    val releaseThisMonth = releases.firstOrNull { it.monthKey == month }

    var step by remember { mutableStateOf(PinStep.NONE) }
    var pinChange by remember { mutableStateOf(false) }
    var firstPin by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }
    var limitInput by remember { mutableStateOf("") }

    val openLimitEditor: () -> Unit = {
        pinInput = ""
        pinError = ""
        firstPin = ""
        pinChange = false
        step = if (PinLock.hasPin()) PinStep.VERIFY else PinStep.SET
    }
    val openPinChange: () -> Unit = {
        pinInput = ""
        pinError = ""
        firstPin = ""
        pinChange = true
        step = if (PinLock.hasPin()) PinStep.VERIFY_OLD else PinStep.SET
    }

    PageColumn(bottomPadding) {
        SubHeader("限额与放行", onBack)
        Section("月限额") {
            RowItem("本月限额", value = Money.symbol(currentLimit))
            RowItem(
                title = "下月限额",
                subtitle = if (hasPending) "${TimeX.monthOf(nextKey)} 月 1 日生效" else "改了要等下月 1 号才生效",
                value = Money.symbol(pendingLimit),
            )
            RowItem("修改下月限额", subtitle = "需要输入验证密码", showArrow = true, onClick = openLimitEditor)
            RowItem(
                title = "修改验证密码",
                subtitle = "改限额前要输入的那串 忘了只能清应用数据",
                value = if (PinLock.hasPin()) "已设置" else "未设置",
                valueColor = if (PinLock.hasPin()) c.green else c.secondary,
                showArrow = true,
                onClick = openPinChange,
            )
        }
        Section("紧急放行") {
            RowItem(
                title = "本月放行",
                subtitle = releaseThisMonth?.let { "理由 ${it.reason}" } ?: "弹窗里长按 10 秒 填理由后放行一笔",
                value = if (releaseThisMonth != null) "已用完" else "剩 1 次",
                valueColor = if (releaseThisMonth != null) c.secondary else c.green,
            )
        }
        Spacer(Modifier.height(24.dp))
    }

    if (step != PinStep.NONE) {
        CentumSheet(onDismiss = { step = PinStep.NONE }) {
            when (step) {
                PinStep.SET, PinStep.CONFIRM, PinStep.VERIFY, PinStep.VERIFY_OLD -> {
                    val title = when (step) {
                        PinStep.SET -> if (pinChange) "设置新密码" else "设置验证密码"
                        PinStep.CONFIRM -> "再输一次"
                        PinStep.VERIFY_OLD -> "输入旧密码"
                        else -> "输入验证密码"
                    }
                    val hint = when (step) {
                        PinStep.SET -> "以后每次改限额都要输这个密码 至少 4 位"
                        PinStep.CONFIRM -> "和刚才那串保持一致"
                        PinStep.VERIFY_OLD -> "验证通过才能换新密码"
                        else -> "验证通过才能改下月限额"
                    }
                    MText(title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    MText(hint, fontSize = 12.sp, color = c.secondary)
                    Spacer(Modifier.height(16.dp))
                    top.yukonga.miuix.kmp.basic.TextField(
                        value = TextFieldValue(pinInput, TextRange(pinInput.length)),
                        onValueChange = { v ->
                            pinInput = v.text.filter { it.isDigit() }.take(8)
                            pinError = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = "",
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        textStyle = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, color = c.ink),
                    )
                    if (pinError.isNotBlank()) {
                        MText(pinError, fontSize = 12.sp, color = c.danger)
                        Spacer(Modifier.height(8.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            when (step) {
                                PinStep.SET -> {
                                    if (pinInput.length < 4) {
                                        pinError = "至少 4 位数字"
                                    } else {
                                        firstPin = pinInput
                                        pinInput = ""
                                        step = PinStep.CONFIRM
                                    }
                                }
                                PinStep.CONFIRM -> {
                                    if (pinInput != firstPin) {
                                        pinError = "两次不一样"
                                        pinInput = ""
                                    } else {
                                        PinLock.set(firstPin)
                                        pinInput = ""
                                        firstPin = ""
                                        if (pinChange) {
                                            step = PinStep.NONE
                                            onToast("验证密码已改好")
                                        } else {
                                            limitInput = Money.yuan(pendingLimit)
                                            step = PinStep.AMOUNT
                                        }
                                    }
                                }
                                PinStep.VERIFY_OLD -> {
                                    if (!PinLock.verify(pinInput)) {
                                        pinError = "密码不对"
                                        pinInput = ""
                                    } else {
                                        pinInput = ""
                                        step = PinStep.SET
                                    }
                                }
                                PinStep.VERIFY -> {
                                    if (!PinLock.verify(pinInput)) {
                                        pinError = "密码不对"
                                        pinInput = ""
                                    } else {
                                        pinInput = ""
                                        limitInput = Money.yuan(pendingLimit)
                                        step = PinStep.AMOUNT
                                    }
                                }
                                else -> Unit
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        MText("下一步", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                PinStep.AMOUNT -> {
                    MText("下月限额", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    MText(
                        "${TimeX.monthOf(nextKey)} 月 1 号生效 本月仍是 ${Money.symbol(currentLimit)}",
                        fontSize = 12.sp,
                        color = c.secondary,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MText("¥", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = c.secondary)
                        Spacer(Modifier.width(8.dp))
                        top.yukonga.miuix.kmp.basic.TextField(
                            value = TextFieldValue(limitInput, TextRange(limitInput.length)),
                            onValueChange = { v -> limitInput = v.text.filter { it.isDigit() || it == '.' }.take(8) },
                            modifier = Modifier.weight(1f),
                            label = "",
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, color = c.ink),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val fen = Money.parseYuan(limitInput)
                            if (fen == null || fen <= 0) {
                                onToast("金额不对")
                            } else {
                                scope.launch {
                                    Repo.setNextMonthLimit(fen)
                                    step = PinStep.NONE
                                    onToast("已设置 ${TimeX.monthOf(nextKey)} 月 1 号生效")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        MText("保存", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                else -> Unit
            }
        }
    }
}

/* ---------------- 拦截与记账 ---------------- */

@Composable
private fun GuardPage(bottomPadding: Dp, onBack: () -> Unit) {
    val c = LocalCentum.current
    val ctx = LocalContext.current
    val tick = resumeTick()
    val month = tickMonth()
    val accessOn = remember(tick) { Perms.accessibilityEnabled(ctx) }
    val listenerOn = remember(tick) { Perms.notifyListener(ctx) }
    var guard by remember(tick) { mutableStateOf(AppPrefs.guardEnabled) }
    var autoBook by remember(tick) { mutableStateOf(AppPrefs.autoBookEnabled) }

    PageColumn(bottomPadding) {
        SubHeader("拦截与记账", onBack)
        Section("超限拦截") {
            SwitchRow("超限拦截", "本月花满后退出微信付款页 并弹全屏提示", guard) {
                guard = it
                AppPrefs.guardEnabled = it
            }
            RowItem(
                title = "无障碍",
                subtitle = "检测微信付款页面",
                value = if (accessOn) "已开启" else "未开启",
                valueColor = if (accessOn) c.green else c.secondary,
                showArrow = true,
            ) { Perms.jumpAccessibility(ctx) }
            RowItem(
                title = "本月已拦截",
                subtitle = "进付款页被退回的次数",
                value = if (AppPrefs.blockMonth == month) "${AppPrefs.blockCount} 次" else "0 次",
            )
            RowItem(
                title = "最近识别到的付款页",
                subtitle = AppPrefs.lastDetectText.ifBlank { "还没有记录" },
                value = AppPrefs.lastDetectRule,
                valueColor = c.green,
            )
        }
        Section("自动记账") {
            SwitchRow("自动记账", "只读微信支付成功通知 只记支出", autoBook) {
                autoBook = it
                AppPrefs.autoBookEnabled = it
            }
            RowItem(
                title = "通知使用权",
                subtitle = "读取微信支付通知",
                value = if (listenerOn) "已开启" else "未开启",
                valueColor = if (listenerOn) c.green else c.secondary,
                showArrow = true,
            ) { Perms.jumpNotifyListener(ctx) }
            RowItem(
                title = "最近自动入账",
                subtitle = AppPrefs.lastNotifyText.ifBlank { "还没有记录" },
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

/* ---------------- 权限 ---------------- */

@Composable
private fun PermsPage(bottomPadding: Dp, onBack: () -> Unit) {
    val c = LocalCentum.current
    val ctx = LocalContext.current
    val tick = resumeTick()
    val accessOn = remember(tick) { Perms.accessibilityEnabled(ctx) }
    val overlayOn = remember(tick) { Perms.overlay(ctx) }
    val listenerOn = remember(tick) { Perms.notifyListener(ctx) }
    val notifyOn = remember(tick) { Perms.notifications(ctx) }
    val batteryOn = remember(tick) { Perms.battery(ctx) }

    PageColumn(bottomPadding) {
        SubHeader("权限", onBack)
        Section("必开") {
            PermItem("无障碍", "检测微信付款页面", accessOn) { Perms.jumpAccessibility(ctx) }
            PermItem("悬浮窗", "全屏拦截提示", overlayOn) { Perms.jumpOverlay(ctx) }
            PermItem("通知使用权", "自动读取微信支付通知", listenerOn) { Perms.jumpNotifyListener(ctx) }
        }
        Section("提醒与后台") {
            PermItem("通知权限", "80 90 提醒通知", notifyOn) { Perms.jumpNotificationSettings(ctx) }
            PermItem("电池无限制", "防止后台被系统杀掉", batteryOn) { Perms.jumpBattery(ctx) }
            RowItem("自启动", subtitle = "重启后服务能自己回来", showArrow = true) { Perms.jumpAutoStart(ctx) }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PermItem(title: String, subtitle: String, on: Boolean, onClick: () -> Unit) {
    val c = LocalCentum.current
    RowItem(
        title = title,
        subtitle = subtitle,
        value = if (on) "已开启" else "未开启",
        valueColor = if (on) c.green else c.secondary,
        showArrow = true,
        onClick = onClick,
    )
}

/* ---------------- 数据 ---------------- */

@Composable
private fun DataPage(bottomPadding: Dp, onToast: (String) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val month = tickMonth()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    val text = Csv.build(Repo.allExpenses())
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(text.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.isSuccess
                onToast(if (ok) "已导出 CSV" else "导出失败")
            }
        }
    }

    PageColumn(bottomPadding) {
        SubHeader("数据", onBack)
        Section("备份") {
            RowItem("导出 CSV", subtitle = "时间 金额 用途 作废与放行理由", showArrow = true) {
                exportLauncher.launch("centum-backup.csv")
            }
        }
        Section("记录") {
            RowItem(
                title = "本月已拦截",
                subtitle = "进付款页被退回的次数",
                value = if (AppPrefs.blockMonth == month) "${AppPrefs.blockCount} 次" else "0 次",
            )
            RowItem(
                title = "最近识别到的付款页",
                subtitle = AppPrefs.lastDetectText.ifBlank { "还没有记录" },
                value = AppPrefs.lastDetectRule,
            )
            RowItem(
                title = "最近自动入账",
                subtitle = AppPrefs.lastNotifyText.ifBlank { "还没有记录" },
            )
            RowItem(
                title = "上次运行",
                subtitle = "每次打开都会记下",
                value = if (AppPrefs.lastRunAt > 0) TimeX.stamp(AppPrefs.lastRunAt) else "",
            )
            if (AppPrefs.tamperCount > 0) {
                RowItem(
                    title = "系统日期异常",
                    subtitle = "${AppPrefs.tamperNote}  第 ${AppPrefs.tamperCount} 次  限额没有重置",
                    value = TimeX.stamp(AppPrefs.tamperAt),
                    valueColor = LocalCentum.current.danger,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/* ---------------- 关于 ---------------- */

@Composable
private fun AboutPage(bottomPadding: Dp, onToast: (String) -> Unit, onReplayGuide: () -> Unit, onBack: () -> Unit) {
    val c = LocalCentum.current
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current

    PageColumn(bottomPadding) {
        SubHeader("关于", onBack)

        Column(
            Modifier.fillMaxWidth().padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.avatar),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(88.dp).clip(RoundedCornerShape(28.dp)),
            )
            Spacer(Modifier.height(14.dp))
            MText("Centum", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            MText("守 住 每 一 个 一 百 元", fontSize = 12.sp, color = c.secondary)
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier.clip(RoundedCornerShape(12.dp)).background(c.mint).padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                MText("${BuildConfig.VERSION_NAME} 正式版", fontSize = 12.sp, color = c.ink, fontWeight = FontWeight.Medium)
            }
        }

        Section("作者") {
            Row(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    MText("青", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(2.dp))
                    MText("设计与开发", fontSize = 12.sp, color = c.secondary)
                }
                MText("拼将一生休\n尽君一日欢", fontSize = 11.5.sp, color = c.secondary, textAlign = TextAlign.End)
            }
        }

        Section("联系作者") {
            ContactRowArrow("微信", "M_qk1127") {
                clipboard.setText(AnnotatedString("M_qk1127"))
                val ok = runCatching {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("weixin://")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.isSuccess
                onToast(if (ok) "微信号已复制 打开微信粘贴搜索" else "微信号已复制")
            }
            ContactRowArrow("QQ", "1908976218") {
                clipboard.setText(AnnotatedString("1908976218"))
                val ok = runCatching {
                    ctx.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("mqqwpa://im/chat?chat_type=wpa&uin=1908976218&version=1"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }.isSuccess
                onToast(if (ok) "正在打开 QQ" else "QQ 号已复制")
            }
            ContactRowArrow("抖音", "Ence11") {
                clipboard.setText(AnnotatedString("Ence11"))
                val ok = runCatching {
                    ctx.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://v.douyin.com/I02lPKtENLw/"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }.isSuccess
                onToast(if (ok) "正在打开抖音主页" else "账号已复制")
            }
        }

        Section("版本与说明") {
            RowItem("版本", value = BuildConfig.VERSION_NAME)
            RowItem("开源组件", subtitle = "MIUI X · Jetpack Compose · Room")
            RowItem("重新查看权限引导", showArrow = true) { onReplayGuide() }
        }

        Spacer(Modifier.height(10.dp))
        MText(
            "所有记录只存在这台手机里 不注册 不联网 不上传",
            fontSize = 11.5.sp,
            color = c.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        )
        Spacer(Modifier.height(24.dp))
    }
}


@Composable
private fun ContactRowArrow(label: String, value: String, onClick: () -> Unit) {
    ArrowPreference(title = label, summary = value, onClick = onClick)
}

/* ---------------- 公共件 ---------------- */

@Composable
private fun PageColumn(bottomPadding: Dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        content()
        Spacer(Modifier.height(bottomPadding + 24.dp))
    }
}

@Composable
private fun SubHeader(title: String, onBack: () -> Unit) {
    val c = LocalCentum.current
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(42.dp).clip(CircleShape).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(MiuixIcons.Back, "返回", Modifier.size(20.dp), tint = c.ink)
        }
        Spacer(Modifier.width(2.dp))
        MText(title, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalCentum.current
    Column(Modifier.fillMaxWidth()) {
        SmallTitle(text = title)
        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = CardDefaults.InsideMargin,
            colors = CardDefaults.defaultColors(color = c.card),
            content = content,
        )
    }
}


@Composable
private fun EntryRow(title: String, subtitle: String, onClick: () -> Unit) {
    ArrowPreference(
        title = title,
        summary = subtitle.ifBlank { null },
        onClick = onClick,
    )
}

@Composable
private fun RowItem(
    title: String,
    subtitle: String = "",
    value: String = "",
    valueColor: Color? = null,
    showArrow: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val c = LocalCentum.current
    ArrowPreference(
        title = title,
        summary = subtitle.ifBlank { null },
        endActions = {
            if (value.isNotBlank()) {
                MText(value, fontSize = 13.sp, color = valueColor ?: c.secondary)
            }
        },
        onClick = onClick ?: {},
    )
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    SwitchPreference(
        checked = checked,
        onCheckedChange = onChange,
        title = title,
        summary = subtitle.ifBlank { null },
    )
}
