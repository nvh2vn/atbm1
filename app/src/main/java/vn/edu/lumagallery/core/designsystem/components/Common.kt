package vn.edu.lumagallery.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import vn.edu.lumagallery.core.designsystem.Luma
import vn.edu.lumagallery.core.designsystem.LumaDimens
import vn.edu.lumagallery.core.designsystem.LumaType

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, filled: Boolean = true) {
    val c = Luma.colors
    Box(
        modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(if (filled) c.accent else c.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = LumaType.label, color = if (filled) c.onAccent else c.onBg)
    }
}

/** Trạng thái rỗng/lỗi có giải thích và hành động (không màn hình rỗng vô nghĩa). */
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val c = Luma.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(width = 120.dp, height = 96.dp)) {
            Box(Modifier.padding(start = 6.dp, top = 20.dp).size(70.dp, 56.dp).clip(RoundedCornerShape(12.dp)).background(c.surfaceContainer))
            Box(Modifier.padding(start = 44.dp, top = 14.dp).size(70.dp, 56.dp).clip(RoundedCornerShape(12.dp)).background(c.accent.copy(alpha = 0.28f)))
        }
        Spacer(Modifier.height(18.dp))
        Text(title, style = LumaType.title, color = c.onBg, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, style = LumaType.body, color = c.onBgMuted, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            PrimaryButton(actionLabel, onAction)
        }
    }
}

@Composable
fun PermissionBanner(onManage: () -> Unit, modifier: Modifier = Modifier) {
    val c = Luma.colors
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp)).background(c.surfaceContainer).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Bạn đã cho phép một số ảnh", style = LumaType.label, color = c.onBg)
            Text("Luma chỉ thấy các ảnh bạn đã chọn.", style = LumaType.caption, color = c.onBgMuted)
        }
        Text(
            "Chọn thêm", style = LumaType.label, color = c.accent,
            modifier = Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onManage).padding(horizontal = 10.dp, vertical = 12.dp),
        )
    }
}

@Composable
fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit, icon: ImageVector? = null, modifier: Modifier = Modifier) {
    val c = Luma.colors
    Row(
        modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(if (selected) c.accent else c.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = if (selected) c.onAccent else c.onBg, modifier = Modifier.size(16.dp))
        Text(label, style = LumaType.label, color = if (selected) c.onAccent else c.onBg)
        if (selected) Icon(vn.edu.lumagallery.core.designsystem.LumaIcons.Close, null, tint = c.onAccent, modifier = Modifier.size(14.dp))
    }
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    val c = Luma.colors
    Row(modifier.fillMaxWidth().padding(start = LumaDimens.l, end = LumaDimens.l, top = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
        Text(title, style = LumaType.title, color = c.onBg, modifier = Modifier.weight(1f))
        if (actionLabel != null && onAction != null) {
            Text(actionLabel, style = LumaType.label, color = c.accent, modifier = Modifier.clickable(role = Role.Button, onClick = onAction).padding(vertical = 4.dp))
        }
    }
}

@Composable
fun FullScreenBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Luma.colors.bg)) { content() }
}
