package com.centum.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centum.app.core.AppPrefs
import com.centum.app.core.LimitMath
import com.centum.app.core.Money
import com.centum.app.core.TimeX
import com.centum.app.data.Repo
import com.centum.app.ui.components.BigRing
import com.centum.app.ui.components.ExpenseRow
import com.centum.app.ui.components.HeaderIcon
import com.centum.app.ui.components.MiniCard
import com.centum.app.ui.components.cardColor
import com.centum.app.ui.components.homePressFeedback
import com.centum.app.ui.components.tickMonth
import com.centum.app.ui.theme.LocalCentum
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text as MText
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Settings

@Composable
fun HomeScreen(
    bottomPadding: Dp,
    onAdd: () -> Unit,
    onGoLedger: () -> Unit,
    onGoSettings: () -> Unit,
) {
    val c = LocalCentum.current
    val expenses by Repo.expensesFlow().collectAsState(initial = emptyList())
    val limits by Repo.limitsFlow().collectAsState(initial = emptyList())
    val releases by Repo.releasesFlow().collectAsState(initial = emptyList())
    val month = tickMonth()

    val limit = LimitMath.limitFor(limits, month)
    val spent = LimitMath.spentOf(expenses, month)
    val left = LimitMath.kept(limit, spent)
    val over = LimitMath.isOver(spent, limit)
    val level = LimitMath.level(spent, limit)
    val fraction = if (limit > 0) (spent.toFloat() / limit).coerceIn(0f, 1f) else 0f
    val yearStart = maxOf(TimeX.yearOf(month) * 100 + 1, AppPrefs.installMonth)
    val yearKept = LimitMath.yearKept(limits, expenses, month, yearStart)
    val daysLeft = (TimeX.daysInMonth(month) - TimeX.dayOfMonth(System.currentTimeMillis()) + 1).coerceAtLeast(1)
    val perDay = if (!over) left / daysLeft else 0
    val releaseUsed = releases.any { it.monthKey == month }
    val recent = remember(expenses) { expenses.take(4) }

    val screenW = LocalConfiguration.current.screenWidthDp.dp
    val wide = screenW >= 840.dp
    val rightW = if (wide) 150.dp else 104.dp
    val heroH = if (wide) 250.dp else 216.dp

    val heroColor = when {
        over -> c.dangerBg
        level >= 80 -> c.amberBg
        else -> c.mint
    }
    val heroInk = when {
        over -> c.dangerInk
        level >= 80 -> c.amberInk
        else -> c.ink
    }
    val ringTone = when {
        over -> c.danger
        level >= 80 -> c.amber
        else -> c.green
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, top = 8.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MText("首页", fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                MText(
                    TimeX.shortLabel(month),
                    fontSize = 13.sp,
                    color = c.secondary,
                    modifier = Modifier.padding(end = 10.dp),
                )
                HeaderIcon(MiuixIcons.Settings) { onGoSettings() }
            }

            Row(
                Modifier.fillMaxWidth().height(heroH),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Card(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    cornerRadius = 26.dp,
                    colors = CardDefaults.defaultColors(color = heroColor, contentColor = heroInk),
                    pressFeedbackType = homePressFeedback(),
                    showIndication = true,
                    onClick = onGoLedger,
                ) {
                    Box(Modifier.fillMaxSize()) {
                        Column(Modifier.padding(start = 18.dp, top = 18.dp, end = 16.dp)) {
                            MText(
                                if (over) "本月已用完" else "本月还剩",
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 26.sp,
                                color = heroInk,
                            )
                            Spacer(Modifier.height(2.dp))
                            MText(
                                if (over) "¥ 0" else Money.symbol(left),
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = heroInk,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(6.dp))
                            MText(
                                "已花 ${Money.yuan(spent)} · 限额 ${Money.yuan(limit)}",
                                fontSize = 12.5.sp,
                                color = heroInk.copy(alpha = 0.72f),
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(4.dp))
                            MText(
                                if (over) "下月 1 号恢复" else "今天还能花 ${Money.symbol(perDay)}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = heroInk.copy(alpha = 0.62f),
                                maxLines = 1,
                            )
                        }
                        BigRing(
                            fraction = fraction,
                            tone = ringTone,
                            label = "${(fraction * 100).toInt()}%",
                            modifier = Modifier
                                .size(148.dp)
                                .align(Alignment.BottomEnd)
                                .offset(x = 22.dp, y = 26.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.width(rightW).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MiniCard(
                        title = "今年守住",
                        value = Money.symbol(yearKept),
                        sub = "${TimeX.yearOf(month)} 年",
                        modifier = Modifier.weight(1f),
                        onClick = onGoLedger,
                    )
                    MiniCard(
                        title = "紧急放行",
                        value = if (releaseUsed) "已用完" else "剩 1 次",
                        sub = "每月 1 次",
                        modifier = Modifier.weight(1f),
                        onClick = onGoLedger,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MText("最近记录", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                MText(
                    "全部明细",
                    fontSize = 13.sp,
                    color = c.secondary,
                    modifier = Modifier.clickable(onClick = onGoLedger).padding(6.dp),
                )
            }

            Spacer(Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                colors = CardDefaults.defaultColors(color = cardColor()),
            ) {
                Column {
                    if (recent.isEmpty()) {
                        MText(
                            "还没有支出  点右下角记一笔",
                            fontSize = 13.sp,
                            color = c.secondary,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 26.dp),
                        )
                    } else {
                        recent.forEachIndexed { index, e ->
                            ExpenseRow(e, showDivider = index < recent.lastIndex, onClick = onGoLedger)
                        }
                    }
                }
            }

            Spacer(Modifier.height(bottomPadding + 100.dp))
        }

        Card(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = bottomPadding + 18.dp)
                .size(60.dp),
            cornerRadius = 30.dp,
            colors = CardDefaults.defaultColors(color = c.ink, contentColor = c.card),
            pressFeedbackType = homePressFeedback(),
            showIndication = true,
            onClick = onAdd,
        ) {
            Box(
                Modifier.fillMaxSize().clip(CircleShape).background(c.ink),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MiuixIcons.Add, "记一笔", Modifier.size(24.dp), tint = c.card)
            }
        }
    }
}
