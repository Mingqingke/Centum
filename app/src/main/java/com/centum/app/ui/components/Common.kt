package com.centum.app.ui.components

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.centum.app.core.Money
import com.centum.app.core.MonthClock
import com.centum.app.core.TimeX
import com.centum.app.data.Expense
import com.centum.app.ui.theme.LocalCentum
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun cardColor(): Color = LocalCentum.current.card

/** 首页三张主卡：按压时整卡轻微倾斜（Tilt）；系统关闭动画时退回 None */
@Composable
fun homePressFeedback(): PressFeedbackType {
    val ctx = LocalContext.current
    val reduce = remember {
        runCatching {
            android.provider.Settings.Global.getFloat(
                ctx.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
    return if (reduce) PressFeedbackType.None else PressFeedbackType.Tilt
}

@Composable
fun HeaderIcon(icon: ImageVector, onClick: () -> Unit) {
    val c = LocalCentum.current
    Box(
        Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(c.card)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(19.dp), tint = c.ink)
    }
}

/** 首页大卡右下角圆环：直径 7.5% 描边，spring(0.86, 420) 走进度，允许被卡片边缘裁切 */
@Composable
fun BigRing(
    fraction: Float,
    tone: Color,
    label: String,
    modifier: Modifier = Modifier,
) {
    val target = fraction.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
        label = "ring",
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val d = size.minDimension
            val stroke = d * 0.075f
            val radius = d / 2f - stroke / 2f
            drawCircle(
                color = tone.copy(alpha = 0.16f),
                radius = radius,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            val sweep = 360f * animated
            if (sweep > 0.5f) {
                drawArc(
                    color = tone,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(d / 2f - radius, d / 2f - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        top.yukonga.miuix.kmp.basic.Text(
            text = label,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = tone,
        )
    }
}

/** 首页右侧小卡：标题 13 / 数值 21 Bold / 补充 11 */
@Composable
fun MiniCard(
    title: String,
    value: String,
    sub: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = LocalCentum.current
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        colors = CardDefaults.defaultColors(color = cardColor()),
        pressFeedbackType = homePressFeedback(),
        showIndication = true,
        onClick = onClick,
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text13(title, c.secondary)
            Spacer(Modifier.height(6.dp))
            Value21(value)
            if (!sub.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text11(sub, c.secondary)
            }
        }
    }
}

@Composable
private fun Text13(text: String, color: Color) {
    top.yukonga.miuix.kmp.basic.Text(
        text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = color,
        maxLines = 1,
    )
}

@Composable
private fun Value21(text: String) {
    top.yukonga.miuix.kmp.basic.Text(
        text,
        fontSize = 21.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun Text11(text: String, color: Color) {
    top.yukonga.miuix.kmp.basic.Text(
        text,
        fontSize = 11.sp,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** 记录条目：左 用途+时间，右 金额；作废灰删除线，紧急放行标红 */
@Composable
fun ExpenseRow(e: Expense, showDivider: Boolean = true, onClick: (() -> Unit)? = null) {
    val c = LocalCentum.current
    val titleColor = when {
        e.voided -> c.secondary
        e.emergency -> c.danger
        else -> c.ink
    }
    val amountColor = when {
        e.voided -> c.secondary
        e.emergency -> c.danger
        else -> c.ink
    }
    Column(
        Modifier
            .fillMaxWidth()
            .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                top.yukonga.miuix.kmp.basic.Text(
                    text = e.note.ifBlank { if (e.source == "WECHAT") "微信支付" else "手动记账" },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                top.yukonga.miuix.kmp.basic.Text(
                    text = buildString {
                        append(TimeX.timeLabel(e.at))
                        if (e.source == "WECHAT") append("  自动记账") else append("  手动")
                        if (e.voided) append("  已作废")
                        if (e.emergency) append("  紧急放行")
                    },
                    fontSize = 11.sp,
                    color = if (e.emergency && !e.voided) c.danger.copy(alpha = 0.8f) else c.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            top.yukonga.miuix.kmp.basic.Text(
                text = "-" + Money.symbol(e.amountFen),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = amountColor,
            )
        }
        if (e.voided && e.voidReason.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            top.yukonga.miuix.kmp.basic.Text(
                text = "作废原因  " + e.voidReason,
                fontSize = 11.5.sp,
                color = c.secondary,
            )
        }
        if (e.emergency && e.emergencyReason.isNotBlank() && !e.voided) {
            Spacer(Modifier.height(4.dp))
            top.yukonga.miuix.kmp.basic.Text(
                text = "放行理由  " + e.emergencyReason,
                fontSize = 11.5.sp,
                color = c.danger.copy(alpha = 0.85f),
            )
        }
    }
    if (showDivider) {
        HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp), color = c.hairline)
    }
}

/** 通用玻璃质感底部弹层（Dialog 实现，自带返回键与点外关闭） */
@Composable
fun CentumSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalCentum.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(c.card)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                content = content,
            )
        }
    }
}

/** 当前生效月（随真实时间推进，20s 自检一次跨月） */
@Composable
fun tickMonth(): Int {
    var month by remember { mutableIntStateOf(MonthClock.tick().monthKey) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(20_000)
            val m = MonthClock.tick().monthKey
            if (m != month) month = m
        }
    }
    return month
}

/** 从系统设置回来后刷新一次 */
@Composable
fun resumeTick(): Int {
    var tick by remember { mutableIntStateOf(0) }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        tick += 1
    }
    return tick
}
