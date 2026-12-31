package com.centum.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centum.app.core.AppPrefs
import com.centum.app.core.LimitMath
import com.centum.app.core.Money
import com.centum.app.core.TimeX
import com.centum.app.data.Repo
import com.centum.app.ui.components.tickMonth
import com.centum.app.ui.theme.LocalCentum
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text as MText

@Composable
fun StatsScreen(bottomPadding: Dp) {
    val c = LocalCentum.current
    val expenses by Repo.expensesFlow().collectAsState(initial = emptyList())
    val limits by Repo.limitsFlow().collectAsState(initial = emptyList())
    val month = tickMonth()
    val year = TimeX.yearOf(month)
    val yearStart = maxOf(TimeX.yearOf(month) * 100 + 1, AppPrefs.installMonth)
    val yearKept = LimitMath.yearKept(limits, expenses, month, yearStart)
    val monthsSoFar = (1..TimeX.monthOf(month)).filter { year * 100 + it >= yearStart }
    val keptMonths = monthsSoFar.count { LimitMath.spentOf(expenses, year * 100 + it) <= LimitMath.limitFor(limits, year * 100 + it) }
    val overMonths = monthsSoFar.size - keptMonths

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        MText(
            "统计",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 14.dp),
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            colors = CardDefaults.defaultColors(color = c.mint, contentColor = c.ink),
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp)) {
                MText("今年累计守住", fontSize = 13.sp, color = c.secondary)
                Spacer(Modifier.height(4.dp))
                MText(Money.symbol(yearKept), fontSize = 34.sp, fontWeight = FontWeight.Bold, color = c.ink)
                Spacer(Modifier.height(4.dp))
                MText("$year 年 · 守住 $keptMonths 个月 · 超支 $overMonths 个月", fontSize = 12.sp, color = c.secondary)
                Spacer(Modifier.height(18.dp))

                Row(
                    Modifier.fillMaxWidth().height(110.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    for (m in 1..12) {
                        val key = year * 100 + m
                        val spentM = LimitMath.spentOf(expenses, key)
                        val limitM = LimitMath.limitFor(limits, key)
                        val future = key > month
                        val frac = if (limitM > 0) (spentM.toFloat() / limitM).coerceIn(0f, 1f) else 0f
                        val overM = LimitMath.isOver(spentM, limitM)
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp)
                                    .fillMaxHeight(if (future) 0.035f else frac.coerceAtLeast(0.05f))
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        when {
                                            future -> c.secondary.copy(alpha = 0.18f)
                                            overM -> c.danger
                                            else -> c.green
                                        },
                                    ),
                            )
                            Spacer(Modifier.height(5.dp))
                            MText(
                                "$m",
                                fontSize = 9.sp,
                                color = if (key == month) c.ink else c.secondary,
                                fontWeight = if (key == month) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        MText(
            "月度",
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            colors = CardDefaults.defaultColors(color = c.card),
        ) {
            Column {
                val months = TimeX.monthOf(month)
                for (m in months downTo 1) {
                    val key = year * 100 + m
                    val spentM = LimitMath.spentOf(expenses, key)
                    val limitM = LimitMath.limitFor(limits, key)
                    val overM = LimitMath.isOver(spentM, limitM)
                    val keptM = LimitMath.kept(limitM, spentM)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MText("$m 月", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        MText(
                            "已花 ${Money.yuan(spentM)} / ${Money.yuan(limitM)}",
                            fontSize = 12.sp,
                            color = c.secondary,
                            modifier = Modifier.padding(end = 10.dp),
                        )
                        MText(
                            if (overM) "超 ${Money.yuan(spentM - limitM)}" else "守住 ${Money.yuan(keptM)}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (overM) c.danger else c.green,
                        )
                    }
                    if (m > 1) HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp), color = c.hairline)
                }
            }
        }

        Spacer(Modifier.height(bottomPadding + 24.dp))
    }
}
