package vn.edu.lumagallery.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import vn.edu.lumagallery.app.MediaAccess
import vn.edu.lumagallery.core.designsystem.Luma
import vn.edu.lumagallery.core.designsystem.LumaIcons
import vn.edu.lumagallery.core.designsystem.LumaType
import vn.edu.lumagallery.core.designsystem.components.EmptyState
import vn.edu.lumagallery.core.designsystem.components.FadeInImage
import vn.edu.lumagallery.core.designsystem.components.IconAction
import vn.edu.lumagallery.core.designsystem.components.ImageLoad
import vn.edu.lumagallery.core.designsystem.components.PermissionBanner
import vn.edu.lumagallery.core.designsystem.components.TileRegistry
import vn.edu.lumagallery.core.designsystem.components.ViewMode
import vn.edu.lumagallery.core.designsystem.components.coverBox
import vn.edu.lumagallery.core.designsystem.components.rememberPipelineImage
import vn.edu.lumagallery.core.model.ImageRequest
import vn.edu.lumagallery.core.model.MediaItem
import vn.edu.lumagallery.core.model.Purpose
import vn.edu.lumagallery.core.model.ref
import vn.edu.lumagallery.data.local.SettingsStore
import vn.edu.lumagallery.data.media.MediaLibrary

/** Mức cột: chỉ số trong [SettingsStore.COLUMN_STEPS] (1, 3, 5, 7). */
const val LEVEL_MAX = 3

class LibraryScreenActions(
    val onOpen: (position: Int, bitmap: ImageBitmap?) -> Unit,
    val onColumnsLevel: (Int) -> Unit,
    val onViewMode: (ViewMode) -> Unit,
    val onManageAccess: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onRequestCamera: () -> Unit,
    /** Đổi chế độ xem rồi cuộn tới vị trí media [position] (Năm → Tháng → Tất cả). */
    val onJump: (ViewMode, Int) -> Unit,
)

/** Tab Ảnh (S-02…S-04). */
@Composable
fun LibraryScreen(
    library: MediaLibrary,
    favorites: MediaLibrary,
    viewMode: ViewMode,
    columnsLevel: Int,
    selection: SelectionState,
    registry: TileRegistry,
    controller: GridController,
    gridState: LazyGridState,
    access: MediaAccess,
    bottomPadding: androidx.compose.ui.unit.Dp,
    actions: LibraryScreenActions,
    onCompactDock: (Boolean) -> Unit,
) {
    val c = Luma.colors
    val state by library.state.collectAsState()
    var menu by remember { mutableStateOf(false) }

    // Thư viện rỗng: nội dung đầu tiên (trạng thái rỗng) đã sẵn sàng.
    LaunchedEffect(state.loading, state.index.size) {
        if (!state.loading && state.index.size == 0) vn.edu.lumagallery.app.FullyDrawn.signal()
    }

    // Thu gọn dock khi cuộn xuống.
    var lastIndex by remember { mutableStateOf(0 to 0) }
    LaunchedEffect(gridState) {
        androidx.compose.runtime.snapshotFlow { gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset }.collect { (i, o) ->
            val (pi, po) = lastIndex
            val down = i > pi || (i == pi && o > po + 6)
            val up = i < pi || (i == pi && o < po - 6)
            if (down && i > 1) onCompactDock(true) else if (up) onCompactDock(false)
            lastIndex = i to o
        }
    }
    val collapsed by remember { derivedStateOf { gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 90 } }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        val topPad = 0.dp
        val title: @Composable () -> Unit = {
            Column(Modifier.statusBarsPadding().padding(start = 16.dp, end = 4.dp, top = 24.dp, bottom = 8.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("Ảnh", style = LumaType.displayTitle, color = c.onBg, modifier = Modifier.weight(1f))
                    Box {
                        IconAction(LumaIcons.More, "Thêm tùy chọn", { menu = true })
                        LibraryMenu(menu, { menu = false }, selection, actions, columnsLevel, viewMode)
                    }
                }
                val total = state.index.size
                Text(if (total == 0 && !state.loading) "Chưa có ảnh" else "$total mục", style = LumaType.caption, color = c.onBgMuted)
                if (access == MediaAccess.LIMITED) PermissionBanner(actions.onManageAccess, Modifier.padding(top = 8.dp, end = 12.dp))
            }
        }
        when (viewMode) {
            ViewMode.ALL -> MediaGrid(
                library = library,
                columns = SettingsStore.COLUMN_STEPS[columnsLevel.coerceIn(0, LEVEL_MAX)],
                selection = selection, registry = registry, gridState = gridState,
                contentPadding = PaddingValues(top = topPad, bottom = bottomPadding),
                onColumnsStep = { delta, _ -> actions.onColumnsLevel(columnsLevel + delta) },
                onOpen = actions.onOpen,
                leading = title,
                controller = controller,
                emptyContent = {
                    Box(Modifier.fillMaxSize().padding(top = 160.dp)) {
                        EmptyState(
                            title = if (access == MediaAccess.DENIED) "Chưa được cấp quyền" else "Chưa có ảnh nào",
                            message = if (access == MediaAccess.DENIED) "Cho phép Luma đọc ảnh để hiển thị thư viện." else "Ảnh bạn chụp hoặc tải về sẽ xuất hiện ở đây.",
                            actionLabel = if (access == MediaAccess.DENIED) "Mở Cài đặt" else "Mở Camera",
                            onAction = if (access == MediaAccess.DENIED) actions.onOpenSettings else actions.onRequestCamera,
                        )
                    }
                },
            )
            ViewMode.MONTHS -> MonthsView(library, favorites, registry, bottomPadding, title) { pos -> actions.onJump(ViewMode.ALL, pos) }
            ViewMode.YEARS -> YearsView(library, favorites, bottomPadding, title) { pos -> actions.onJump(ViewMode.MONTHS, pos) }
        }
        // Thanh trên thu gọn.
        if (collapsed && viewMode == ViewMode.ALL) {
            Row(Modifier.fillMaxWidth().background(c.bg).statusBarsPadding().height(56.dp).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Ảnh", style = LumaType.title, color = c.onBg, modifier = Modifier.weight(1f))
                Box {
                    IconAction(LumaIcons.More, "Thêm tùy chọn", { menu = true })
                    LibraryMenu(menu, { menu = false }, selection, actions, columnsLevel, viewMode)
                }
            }
        }
    }
}

