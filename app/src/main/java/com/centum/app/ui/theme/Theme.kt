package com.centum.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/** 与 MEMORA / SCOPE 一致的色板：中性灰页面 + 薄荷绿主卡 + 一枚绿色做状态 */
@Immutable
data class CentumColors(
    val dark: Boolean,
    val page: Color,
    val card: Color,
    val ink: Color,
    val secondary: Color,
    val hairline: Color,
    val mint: Color,
    val mintEdge: Color,
    val green: Color,
    val danger: Color,
    val dangerBg: Color,
    val dangerInk: Color,
    val amber: Color,
    val amberBg: Color,
    val amberInk: Color,
)

val CentumLight = CentumColors(
    dark = false,
    page = Color(0xFFF4F4F6),
    card = Color(0xFFFFFFFF),
    ink = Color(0xFF0A0A0A),
    secondary = Color(0xFF8A8F98),
    hairline = Color(0xFFECEDF0),
    mint = Color(0xFFD8F1DE),
    mintEdge = Color(0xFFC4E9CE),
    green = Color(0xFF2F9F68),
    danger = Color(0xFFC93B31),
    dangerBg = Color(0xFFF6C7C1),
    dangerInk = Color(0xFF8E2A20),
    amber = Color(0xFFC98A1B),
    amberBg = Color(0xFFF7E7C6),
    amberInk = Color(0xFF6B4A0F),
)

val CentumDark = CentumColors(
    dark = true,
    page = Color(0xFF0E0F11),
    card = Color(0xFF1A1C1F),
    ink = Color(0xFFF2F2F2),
    secondary = Color(0xFF8E939B),
    hairline = Color(0xFF26292D),
    mint = Color(0xFF162E20),
    mintEdge = Color(0xFF1E3D2B),
    green = Color(0xFF4CC38A),
    danger = Color(0xFFF07A70),
    dangerBg = Color(0xFF4A211D),
    dangerInk = Color(0xFFF3B4AA),
    amber = Color(0xFFE0B25C),
    amberBg = Color(0xFF3A2E16),
    amberInk = Color(0xFFE8C987),
)

val LocalCentum = staticCompositionLocalOf<CentumColors> { CentumLight }

private val LightScheme = lightColorScheme(
    primary = Color(0xFF0A0A0A),
    background = Color(0xFFF4F4F6),
    onBackground = Color(0xFF0A0A0A),
    surface = Color(0xFFF4F4F6),
    onSurface = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFFFFFFFF),
    onSurfaceContainer = Color(0xFF0A0A0A),
    onSurfaceContainerVariant = Color(0xFF8A8F98),
    onSurfaceVariantSummary = Color(0x99000000),
    outline = Color(0xFFE3E4E8),
    dividerLine = Color(0xFFEDEEF1),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFF2F2F2),
    background = Color(0xFF0E0F11),
    onBackground = Color(0xFFF2F2F2),
    surface = Color(0xFF0E0F11),
    onSurface = Color(0xFFF2F2F2),
    surfaceContainer = Color(0xFF1A1C1F),
    onSurfaceContainer = Color(0xFFEDEDED),
    onSurfaceContainerVariant = Color(0xFF8E939B),
    onSurfaceVariantSummary = Color(0x99FFFFFF),
    outline = Color(0xFF2A2D31),
    dividerLine = Color(0xFF26292D),
)

@Composable
fun CentumTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    CompositionLocalProvider(LocalCentum provides if (dark) CentumDark else CentumLight) {
        MiuixTheme(colors = if (dark) DarkScheme else LightScheme) { content() }
    }
}
