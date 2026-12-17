package vn.edu.lumagallery.core.model

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Immutable

/** Mục đích của request ảnh. Hai flavor nhận cùng request; Optimized dùng nó để chọn chiến lược. */
enum class Purpose { GRID, STRIP, COVER, VIEWER_PREVIEW, VIEWER_FULL, ZOOM_TILE }

/** Độ ưu tiên khi xếp lịch: VISIBLE > VIEWER_NEIGHBOR > PREFETCH. */
enum class Priority { VISIBLE, VIEWER_NEIGHBOR, PREFETCH }

/** Thông tin tối thiểu về nguồn ảnh. Tách khỏi [MediaItem] để khóa cache gọn. */
@Immutable
data class MediaRef(
    val id: Long,
    val uri: Uri,
    val isVideo: Boolean,
    val version: Long,
    val mime: String,
    val width: Int,
    val height: Int,
    val orientation: Int,
)

fun MediaItem.ref() = MediaRef(id, uri, isVideo, version, mime, width, height, orientation)

/**
 * Yêu cầu một ảnh ở kích thước đích (pixel, theo hướng hiển thị).
 * [widthPx] × [heightPx] là khung chứa; ảnh có thể nhỏ hơn nếu nguồn nhỏ hơn.
 */
@Immutable
data class ImageRequest(
    val media: MediaRef,
    val widthPx: Int,
    val heightPx: Int,
    val purpose: Purpose,
    val priority: Priority = Priority.VISIBLE,
)

enum class FailReason { TOO_LARGE, DECODE_ERROR, NOT_FOUND }

/** Bitmap đang được UI sử dụng. UI phải [close] khi không còn hiển thị. */
class ImageLease(val bitmap: Bitmap, private val onClose: () -> Unit = {}) : AutoCloseable {
    private var closed = false

    @Synchronized
    override fun close() {
        if (!closed) {
            closed = true
            onClose()
        }
    }
}

sealed interface ImageResult {
    data class Loaded(val lease: ImageLease, val fromCache: Boolean) : ImageResult
    data class Failed(val reason: FailReason) : ImageResult
}

/** Gợi ý từ UI về trạng thái cuộn để pipeline lập lịch (Baseline có thể bỏ qua). */
data class ScrollHint(val fastScrolling: Boolean = false, val scrubbing: Boolean = false) {
    val busy: Boolean get() = fastScrolling || scrubbing
}

enum class TrimReason { UI_HIDDEN, MODERATE, CRITICAL }

/** Số liệu đếm nội bộ, chỉ để kiểm thử và nhật ký, không hiển thị trong app. */
data class PipelineStats(
    val decodes: Long = 0,
    val cacheHits: Long = 0,
    val guardRejections: Long = 0,
)
