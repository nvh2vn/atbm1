package vn.edu.lumagallery.app

import android.app.Activity
import android.app.PendingIntent
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.edu.lumagallery.core.model.MediaItem
import vn.edu.lumagallery.feature.viewer.MediaDetails
import vn.edu.lumagallery.feature.viewer.MediaDetailsLoader
import vn.edu.lumagallery.feature.viewer.ViewerActions

/**
 * Xóa/khôi phục/yêu thích/chia sẻ. Mọi thay đổi MediaStore đi qua hộp thoại xác nhận của hệ thống (API 30+),
 * không xóa ngầm. [systemRequest] chạy PendingIntent và trả về true nếu người dùng đồng ý.
 */
class MediaActions(
    private val activity: Activity,
    private val container: AppContainer,
    private val scope: CoroutineScope,
    private val systemRequest: suspend (PendingIntent) -> Boolean,
    private val message: (text: String, action: String?, onAction: (() -> Unit)?) -> Unit,
    private val pickAlbum: (List<Long>) -> Unit,
) : ViewerActions {
    private val resolver = activity.contentResolver
    private val detailsLoader = MediaDetailsLoader(activity, container.albums)

    private suspend fun uris(ids: Collection<Long>): List<Uri> = withContext(Dispatchers.IO) {
        container.reader.queryByIds(ids.toList(), includeTrashed = true).values.map { it.uri }
    }

    fun trashIds(ids: Collection<Long>, after: () -> Unit = {}) {
        scope.launch {
            val u = uris(ids)
            if (u.isEmpty()) return@launch
            if (systemRequest(MediaStore.createTrashRequest(resolver, u, true))) {
                container.refreshMedia()
                after()
                message("Đã chuyển ${ids.size} mục vào thùng rác", "Hoàn tác") { restoreIds(ids) }
            }
        }
    }

    fun restoreIds(ids: Collection<Long>, after: () -> Unit = {}) {
        scope.launch {
            val u = uris(ids)
            if (u.isEmpty()) return@launch
            if (systemRequest(MediaStore.createTrashRequest(resolver, u, false))) {
                container.refreshMedia()
                after()
                message("Đã khôi phục ${ids.size} mục", null, null)
            }
        }
    }

    fun deleteIds(ids: Collection<Long>, after: () -> Unit = {}) {
        scope.launch {
            val u = uris(ids)
            if (u.isEmpty()) return@launch
            if (systemRequest(MediaStore.createDeleteRequest(resolver, u))) {
                container.refreshMedia()
                after()
                message("Đã xóa vĩnh viễn ${ids.size} mục", null, null)
            }
        }
    }

    fun favoriteIds(ids: Collection<Long>, value: Boolean, after: () -> Unit = {}) {
        scope.launch {
            val u = uris(ids)
            if (u.isEmpty()) return@launch
            if (systemRequest(MediaStore.createFavoriteRequest(resolver, u, value))) {
                container.refreshMedia()
                after()
                message(if (value) "Đã thêm ${ids.size} mục vào Yêu thích" else "Đã bỏ yêu thích", null, null)
            }
        }
    }

    fun shareIds(ids: Collection<Long>) {
        scope.launch {
            val items = withContext(Dispatchers.IO) { container.reader.queryByIds(ids.toList()).values.toList() }
            if (items.isEmpty()) return@launch
            val uris = ArrayList(items.map { it.uri })
            val allImages = items.none { it.isVideo }
            val allVideos = items.all { it.isVideo }
            val type = if (allImages) "image/*" else if (allVideos) "video/*" else "*/*"
            val send = if (uris.size == 1) Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0])
            else Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            send.type = type
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            send.clipData = ClipData.newUri(resolver, "media", uris[0]).also { cd -> uris.drop(1).forEach { cd.addItem(ClipData.Item(it)) } }
            activity.startActivity(Intent.createChooser(send, null))
        }
    }

    // ---- ViewerActions ----
    override fun toggleFavorite(item: MediaItem, newValue: Boolean, onResult: (Boolean) -> Unit) {
        scope.launch {
            val u = listOf(item.uri)
            val ok = systemRequest(MediaStore.createFavoriteRequest(resolver, u, newValue))
            if (ok) container.refreshMedia()
            onResult(ok)
        }
    }

    override fun share(item: MediaItem) = shareIds(listOf(item.id))
    override fun addToAlbum(item: MediaItem) = pickAlbum(listOf(item.id))
    override fun trash(item: MediaItem) = trashIds(listOf(item.id))
    override fun restore(item: MediaItem) = restoreIds(listOf(item.id))
    override fun deletePermanently(item: MediaItem) = deleteIds(listOf(item.id))
    override suspend fun details(item: MediaItem): MediaDetails = detailsLoader.load(item)
}
