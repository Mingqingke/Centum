package com.centum.app.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.centum.app.core.AppPrefs
import com.centum.app.data.Expense
import com.centum.app.ui.screens.AddExpenseSheet
import com.centum.app.ui.screens.HomeScreen
import com.centum.app.ui.screens.LedgerScreen
import com.centum.app.ui.screens.OnboardingScreen
import com.centum.app.ui.screens.SettingsScreen
import com.centum.app.ui.screens.StatsScreen
import com.centum.app.ui.screens.VoidSheet
import com.centum.app.ui.theme.CentumTheme
import com.centum.app.ui.theme.LocalCentum
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.FloatingNavigationBar
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.ListView
import top.yukonga.miuix.kmp.icon.extended.Months
import top.yukonga.miuix.kmp.icon.extended.Settings

private data class Tab(val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("首页", MiuixIcons.Home),
    Tab("明细", MiuixIcons.ListView),
    Tab("统计", MiuixIcons.Months),
    Tab("设置", MiuixIcons.Settings),
)

private sealed interface SheetState {
    data object Add : SheetState
    data class Detail(val expense: Expense) : SheetState
}

@Composable
fun AppRoot() {
    CentumTheme {
        var onboarded by remember { mutableStateOf(AppPrefs.onboarded) }
        if (onboarded) {
            MainShell(onReplayGuide = {
                AppPrefs.onboarded = false
                onboarded = false
            })
        } else {
            OnboardingScreen(onDone = {
                AppPrefs.onboarded = true
                onboarded = true
            })
        }
    }
}

@Composable
private fun MainShell(onReplayGuide: () -> Unit) {
    val c = LocalCentum.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val notify: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    var selected by rememberSaveable { mutableIntStateOf(0) }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabs.size })
    var sheet by remember { mutableStateOf<SheetState?>(null) }

    LaunchedEffect(pagerState.currentPage) { selected = pagerState.currentPage }

    // Android 13+ 用官方 GlassNavigationBar（真实采样背景模糊）；Android 11/12 退回悬浮胶囊底栏
    val glassOn = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    // miuix-blur 声明 minSdk 33：低版本完全不触碰这些类，只走悬浮底栏
    val backdrop = if (glassOn) rememberLayerBackdrop() else null
    val glassItems = remember(glassOn) {
        if (glassOn) tabs.map { GlassNavigationItem(icon = it.icon, label = it.label) } else emptyList()
    }

    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentBottom = navInset + 92.dp

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = c.page,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
    ) { _ ->
        Box(Modifier.fillMaxSize().background(c.page)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop).background(c.page) else Modifier),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1,
                ) { page ->
                    when (page) {
                        0 -> HomeScreen(
                            bottomPadding = contentBottom,
                            onAdd = { sheet = SheetState.Add },
                            onGoLedger = { scope.launch { pagerState.animateScrollToPage(1) } },
                            onGoSettings = { scope.launch { pagerState.animateScrollToPage(3) } },
                        )
                        1 -> LedgerScreen(bottomPadding = contentBottom) { e -> sheet = SheetState.Detail(e) }
                        2 -> StatsScreen(bottomPadding = contentBottom)
                        else -> SettingsScreen(
                            bottomPadding = contentBottom,
                            onToast = notify,
                            onReplayGuide = onReplayGuide,
                        )
                    }
                }
            }

            if (backdrop != null) {
                GlassNavigationBar(
                    items = glassItems,
                    selectedIndex = selected,
                    onSelect = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
                    backdrop = backdrop,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp),
                    selectedColor = c.ink,
                    unselectedColor = c.secondary,
                )
            } else {
                FloatingNavigationBar(
                    color = c.card.copy(alpha = 0.96f),
                    cornerRadius = 30.dp,
                    horizontalOutSidePadding = 16.dp,
                    shadowElevation = 8.dp,
                    showDivider = false,
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    tabs.forEachIndexed { index, tab ->
                        FloatingNavigationBarItem(
                            selected = selected == index,
                            onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                            icon = tab.icon,
                            label = tab.label,
                        )
                    }
                }
            }
        }
    }

    when (val s = sheet) {
        SheetState.Add -> AddExpenseSheet(
            onDismiss = { sheet = null },
            onSaved = { msg ->
                sheet = null
                if (msg.isNotBlank()) notify(msg)
            },
        )
        is SheetState.Detail -> VoidSheet(
            e = s.expense,
            onDismiss = { sheet = null },
            onDone = {
                sheet = null
                notify("已作废 记录保留")
            },
        )
        null -> Unit
    }
}
