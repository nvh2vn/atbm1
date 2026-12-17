package vn.edu.lumagallery.feature.viewer

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import vn.edu.lumagallery.core.model.MediaItem
import vn.edu.lumagallery.data.media.MediaLibrary

/** Một phiên xem ảnh bắt đầu từ lưới/album/tìm kiếm. */
class ViewerSession(
    val library: MediaLibrary,
    val startPosition: Int,
    /** Bitmap đang hiển thị trong ô vừa chạm (cùng khung đầu cho hero ở cả hai flavor). */
    val heroBitmap: ImageBitmap?,
    /** Bounds (tọa độ cửa sổ) của ô lúc mở. */
    val sourceBounds: Rect?,
    /** Bounds hiện tại của ô theo id nếu đang hiển thị. */
    val boundsOf: (Long) -> Rect?,
    /** Cuộn lưới nguồn để vị trí [position] hiện ra (dùng trước khi thu về ô). */
    val reveal: suspend (position: Int) -> Unit,
    /** Đang xem trong "Gần đây đã xóa". */
    val inTrash: Boolean = false,
)

/** Hành động trong trình xem. Cài đặt ở tầng ứng dụng (cần Activity cho hộp thoại hệ thống). */
interface ViewerActions {
    fun toggleFavorite(item: MediaItem, newValue: Boolean, onResult: (success: Boolean) -> Unit)
    fun share(item: MediaItem)
    fun addToAlbum(item: MediaItem)
    fun trash(item: MediaItem)
    fun restore(item: MediaItem)
    fun deletePermanently(item: MediaItem)
    suspend fun details(item: MediaItem): MediaDetails
}

data class MediaDetails(
    val fileName: String,
    val dateText: String,
    val timeText: String,
    val sizeText: String,
    val resolutionText: String,
    val folder: String,
    val mime: String,
    val camera: String?,
    val exposure: String?,
    val location: String?,
    val albums: List<String>,
)

/** Hình học dùng chung giữa hero, trang trình xem và thu về ô. */
internal fun fitRect(aspect: Float, width: Float, height: Float): Rect {
    var w = width
    var h = if (aspect > 0f) width / aspect else height
    if (h > height) { h = height; w = height * aspect }
    return Rect((width - w) / 2f, (height - h) / 2f, (width + w) / 2f, (height + h) / 2f)
}
