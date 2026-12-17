package vn.edu.lumagallery.data.media

import androidx.compose.runtime.State
import kotlinx.coroutines.flow.StateFlow
import vn.edu.lumagallery.core.model.MediaItem

/**
 * Chỉ mục gọn của thư viện theo thứ tự hiển thị (mới nhất trước). Dùng để dựng tiêu đề nhóm,
 * khóa ổn định cho lưới và scrubber mà không cần tải toàn bộ metadata.
 */
class LibraryIndex(val ids: LongArray, val datesMs: LongArray) {
    val size: Int get() = ids.size

    companion object {
        val EMPTY = LibraryIndex(LongArray(0), LongArray(0))
    }
}

data class LibraryState(
    val index: LibraryIndex = LibraryIndex.EMPTY,
    /** Tăng mỗi lần chỉ mục được làm mới (MediaStore đổi). */
    val revision: Int = 0,
    val loading: Boolean = true,
    val error: Boolean = false,
)

/**
 * Hợp đồng chung giữa UI và lớp dữ liệu media. Baseline tải toàn bộ metadata một lần;
 * Optimized chỉ giữ chỉ mục gọn và nạp metadata theo trang (O4).
 */
interface MediaLibrary {
    val state: StateFlow<LibraryState>

    /** Tăng mỗi khi có thêm metadata được nạp, để UI đọc trong composition và vẽ lại ô. */
    val loadTick: State<Int>

    /** Metadata ở vị trí [position] nếu đã nạp, ngược lại null (UI hiện ô trống). */
    fun peek(position: Int): MediaItem?

    /** Yêu cầu nạp metadata cho các vị trí đang hiển thị. Không chặn. */
    fun ensure(positions: IntRange)

    fun positionOf(id: Long): Int

    fun close()
}
