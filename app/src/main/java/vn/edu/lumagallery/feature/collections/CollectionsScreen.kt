package vn.edu.lumagallery.feature.collections

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import vn.edu.lumagallery.core.designsystem.Luma
import vn.edu.lumagallery.core.designsystem.LumaIcons
import vn.edu.lumagallery.core.designsystem.LumaType
import vn.edu.lumagallery.core.designsystem.components.IconAction
import vn.edu.lumagallery.core.designsystem.components.SectionTitle
import vn.edu.lumagallery.core.model.Purpose
import vn.edu.lumagallery.feature.library.CoverImage

/** Tab Bộ sưu tập (S-08): Ghim, Album của tôi, Trên thiết bị. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CollectionsScreen(
    data: CollectionsData?,
    bottomPadding: Dp,
    onOpen: (AlbumRoute) -> Unit,
    onCreateAlbum: () -> Unit,
    onRenameAlbum: (AlbumRoute) -> Unit,
    onDeleteAlbum: (AlbumRoute) -> Unit,
) {
    val c = Luma.colors
    var showAllMine by remember { mutableStateOf(false) }
    var showAllDevice by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = bottomPadding)) {
        item {
            Row(Modifier.statusBarsPadding().padding(start = 16.dp, end = 4.dp, top = 24.dp, bottom = 4.dp), verticalAlignment = Alignment.Bottom) {
                Text("Bộ sưu tập", style = LumaType.displayTitle, color = c.onBg, modifier = Modifier.weight(1f))
                IconAction(LumaIcons.Plus, "Tạo album mới", onCreateAlbum)
            }
        }
        if (data == null) return@LazyColumn
        item { SectionTitle("Ghim") }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(data.pins, key = { it.route.kind.name }) { card -> PinnedCard(card, onOpen) }
            }
        }
        item {
            SectionTitle(
                "Album của tôi",
                actionLabel = if (data.mine.size > 4) (if (showAllMine) "Thu gọn" else "Xem tất cả") else null,
                onAction = { showAllMine = !showAllMine },
            )
        }
        if (data.mine.isEmpty()) {
            item { Text("Chưa có album nào. Chạm + để tạo.", style = LumaType.body, color = c.onBgMuted, modifier = Modifier.padding(horizontal = 16.dp)) }
        } else {
            albumRows(if (showAllMine) data.mine else data.mine.take(4), onOpen, onRenameAlbum, onDeleteAlbum)
        }
        item {
            SectionTitle(
                "Trên thiết bị",
                actionLabel = if (data.device.size > 4) (if (showAllDevice) "Thu gọn" else "Xem tất cả") else null,
                onAction = { showAllDevice = !showAllDevice },
            )
        }
        albumRows(if (showAllDevice) data.device else data.device.take(4), onOpen, null, null)
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun androidx.compose.foundation.lazy.LazyListScope.albumRows(
    cards: List<CollectionCard>,
    onOpen: (AlbumRoute) -> Unit,
    onRename: ((AlbumRoute) -> Unit)?,
    onDelete: ((AlbumRoute) -> Unit)?,
) {
    val rows = cards.chunked(2)
    items(rows.size, key = { r -> rows[r].joinToString { (it.route.albumId ?: it.route.filter.bucketId ?: it.route.title).toString() } + "r" }) { r ->
        Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (k in 0 until 2) {
                val card = rows[r].getOrNull(k)
                if (card == null) { Box(Modifier.weight(1f)); continue }
                AlbumCard(card, onOpen, onRename, onDelete, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PinnedCard(card: CollectionCard, onOpen: (AlbumRoute) -> Unit) {
    val c = Luma.colors
    val icon = when (card.route.kind) {
        AlbumKind.FAVORITES -> LumaIcons.Heart
        AlbumKind.VIDEOS -> LumaIcons.Video
        AlbumKind.SCREENSHOTS -> LumaIcons.Screenshot
        else -> LumaIcons.Trash
    }
    Column(
        Modifier.size(width = 132.dp, height = 96.dp).clip(RoundedCornerShape(16.dp)).background(c.surfaceContainer)
            .combinedClickable(role = Role.Button, onClick = { onOpen(card.route) }).padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(icon, null, tint = c.accent, modifier = Modifier.size(24.dp))
        Column {
            Text(card.route.title, style = LumaType.label, color = c.onBg, maxLines = 1)
            Text("${card.count}", style = LumaType.caption, color = c.onBgMuted)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumCard(
    card: CollectionCard,
    onOpen: (AlbumRoute) -> Unit,
    onRename: ((AlbumRoute) -> Unit)?,
    onDelete: ((AlbumRoute) -> Unit)?,
    modifier: Modifier,
) {
    val c = Luma.colors
    var menu by remember { mutableStateOf(false) }
    Column(modifier.combinedClickable(
        role = Role.Button,
        onClick = { onOpen(card.route) },
        onLongClick = { if (card.route.isVirtual) menu = true },
    )) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(c.surfaceContainer), contentAlignment = Alignment.Center) {
            if (card.cover != null) CoverImage(card.cover, Purpose.COVER, Modifier.fillMaxSize())
            else Icon(LumaIcons.AddToAlbum, null, tint = c.onBgMuted, modifier = Modifier.size(32.dp))
        }
        Text(card.route.title, style = LumaType.label, color = c.onBg, maxLines = 1, modifier = Modifier.padding(top = 8.dp))
        Text("${card.count} ảnh", style = LumaType.caption, color = c.onBgMuted)
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text("Đổi tên") }, onClick = { menu = false; onRename?.invoke(card.route) })
            DropdownMenuItem(text = { Text("Xóa album") }, onClick = { menu = false; onDelete?.invoke(card.route) })
        }
    }
}
