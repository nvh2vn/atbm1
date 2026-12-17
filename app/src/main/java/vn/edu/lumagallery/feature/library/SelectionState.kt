package vn.edu.lumagallery.feature.library

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Trạng thái chọn nhiều dùng chung cho lưới Ảnh, Album và Tìm kiếm. Chỉ giữ `Long` id, không giữ object/bitmap. */
@Stable
class SelectionState {
    var selecting by mutableStateOf(false)
        private set
    var selected by mutableStateOf<Set<Long>>(emptySet())
        private set

    /** Toàn bộ id của màn đang chọn (để "Chọn tất cả"). Do màn hình đang hoạt động cung cấp. */
    var universe: () -> LongArray = { LongArray(0) }

    fun enter(initial: Long? = null) {
        selecting = true
        if (initial != null) selected = selected + initial
    }

    fun exit() {
        selecting = false
        selected = emptySet()
    }

    fun toggle(id: Long) {
        selected = if (id in selected) selected - id else selected + id
    }

    fun set(ids: Set<Long>) { selected = ids }

    fun selectAll() { selected = universe().toHashSet() }
    fun clearSelection() { selected = emptySet() }

    val allSelected: Boolean
        get() {
            val u = universe()
            return u.isNotEmpty() && selected.size >= u.size
        }
}