@Composable
private fun LibraryMenu(open: Boolean, onDismiss: () -> Unit, selection: SelectionState, actions: LibraryScreenActions, level: Int, mode: ViewMode) {
    DropdownMenu(expanded = open, onDismissRequest = onDismiss) {
        DropdownMenuItem(text = { Text("Chọn") }, onClick = { onDismiss(); selection.enter() })
        DropdownMenuItem(text = { Text("Phóng to lưới") }, enabled = mode == ViewMode.ALL && level > 0, onClick = { onDismiss(); actions.onColumnsLevel(level - 1) })
        DropdownMenuItem(text = { Text("Thu nhỏ lưới") }, enabled = mode == ViewMode.ALL && level < LEVEL_MAX, onClick = { onDismiss(); actions.onColumnsLevel(level + 1) })
        DropdownMenuItem(text = { Text("Cài đặt") }, onClick = { onDismiss(); actions.onOpenSettings() })
    }
}

// ------------------------------------------------------------------ Tháng / Năm

/** Chọn ảnh đại diện mỗi nhóm: yêu thích mới nhất trong nhóm, nếu không có thì ảnh mới nhất. */
private fun coverPositions(library: MediaLibrary, favorites: MediaLibrary, model: GridModel): IntArray {
    val main = library.state.value.index
    val fav = favorites.state.value.index
    val out = IntArray(model.sections.size)
    var f = 0
    for ((si, sec) in model.sections.withIndex()) {
        out[si] = sec.start
        val newest = main.datesMs[sec.start]
        val oldest = main.datesMs[sec.start + sec.count - 1]
        while (f < fav.size && fav.datesMs[f] > newest) f++
        var k = f
        while (k < fav.size && fav.datesMs[k] >= oldest) {
            val pos = library.positionOf(fav.ids[k])
            if (pos >= sec.start && pos < sec.start + sec.count) { out[si] = pos; break }
            k++
        }
    }
    return out
}

