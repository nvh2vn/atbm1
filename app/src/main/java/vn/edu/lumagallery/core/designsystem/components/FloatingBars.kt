package vn.edu.lumagallery.core.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vn.edu.lumagallery.core.designsystem.Luma
import vn.edu.lumagallery.core.designsystem.LumaDimens
import vn.edu.lumagallery.core.designsystem.LumaIcons
import vn.edu.lumagallery.core.designsystem.LumaMotion
import vn.edu.lumagallery.core.designsystem.LumaType

/** Viên thuốc nổi: nền tonal 92% + viền 1px, không blur (quyết định thiết kế, DESIGN_SYSTEM §6). */
@Composable
fun FloatingPill(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val c = Luma.colors
    Box(
        modifier
            .shadow(3.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(c.chrome)
            .border(BorderStroke(1.dp, c.chromeStroke), CircleShape)
            .padding(4.dp),
    ) { content() }
}

enum class MainTab { PHOTOS, COLLECTIONS, SEARCH }

@Composable
fun FloatingNavBar(selected: MainTab, compact: Boolean, onSelect: (MainTab) -> Unit, modifier: Modifier = Modifier) {
    FloatingPill(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            NavItem(LumaIcons.Photos, "Ảnh", selected == MainTab.PHOTOS, compact) { onSelect(MainTab.PHOTOS) }
            NavItem(LumaIcons.Collections, "Bộ sưu tập", selected == MainTab.COLLECTIONS, compact) { onSelect(MainTab.COLLECTIONS) }
            NavItem(LumaIcons.Search, "Tìm kiếm", selected == MainTab.SEARCH, compact) { onSelect(MainTab.SEARCH) }
        }
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, compact: Boolean, onClick: () -> Unit) {
    val c = Luma.colors
    Row(
        Modifier
            .height(46.dp)
            .widthIn(min = LumaDimens.minTouch)
            .clip(CircleShape)
            .background(if (selected) c.accent.copy(alpha = 0.16f) else Color.Transparent)
            .semantics { this.selected = selected; contentDescription = label }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = if (selected) c.accent else c.onBgMuted, modifier = Modifier.size(24.dp))
        if (selected && !compact) Text(label, style = LumaType.label, color = c.accent, modifier = Modifier.padding(start = 6.dp))
    }
}

enum class ViewMode { YEARS, MONTHS, ALL }

@Composable
fun ViewModeSwitcher(mode: ViewMode, onSelect: (ViewMode) -> Unit, modifier: Modifier = Modifier) {
    val c = Luma.colors
    FloatingPill(modifier) {
        Row {
            for ((m, label) in listOf(ViewMode.YEARS to "Năm", ViewMode.MONTHS to "Tháng", ViewMode.ALL to "Tất cả")) {
                val sel = mode == m
                Box(
                    Modifier
                        .height(46.dp)
                        .widthIn(min = LumaDimens.minTouch)
                        .clip(CircleShape)
                        .background(if (sel) c.surfaceContainer else Color.Transparent)
                        .semantics { this.selected = sel }
                        .clickable(role = Role.RadioButton) { onSelect(m) }
                        .padding(horizontal = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = LumaType.label, color = if (sel) c.onBg else c.onBgMuted)
                }
            }
        }
    }
}

/** Hàng thanh nổi dưới cùng của tab Ảnh: bộ chọn chế độ xem (trái) + điều hướng (phải). Thu gọn khi cuộn xuống. */
@Composable
fun BottomDock(
    tab: MainTab,
    viewMode: ViewMode,
    compact: Boolean,
    onTab: (MainTab) -> Unit,
    onViewMode: (ViewMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gap by animateDpAsState(if (compact) 0.dp else 8.dp, LumaMotion.springStandard(), label = "dockGap")
    Row(
        modifier.padding(horizontal = 12.dp),
        horizontalArrangement = if (compact || tab != MainTab.PHOTOS) Arrangement.Center else Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(visible = tab == MainTab.PHOTOS && !compact, enter = fadeIn(), exit = fadeOut()) {
            ViewModeSwitcher(viewMode, onViewMode)
        }
        // Spring có dampingRatio < 1 sẽ vượt đích: 8dp → 0dp đi qua giá trị âm, padding âm làm crash.
        Box(Modifier.padding(start = gap.coerceAtLeast(0.dp))) { FloatingNavBar(tab, compact, onTab) }
    }
}

data class ActionBarItem(val icon: ImageVector, val label: String, val danger: Boolean = false, val onClick: () -> Unit)

@Composable
fun ActionBar(items: List<ActionBarItem>, enabled: Boolean, modifier: Modifier = Modifier) {
    val c = Luma.colors
    FloatingPill(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (it in items) {
                Box(
                    Modifier
                        .size(width = 62.dp, height = 46.dp)
                        .clip(CircleShape)
                        .semantics { contentDescription = it.label }
                        .clickable(enabled = enabled, role = Role.Button, onClick = it.onClick),
                    contentAlignment = Alignment.Center,
                ) {
                    val tint = if (it.danger) c.danger else c.onBg
                    Icon(it.icon, null, tint = if (enabled) tint else tint.copy(alpha = 0.35f), modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}

/** Thanh trên của chế độ chọn: ✕ · "Đã chọn N" · Chọn tất cả. */
@Composable
fun SelectionTopBar(count: Int, allSelected: Boolean, onCancel: () -> Unit, onToggleAll: () -> Unit, modifier: Modifier = Modifier) {
    val c = Luma.colors
    Row(
        modifier.background(c.bg).padding(start = 6.dp, end = 8.dp).height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(LumaIcons.Close, "Hủy chọn", onCancel)
        Text(
            if (count == 0) "Chọn ảnh" else "Đã chọn $count",
            style = LumaType.title, color = c.onBg, modifier = Modifier.weight(1f).padding(start = 4.dp),
        )
        Text(
            if (allSelected) "Bỏ chọn" else "Chọn tất cả",
            style = LumaType.label, color = c.accent,
            modifier = Modifier.heightMin().clip(CircleShape).clickable(role = Role.Button, onClick = onToggleAll).padding(horizontal = 12.dp, vertical = 14.dp),
        )
    }
}

private fun Modifier.heightMin() = this.height(LumaDimens.minTouch)

@Composable
fun IconAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = Luma.colors.onBg, enabled: Boolean = true) {
    Box(
        modifier
            .size(LumaDimens.minTouch)
            .clip(CircleShape)
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
    }
}

@Composable
fun SlideInFromBottom(visible: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible, modifier = modifier,
        enter = slideInVertically(LumaMotion.springStandard()) { it } + fadeIn(),
        exit = slideOutVertically(LumaMotion.springStandard()) { it } + fadeOut(),
    ) { content() }
}
