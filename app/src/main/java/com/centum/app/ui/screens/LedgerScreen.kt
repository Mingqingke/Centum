package com.centum.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centum.app.core.LimitMath
import com.centum.app.core.Money
import com.centum.app.core.TimeX
import com.centum.app.data.Expense
import com.centum.app.data.Repo
import com.centum.app.ui.components.ExpenseRow
import com.centum.app.ui.components.tickMonth
import com.centum.app.ui.theme.LocalCentum
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text as MText
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.ChevronForward

@Composable
fun LedgerScreen(bottomPadding: Dp, onOpen: (Expense) -> Unit) {
    val c = LocalCentum.current
    val expenses by Repo.expensesFlow().collectAsState(initial = emptyList())
    val limits by Repo.limitsFlow().collectAsState(initial = emptyList())
    val thisMonth = tickMonth()
    var month by rememberSaveable { mutableIntStateOf(thisMonth) }

    val list = remember(expenses, month) {
        expenses.filter { TimeX.monthKey(it.at) == month }
    }
    val spent = LimitMath.spentOf(expenses, month)
    val limit = LimitMath.limitFor(limits, month)
    val days = remember(list) {
        list.groupBy { TimeX.dayKey(it.at) }.toList().sortedByDescending { it.first }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding + 24.dp),
    ) {
        item(key = "title") {
            MText(
                "明细",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 14.dp),
            )
        }
        item(key = "month") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                colors = CardDefaults.defaultColors(color = c.card),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).clickable { month = TimeX.prevMonthKey(month) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(MiuixIcons.ChevronBackward, "上个月", Modifier.size(20.dp), tint = c.ink)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        MText(TimeX.label(month), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        MText(
                            "已花 ${Money.yuan(spent)} · 限额 ${Money.yuan(limit)}",
                            fontSize = 11.5.sp,
                            color = c.secondary,
                        )
                    }
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(enabled = month < thisMonth) {
                                if (month < thisMonth) month = TimeX.nextMonthKey(month)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            MiuixIcons.ChevronForward,
                            "下个月",
                            Modifier.size(20.dp),
                            tint = if (month < thisMonth) c.ink else c.secondary.copy(alpha = 0.3f),
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        if (days.isEmpty()) {
            item(key = "empty") {
                MText(
                    "这个月还没有支出",
                    fontSize = 13.sp,
                    color = c.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                )
            }
        }

        days.forEach { (day, entries) ->
            item(key = "h$day") {
                Row(
                    Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MText(
                        TimeX.dayLabel(entries.first().at),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.secondary,
                        modifier = Modifier.weight(1f),
                    )
                    val daySum = entries.filter { !it.voided }.sumOf { it.amountFen }
                    MText("当日 ${Money.symbol(daySum)}", fontSize = 12.sp, color = c.secondary)
                }
            }
            item(key = "c$day") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    colors = CardDefaults.defaultColors(color = c.card),
                ) {
                    Column {
                        entries.forEachIndexed { i, e ->
                            ExpenseRow(e, showDivider = i < entries.lastIndex, onClick = { onOpen(e) })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