@Composable
private fun MonthsView(
    library: MediaLibrary, favorites: MediaLibrary, registry: TileRegistry, bottomPadding: androidx.compose.ui.unit.Dp,
    title: @Composable () -> Unit, onPick: (Int) -> Unit,
) {
    val state by library.state.collectAsState()
    val favState by favorites.state.collectAsState()
    val model = remember(state.index) { GridModel.build(state.index, GroupBy.MONTH) }
    val covers = remember(model, favState.revision, state.revision) { if (model.sections.isEmpty()) IntArray(0) else coverPositions(library, favorites, model) }
    val listState = rememberLazyListState()
    LazyColumn(Modifier.fillMaxSize(), listState, contentPadding = PaddingValues(bottom = bottomPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "title") { title() }
        items(model.sections.size, key = { model.sections[it].key }) { i ->
            val sec = model.sections[i]
            LaunchedEffect(sec.start, covers.getOrNull(i)) {
                library.ensure(sec.start..(sec.start + 4).coerceAtMost(state.index.size - 1))
                covers.getOrNull(i)?.let { library.ensure(it..it) }
            }
            val tick = library.loadTick.value
            val cover = library.peek(covers.getOrElse(i) { sec.start })
            Column(Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(16.dp)).background(Luma.colors.surfaceContainer).clickable(role = Role.Button) { onPick(sec.start) }) {
                Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
                    CoverImage(cover, Purpose.COVER, Modifier.fillMaxSize(), tick)
                    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color(0x8C000000)), startY = 300f)))
                    Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                        Text(sec.label, style = LumaType.sectionMonth, color = androidx.compose.ui.graphics.Color.White)
                        Text("${sec.count} ảnh", style = LumaType.caption, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (k in 0 until 4) {
                        val p = sec.start + k
                        Box(Modifier.weight(1f).aspectRatio(1f).background(Luma.colors.surfaceContainer)) {
                            if (k < sec.count) CoverImage(library.peek(p), Purpose.GRID, Modifier.fillMaxSize(), tick)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YearsView(
    library: MediaLibrary, favorites: MediaLibrary, bottomPadding: androidx.compose.ui.unit.Dp,
    title: @Composable () -> Unit, onPick: (Int) -> Unit,
) {
    val state by library.state.collectAsState()
    val favState by favorites.state.collectAsState()
    val model = remember(state.index) { GridModel.build(state.index, GroupBy.YEAR) }
    val covers = remember(model, favState.revision, state.revision) { if (model.sections.isEmpty()) IntArray(0) else coverPositions(library, favorites, model) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomPadding)) {
        item(key = "title") { title() }
        val rows = (model.sections.size + 1) / 2
        items(rows, key = { "row$it" }) { r ->
            Row(Modifier.padding(horizontal = 16.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (k in 0 until 2) {
                    val i = r * 2 + k
                    if (i >= model.sections.size) { Box(Modifier.weight(1f)); continue }
                    val sec = model.sections[i]
                    LaunchedEffect(covers.getOrNull(i)) { covers.getOrNull(i)?.let { library.ensure(it..it) } }
                    val tick = library.loadTick.value
                    Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(Luma.colors.surfaceContainer).clickable(role = Role.Button) { onPick(sec.start) }) {
                        CoverImage(library.peek(covers.getOrElse(i) { sec.start }), Purpose.COVER, Modifier.fillMaxSize(), tick)
                        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color(0x99000000)), startY = 200f)))
                        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                            Text(sec.label, style = LumaType.sectionMonth, color = androidx.compose.ui.graphics.Color.White)
                            Text("${sec.count} ảnh", style = LumaType.caption, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f))
                        }
                    }
                }
            }
        }
    }
}

/** Ảnh phủ kín khung (bìa/ô nhỏ). [tick] chỉ để buộc vẽ lại khi có thêm metadata. */
@Composable
fun CoverImage(item: MediaItem?, purpose: Purpose, modifier: Modifier, tick: Int = 0) {
    val density = LocalDensity.current
    val px = with(density) { (if (purpose == Purpose.COVER) 320.dp else 96.dp).roundToPx() }
    val req = remember(item?.id, item?.version, purpose, px, tick >= 0) {
        item?.let { val (w, h) = coverBox(px, it.aspectRatio); ImageRequest(it.ref(), w, h, purpose) }
    }
    val load by rememberPipelineImage(req)
    Box(modifier) {
        (load as? ImageLoad.Loaded)?.let { FadeInImage(it) }
    }
}
