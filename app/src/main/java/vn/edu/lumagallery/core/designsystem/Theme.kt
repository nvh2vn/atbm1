package vn.edu.lumagallery.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalLumaColors = staticCompositionLocalOf { LightLumaColors }

/** Truy cập màu Luma: `Luma.colors.accent`. */
object Luma {
    val colors: LumaColors
        @Composable @ReadOnlyComposable get() = LocalLumaColors.current
}

object LumaDimens {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val minTouch = 48.dp
    val navBarHeight = 56.dp
    val albumCorner = 16.dp
    val sheetCorner = 28.dp
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun LumaTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val c = if (dark) DarkLumaColors else LightLumaColors
    val scheme = if (dark) {
        darkColorScheme(primary = c.accent, onPrimary = c.onAccent, background = c.bg, surface = c.surface, onBackground = c.onBg, onSurface = c.onBg)
    } else {
        lightColorScheme(primary = c.accent, onPrimary = c.onAccent, background = c.bg, surface = c.surface, onBackground = c.onBg, onSurface = c.onBg)
    }
    CompositionLocalProvider(LocalLumaColors provides c) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
