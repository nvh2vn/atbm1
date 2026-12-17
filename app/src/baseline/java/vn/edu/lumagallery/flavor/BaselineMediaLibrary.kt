package vn.edu.lumagallery.flavor

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.edu.lumagallery.core.model.MediaItem
import vn.edu.lumagallery.data.media.LibraryIndex
import vn.edu.lumagallery.data.media.LibraryState
import vn.edu.lumagallery.data.media.MediaFilter
import vn.edu.lumagallery.data.media.MediaLibrary
import vn.edu.lumagallery.data.media.MediaStoreReader

/**
 * Thư viện Baseline: tải **toàn bộ** metadata gọn một lần vào RAM (không giải mã ảnh nào),
 * làm mới toàn bộ danh sách khi MediaStore thay đổi.
 */
class BaselineMediaLibrary(
    private val reader: MediaStoreReader,
    private val filter: MediaFilter,
    private val scope: CoroutineScope,
    changes: Flow<Unit>,
) : MediaLibrary {

    private class Snapshot(val items: List<MediaItem>, val positions: Map<Long, Int>)

    @Volatile private var snapshot = Snapshot(emptyList(), emptyMap())
    private val _state = MutableStateFlow(LibraryState())
    override val state: StateFlow<LibraryState> = _state
    override val loadTick: State<Int> = mutableIntStateOf(0)

    init {
        scope.launch {
            reload()
            changes.collect { reload() }
        }
    }

    private suspend fun reload() {
        try {
            val items = withContext(Dispatchers.IO) { reader.queryAll(filter) }
            val positions = HashMap<Long, Int>(items.size * 2)
            items.forEachIndexed { i, it -> positions[it.id] = i }
            val index = LibraryIndex(LongArray(items.size) { items[it].id }, LongArray(items.size) { items[it].dateTakenMs })
            snapshot = Snapshot(items, positions)
            _state.value = LibraryState(index, _state.value.revision + 1, loading = false)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.value = _state.value.copy(loading = false, error = true)
        }
    }

    override fun peek(position: Int): MediaItem? = snapshot.items.getOrNull(position)
    override fun ensure(positions: IntRange) = Unit
    override fun positionOf(id: Long): Int = snapshot.positions[id] ?: -1
    override fun close() = Unit
}
