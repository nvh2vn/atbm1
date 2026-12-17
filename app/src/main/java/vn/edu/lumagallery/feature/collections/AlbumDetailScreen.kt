package vn.edu.lumagallery.feature.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import vn.edu.lumagallery.core.designsystem.Luma
import vn.edu.lumagallery.core.designsystem.LumaIcons
import vn.edu.lumagallery.core.designsystem.LumaType
import vn.edu.lumagallery.core.designsystem.components.EmptyState
import vn.edu.lumagallery.core.designsystem.components.IconAction
import vn.edu.lumagallery.core.designsystem.components.TileRegistry
import vn.edu.lumagallery.core.util.Dates
import vn.edu.lumagallery.data.local.SettingsStore
import vn.edu.lumagallery.data.media.MediaLibrary
import vn.edu.lumagallery.feature.library.GridController
import vn.edu.lumagallery.feature.library.LEVEL_MAX
import vn.edu.lumagallery.feature.library.MediaGrid
import vn.edu.lumagallery.feature.library.SelectionState

/** Chi tiết một album/thư mục/mục ghim (S-09). Dùng chung lưới, chụm mật độ và chế độ chọn với tab Ảnh. */
@Composable
fun AlbumDetailScreen(
    route: AlbumRoute,
    library: MediaLibrary,
    columnsLevel: Int,
    onColumnsLevel: (Int) -> Unit,
    selection: SelectionState,
    registry: TileRegistry,
    controller: GridController,
    gridState: LazyGridState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onOpen: (position: Int, bitmap: ImageBitmap?) -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onRestoreAll: () -> Unit,
) {
    val c = Luma.colors
    val state by library.state.collectAsState()
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(c.bg)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(LumaIcons.Back, "Quay lại", onBack)
            Text(route.title, style = LumaType.title, color = c.onBg, maxLines = 1, modifier = Modifier.weight(1f).padding(start = 4.dp))
            Box {
                IconAction(LumaIcons.More, "Thêm tùy chọn", { menu = true })
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Chọn") }, onClick = { menu = false; selection.enter() })
                    if (route.isVirtual) {
                        DropdownMenuItem(text = { Text("Đổi tên") }, onClick = { menu = false; onRename() })
                        DropdownMenuItem(text = { Text("Xóa album") }, onClick = { menu = false; onDelete() })
                    }
                    if (route.isTrash && state.index.size > 0) {
                        DropdownMenuItem(text = { Text("Khôi phục tất cả") }, onClick = { menu = false; onRestoreAll() })
                    }
                }
            }
        }
        val idx = state.index
        val sub = when {
            route.isTrash -> "${idx.size} mục · Ảnh bị xóa vĩnh viễn sau 30 ngày (do hệ thống quản lý)"
            idx.size == 0 -> ""
            else -> {
                val a = Dates.toLocalDate(idx.datesMs[idx.size - 1]); val b = Dates.toLocalDate(idx.datesMs[0])
                "${idx.size} ảnh · thg ${a.monthValue}/${a.year} – thg ${b.monthValue}/${b.year}"
            }
        }
        if (sub.isNotEmpty()) Text(sub, style = LumaType.caption, color = c.onBgMuted, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp))
        Box(Modifier.weight(1f)) {
            MediaGrid(
                library = library,
                columns = SettingsStore.COLUMN_STEPS[columnsLevel.coerceIn(0, LEVEL_MAX)],
                selection = selection, registry = registry, gridState = gridState,
                contentPadding = PaddingValues(bottom = bottomPadding),
                onColumnsStep = { d, _ -> onColumnsLevel((columnsLevel + d).coerceIn(0, LEVEL_MAX)) },
                onOpen = onOpen,
                controller = controller,
                emptyContent = {
                    EmptyState(
                        title = if (route.isTrash) "Thùng rác trống" else "Chưa có ảnh",
                        message = if (route.isVirtual) "Thêm ảnh từ thư viện bằng nút Chọn rồi “Thêm vào album”." else "Không có mục nào ở đây.",
                    )
                },
            )
        }
    }
}
