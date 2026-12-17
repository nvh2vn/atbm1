package vn.edu.lumagallery.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Bảng màu "Calm Canvas" (docs/design/DESIGN_SYSTEM.md mục 2). Không dùng dynamic color. */
@Immutable
data class LumaColors(
    val bg: Color,
    val surface: Color,
    val surfaceContainer: Color,
    val chrome: Color,
    val chromeStroke: Color,
    val onBg: Color,
    val onBgMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val favorite: Color,
    val danger: Color,
    val isDark: Boolean,
)

val LightLumaColors = LumaColors(
    bg = Color(0xFFFAFAF9),
    surface = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEFEFEC),
    chrome = Color(0xEBFFFFFF),
    chromeStroke = Color(0x14000000),
    onBg = Color(0xFF151716),
    onBgMuted = Color(0xFF5D6361),
    accent = Color(0xFF0F8C7E),
    onAccent = Color(0xFFFFFFFF),
    favorite = Color(0xFFE5484D),
    danger = Color(0xFFC62828),
    isDark = false,
)

val DarkLumaColors = LumaColors(
    bg = Color(0xFF0B0C0C),
    surface = Color(0xFF161818),
    surfaceContainer = Color(0xFF1E2120),
    chrome = Color(0xEB1A1C1C),
    chromeStroke = Color(0x1AFFFFFF),
    onBg = Color(0xFFECEDEB),
    onBgMuted = Color(0xFF9AA19E),
    accent = Color(0xFF3CC9B5),
    onAccent = Color(0xFF00201C),
    favorite = Color(0xFFFF6369),
    danger = Color(0xFFFF6B6B),
    isDark = true,
)

/** Gradient scrim của chrome trình xem (luôn tối, icon trắng, kể cả theme sáng ở chế độ tập trung). */
val ViewerScrim = Color(0x8C000000)
