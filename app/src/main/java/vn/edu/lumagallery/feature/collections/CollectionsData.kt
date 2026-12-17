package vn.edu.lumagallery.feature.collections

import androidx.compose.runtime.Immutable
import vn.edu.lumagallery.core.model.MediaItem
import vn.edu.lumagallery.data.local.AlbumEntity
import vn.edu.lumagallery.data.local.AlbumItemEntity
import vn.edu.lumagallery.data.media.MediaFilter
import vn.edu.lumagallery.data.media.MediaStoreReader

enum class AlbumKind { FAVORITES, VIDEOS, SCREENSHOTS, TRASH, VIRTUAL, DEVICE }

/** Đích điều hướng tới một tập ảnh (album ảo, thư mục, mục ghim). */
@Immutable
data class AlbumRoute(val title: String, val kind: AlbumKind, val filter: MediaFilter, val albumId: Long? = null) {
    val isVirtual: Boolean get() = kind == AlbumKind.VIRTUAL
    val isTrash: Boolean get() = kind == AlbumKind.TRASH
}

@Immutable
data class CollectionCard(val route: AlbumRoute, val count: Int, val cover: MediaItem?)

@Immutable
data class CollectionsData(val pins: List<CollectionCard>, val mine: List<CollectionCard>, val device: List<CollectionCard>)

/** Dựng dữ liệu tab Bộ sưu tập. Blocking: gọi từ Dispatchers.IO. */
fun loadCollections(reader: MediaStoreReader, albums: List<AlbumEntity>, links: List<AlbumItemEntity>): CollectionsData {
    fun card(route: AlbumRoute): CollectionCard {
        val idx = reader.queryIndex(route.filter)
        val cover = idx.ids.firstOrNull()?.let { reader.queryOne(it) }
        return CollectionCard(route, idx.size, cover)
    }
    val pins = listOf(
        card(AlbumRoute("Yêu thích", AlbumKind.FAVORITES, MediaFilter(favoritesOnly = true))),
        card(AlbumRoute("Video", AlbumKind.VIDEOS, MediaFilter(videosOnly = true))),
        card(AlbumRoute("Ảnh chụp màn hình", AlbumKind.SCREENSHOTS, MediaFilter(screenshotsOnly = true))),
        card(AlbumRoute("Gần đây đã xóa", AlbumKind.TRASH, MediaFilter(trashedOnly = true))),
    )
    val byAlbum = links.groupBy({ it.albumId }, { it.mediaId })
    val mine = albums.map { a ->
        card(AlbumRoute(a.name, AlbumKind.VIRTUAL, MediaFilter(ids = byAlbum[a.id].orEmpty().toSet()), a.id))
    }
    val device = reader.queryBuckets().map { b ->
        CollectionCard(
            AlbumRoute(b.name.ifBlank { "Không tên" }, AlbumKind.DEVICE, MediaFilter(bucketId = b.bucketId)),
            b.count, b.coverId?.let { reader.queryOne(it) },
        )
    }
    return CollectionsData(pins, mine, device)
}
