package vn.edu.lumagallery.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import vn.edu.lumagallery.core.designsystem.Luma
import vn.edu.lumagallery.core.designsystem.LumaIcons
import vn.edu.lumagallery.core.designsystem.LumaType
import vn.edu.lumagallery.core.designsystem.components.EmptyState
import vn.edu.lumagallery.core.designsystem.components.FilterChip
import vn.edu.lumagallery.core.designsystem.components.TileRegistry
import vn.edu.lumagallery.core.model.Purpose
import vn.edu.lumagallery.data.media.MediaLibrary
import vn.edu.lumagallery.feature.collections.AlbumRoute
import vn.edu.lumagallery.feature.collections.CollectionCard
import vn.edu.lumagallery.feature.collections.CollectionsData
import vn.edu.lumagallery.feature.library.CoverImage
import vn.edu.lumagallery.feature.library.GridController
import vn.edu.lumagallery.feature.library.MediaGrid
import vn.edu.lumagallery.feature.library.SelectionState
import androidx.compose.foundation.layout.PaddingValues as PV

/** Tab Tìm kiếm (S-10): tháng/năm dạng chữ, tên album/thư mục/tệp, chip lọc. Không tìm theo nội dung ảnh. */
@Composable
fun SearchScreen(
    collections: CollectionsData?,
    /** Cung cấp thư viện cho bộ lọc đã phân tích; null khi chưa có điều kiện. */
    libraryFor: @Composable (filter: vn.edu.lumagallery.data.media.MediaFilter?) -> MediaLibrary?,
    onFilterChanged: (Boolean) -> Unit,
    selection: SelectionState,
    registry: TileRegistry,
    controller: GridController,
    gridState: LazyGridState,
    bottomPadding: Dp,
    onOpenAlbum: (AlbumRoute) -> Unit,
    onOpen: (library: MediaLibrary, position: Int, bitmap: ImageBitmap?) -> Unit,
) {
    val c = Luma.colors
    var query by rememberSaveable { mutableStateOf("") }
    var applied by rememberSaveable { mutableStateOf("") }
    var chips by rememberSaveable(stateSaver = androidx.compose.runtime.saveable.listSaver<Set<SearchChip>, String>(save = { s -> s.map { it.name } }, restore = { l -> l.map { SearchChip.valueOf(it) }.toSet() })) { mutableStateOf(emptySet<SearchChip>()) }

    LaunchedEffect(query) { delay(250); applied = query }
    val parsed = remember(applied) { SearchQuery.parse(applied) }
    val active = applied.isNotBlank() || chips.isNotEmpty()
    val filter = remember(parsed, chips, active) { if (active) SearchQuery.buildFilter(parsed, chips) else null }
    LaunchedEffect(active) { onFilterChanged(active) }

    Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding()) {
        Text("Tìm kiếm", style = LumaType.displayTitle, color = c.onBg, modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).height(48.dp).clip(CircleShape).background(c.surfaceContainer).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(LumaIcons.Search, null, tint = c.onBgMuted, modifier = Modifier.size(22.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text("Tháng, năm, album, tên tệp…", style = LumaType.body, color = c.onBgMuted)
                BasicTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    textStyle = LumaType.body.copy(color = c.onBg), cursorBrush = SolidColor(c.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Icon(LumaIcons.Close, "Xóa", tint = c.onBgMuted, modifier = Modifier.size(20.dp).clickable { query = ""; applied = "" })
            }
        }
        FlowRow(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((chip, label, icon) in CHIP_DEFS) {
                FilterChip(label, chip in chips, { chips = if (chip in chips) chips - chip else chips + chip }, icon)
            }
        }
        val lib = libraryFor(filter)
        val q = SearchQuery.normalize(applied.trim())
        val albumHits = remember(collections, q) {
            if (collections == null) emptyList()
            else if (q.isEmpty()) collections.mine
            else (collections.mine + collections.device).filter { SearchQuery.normalize(it.route.title).contains(q) }
        }
        Box(Modifier.weight(1f)) {
            if (!active) {
                AlbumList(albumHits, "Album", onOpenAlbum, bottomPadding)
            } else if (lib != null) {
                Column(Modifier.fillMaxSize()) {
                    if (albumHits.isNotEmpty() && applied.isNotBlank()) {
                        AlbumList(albumHits.take(3), "Album", onOpenAlbum, 0.dp, Modifier.height((56 * albumHits.take(3).size + 44).dp))
                    }
                    Box(Modifier.weight(1f)) {
                        MediaGrid(
                            library = lib, columns = 3, selection = selection, registry = registry, gridState = gridState,
                            contentPadding = PV(bottom = bottomPadding), onColumnsStep = { _, _ -> }, onOpen = { pos, bmp -> onOpen(lib, pos, bmp) }, controller = controller,
                            showScrubber = false,
                            emptyContent = { EmptyState("Không tìm thấy", "Thử “tháng 3”, “2025”, tên album hoặc bỏ bớt bộ lọc.") },
                        )
                    }
                }
            }
        }
    }
}

private val CHIP_DEFS = listOf(
    Triple(SearchChip.VIDEO, "Video", LumaIcons.Video),
    Triple(SearchChip.FAVORITE, "Yêu thích", LumaIcons.Heart),
    Triple(SearchChip.SCREENSHOT, "Ảnh chụp màn hình", LumaIcons.Screenshot),
    Triple(SearchChip.THIS_YEAR, "Năm nay", null),
    Triple(SearchChip.LAST_MONTH, "Tháng trước", null),
)

@Composable
private fun AlbumList(cards: List<CollectionCard>, title: String, onOpen: (AlbumRoute) -> Unit, bottomPadding: Dp, modifier: Modifier = Modifier) {
    val c = Luma.colors
    LazyColumn(modifier.fillMaxWidth(), contentPadding = PaddingValues(bottom = bottomPadding)) {
        if (cards.isNotEmpty()) item { Text(title, style = LumaType.title, color = c.onBg, modifier = Modifier.padding(16.dp, 8.dp)) }
        items(cards, key = { (it.route.albumId ?: it.route.filter.bucketId ?: it.route.title).toString() + it.route.kind }) { card ->
            Row(Modifier.fillMaxWidth().clickable { onOpen(card.route) }.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(c.surfaceContainer)) {
                    if (card.cover != null) CoverImage(card.cover, Purpose.GRID, Modifier.fillMaxSize())
                }
                Column(Modifier.padding(start = 12.dp)) {
                    Text(card.route.title, style = LumaType.label, color = c.onBg)
                    Text("${card.count} ảnh", style = LumaType.caption, color = c.onBgMuted)
                }
            }
        }
    }
}
