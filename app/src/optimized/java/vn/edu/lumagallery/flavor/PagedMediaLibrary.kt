package vn.edu.lumagallery.flavor

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.edu.lumagallery.core.model.MediaItem
import vn.edu.lumagallery.data.media.LibraryIndex
import vn.edu.lumagallery.data.media.LibraryState
import vn.edu.lumagallery.data.media.MediaFilter
import vn.edu.lumagallery.data.media.MediaLibrary
import vn.edu.lumagallery.data.media.MediaStoreReader

/**
 * Thư viện Optimized (O4): chỉ giữ **chỉ mục gọn** (`_id` + ngày, 16 byte/mục) và nạp metadata đầy đủ theo trang
 * khi ô sắp hiển thị. Metadata nằm trong LRU giới hạn số mục. Khi MediaStore đổi, chỉ mục được làm mới nhưng
 * metadata cũ vẫn hiển thị trong lúc trang đang được nạp lại (không nhấp nháy ô trống).
 *
 * Giới hạn đã biết: vẫn đọc 2 cột của **toàn bộ** thư viện một lần để có thứ tự và tiêu đề nhóm; phần tiết kiệm là
 * không nạp 17 cột metadata và không tạo đối tượng MediaItem cho các ảnh chưa hiển thị.
 */
class PagedMediaLibrary(
    private val reader: MediaStoreReader,
    private val filter: MediaFilter,
    private val scope: CoroutineScope,
    changes: Flow<Unit>,
    private val pageSize: Int = PAGE_SIZE,
    private val maxItems: Int = MAX_ITEMS,
) : MediaLibrary {

    private val _state = MutableStateFlow(LibraryState())
    override val state: StateFlow<LibraryState> = _state
    private val tickState = mutableIntStateOf(0)
    override val loadTick: State<Int> = tickState

    private val lock = Any()
    private val items = object : LinkedHashMap<Long, MediaItem>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, MediaItem>?) = size > maxItems
    }
    private val freshPages = HashSet<Int>()
    private val loadingPages = HashSet<Int>()
    @Volatile private var ids: LongArray = LongArray(0)
    @Volatile private var positions: HashMap<Long, Int>? = null
    @Volatile private var revision = 0

    init {
        scope.launch {
            reloadIndex()
            changes.collect { reloadIndex() }
        }
    }

    private suspend fun reloadIndex() {
        try {
            val index = withContext(Dispatchers.IO) { reader.queryIndex(filter) }
            synchronized(lock) {
                ids = index.ids
                positions = null
                freshPages.clear()
                loadingPages.clear()
                revision++
            }
            _state.value = LibraryState(index, _state.value.revision + 1, loading = false)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.value = _state.value.copy(loading = false, error = true)
        }
    }

    override fun peek(position: Int): MediaItem? = synchronized(lock) {
        val id = ids.getOrNull(position) ?: return null
        items[id]
    }

    override fun ensure(positions: IntRange) {
        if (positions.isEmpty()) return
        val size = ids.size
        if (size == 0) return
        val first = positions.first.coerceAtLeast(0) / pageSize
        val last = positions.last.coerceAtMost(size - 1) / pageSize
        for (p in first..last) {
            val rev: Int
            val pageIds: LongArray
            synchronized(lock) {
                if (p in freshPages || p in loadingPages) continue
                loadingPages.add(p)
                rev = revision
                val from = p * pageSize
                pageIds = ids.copyOfRange(from, minOf(from + pageSize, ids.size))
            }
            scope.launch(Dispatchers.IO) {
                val map = try { reader.queryByIds(pageIds.toList()) } catch (e: Exception) { emptyMap() }
                synchronized(lock) {
                    loadingPages.remove(p)
                    if (rev == revision) { // bỏ kết quả của chỉ mục đã cũ
                        for (id in pageIds) map[id]?.let { items[id] = it }
                        freshPages.add(p)
                    }
                }
                tickState.intValue++
            }
        }
    }

    override fun positionOf(id: Long): Int {
        var m = positions
        if (m == null) {
            synchronized(lock) {
                m = positions ?: HashMap<Long, Int>(ids.size * 2).also { map -> ids.forEachIndexed { i, v -> map[v] = i }; positions = map }
            }
        }
        return m!![id] ?: -1
    }

    override fun close() = Unit

    companion object {
        const val PAGE_SIZE = 200
        const val MAX_ITEMS = 4000
    }
}
