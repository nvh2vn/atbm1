package vn.edu.lumagallery.feature.viewer

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import vn.edu.lumagallery.core.designsystem.Luma
import vn.edu.lumagallery.core.designsystem.LumaType
import vn.edu.lumagallery.core.model.MediaItem

/** Bảng thông tin (I8, S-07). EXIF được đọc khi bảng mở (produceState chạy khi vào composition). */
@Composable
internal fun InfoSheet(item: MediaItem, actions: ViewerActions, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val c = Luma.colors
    val details by produceState<MediaDetails?>(null, item.id, item.version) { value = actions.details(item) }
    val dismiss = rememberUpdatedState(onDismiss)
    Column(
        modifier
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(c.surface)
            .pointerInput(Unit) {
                var acc = 0f
                detectVerticalDragGestures(
                    onDragStart = { acc = 0f },
                    onDragEnd = { if (acc > 60f) dismiss.value() },
                    onVerticalDrag = { _, dy -> acc += dy },
                )
            }
            .padding(horizontal = 20.dp)
            .padding(top = 10.dp, bottom = 20.dp),
    ) {
        Box(Modifier.width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(c.chromeStroke).align(androidx.compose.ui.Alignment.CenterHorizontally))
        Text("Thông tin", style = LumaType.title, color = c.onBg, modifier = Modifier.padding(top = 14.dp, bottom = 10.dp))
        val d = details
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (d == null) {
                Text("Đang đọc…", style = LumaType.body, color = c.onBgMuted)
            } else {
                Row2("Ngày chụp", "${d.dateText} · ${d.timeText}")
                Row2("Tên tệp", d.fileName)
                Row2("Dung lượng", d.sizeText)
                Row2("Độ phân giải", d.resolutionText)
                Row2("Định dạng", d.mime)
                Row2("Thư mục", d.folder)
                d.camera?.let { Row2("Máy ảnh", it) }
                d.exposure?.let { Row2("Thông số", it) }
                d.location?.let { Row2("Vị trí", it) }
                Row2("Album", if (d.albums.isEmpty()) "—" else d.albums.joinToString(", "))
            }
        }
    }
}

@Composable
private fun Row2(label: String, value: String) {
    val c = Luma.colors
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = LumaType.caption.copy(fontSize = LumaType.label.fontSize), color = c.onBgMuted, modifier = Modifier.width(104.dp))
        Text(value, style = LumaType.body, color = c.onBg, modifier = Modifier.weight(1f))
    }
}
