package vn.edu.lumagallery.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import vn.edu.lumagallery.BuildConfig
import vn.edu.lumagallery.app.MediaAccess
import vn.edu.lumagallery.core.designsystem.Luma
import vn.edu.lumagallery.core.designsystem.LumaIcons
import vn.edu.lumagallery.core.designsystem.LumaType
import vn.edu.lumagallery.core.designsystem.ThemeMode
import vn.edu.lumagallery.core.designsystem.components.IconAction
import vn.edu.lumagallery.data.local.AppSettings
import vn.edu.lumagallery.data.local.SettingsStore
import vn.edu.lumagallery.feature.viewer.MediaDetailsLoader
import vn.edu.lumagallery.image.common.ImagePipeline

/** Cài đặt (S-11). Không hiển thị số liệu đo hay RAM (đo bằng công cụ ngoài). */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    access: MediaAccess,
    pipeline: ImagePipeline,
    onBack: () -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onReduceMotion: (Boolean) -> Unit,
    onColumns: (Int) -> Unit,
    onManageAccess: () -> Unit,
) {
    val c = Luma.colors
    val scope = rememberCoroutineScope()
    var cacheBytes by remember { mutableLongStateOf(pipeline.diskCacheBytes()) }
    Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(LumaIcons.Back, "Quay lại", onBack)
            Text("Cài đặt", style = LumaType.title, color = c.onBg, modifier = Modifier.padding(start = 4.dp))
        }
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
            Group("Giao diện")
            Item("Chủ đề") {
                Choices(listOf("Hệ thống" to ThemeMode.SYSTEM, "Sáng" to ThemeMode.LIGHT, "Tối" to ThemeMode.DARK), settings.theme, onTheme)
            }
            Item("Giảm chuyển động", "Thay hiệu ứng phóng ảnh bằng chuyển cảnh nhanh") {
                Switch(checked = settings.reduceMotion, onCheckedChange = onReduceMotion)
            }
            Group("Lưới ảnh")
            Item("Mật độ mặc định") {
                Choices(SettingsStore.COLUMN_STEPS.map { "$it cột" to it }, settings.defaultColumns, onColumns)
            }
            Group("Bộ nhớ")
            Item("Bộ nhớ đệm hình thu nhỏ", "${MediaDetailsLoader.formatSize(cacheBytes)} · không chứa ảnh gốc") {
                Text(
                    "Xóa", style = LumaType.label, color = c.accent,
                    modifier = Modifier.clip(CircleShape).clickable(role = Role.Button) {
                        scope.launch { pipeline.clearDiskCache(); cacheBytes = pipeline.diskCacheBytes() }
                    }.padding(horizontal = 12.dp, vertical = 12.dp),
                )
            }
            Group("Quyền")
            Item(
                "Truy cập ảnh và video",
                when (access) { MediaAccess.FULL -> "Toàn bộ thư viện"; MediaAccess.LIMITED -> "Chỉ một số ảnh"; MediaAccess.DENIED -> "Chưa cấp" },
            ) {
                Text("Quản lý", style = LumaType.label, color = c.accent, modifier = Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onManageAccess).padding(12.dp))
            }
            Group("Giới thiệu")
            Item("Luma Gallery", "Phiên bản ${BuildConfig.VERSION_NAME} · ${BuildConfig.PIPELINE}") {}
            Item("Mã nguồn mở", "Jetpack Compose, AndroidX, Media3 (Apache-2.0). Không thu thập dữ liệu, không dùng mạng.") {}
        }
    }
}

@Composable
private fun Group(title: String) {
    Text(title, style = LumaType.label, color = Luma.colors.accent, modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 6.dp))
}

@Composable
private fun Item(title: String, subtitle: String? = null, trailing: @Composable () -> Unit) {
    val c = Luma.colors
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = LumaType.body, color = c.onBg)
            if (subtitle != null) Text(subtitle, style = LumaType.caption, color = c.onBgMuted)
        }
        trailing()
    }
}

@Composable
private fun <T> Choices(options: List<Pair<String, T>>, selected: T, onSelect: (T) -> Unit) {
    val c = Luma.colors
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((label, value) in options) {
            val on = value == selected
            Box(
                Modifier.height(36.dp).clip(CircleShape).background(if (on) c.accent else c.surfaceContainer)
                    .clickable(role = Role.RadioButton) { onSelect(value) }.padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = LumaType.label, color = if (on) c.onAccent else c.onBg) }
        }
    }
}
