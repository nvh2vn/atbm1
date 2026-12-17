package vn.edu.lumagallery.image.common

/**
 * LRU giới hạn theo tổng **byte** (không theo số mục). Thuần Kotlin để kiểm thử trên JVM.
 * Giống `android.util.LruCache`: một mục lớn hơn cả trần cũng bị loại ngay sau khi thêm.
 */
class ByteLruCache<K : Any, V : Any>(
    private var maxBytes: Long,
    private val sizeOf: (V) -> Long,
    private val onRemoved: (K, V) -> Unit = { _, _ -> },
) {
    private val map = LinkedHashMap<K, V>(64, 0.75f, true)
    private var size = 0L

    @Synchronized fun get(key: K): V? = map[key]

    @Synchronized fun put(key: K, value: V) {
        map.put(key, value)?.let { old -> size -= sizeOf(old); onRemoved(key, old) }
        size += sizeOf(value)
        trimLocked(maxBytes)
    }

    @Synchronized fun trimTo(bytes: Long) = trimLocked(bytes)

    @Synchronized fun clear() = trimLocked(-1)

    @Synchronized fun resize(newMax: Long) { maxBytes = newMax; trimLocked(maxBytes) }

    @Synchronized fun sizeBytes(): Long = size
    @Synchronized fun maxBytes(): Long = maxBytes
    @Synchronized fun count(): Int = map.size

    private fun trimLocked(limit: Long) {
        val it = map.entries.iterator()
        while ((size > limit || limit < 0) && it.hasNext()) {
            val e = it.next()
            it.remove()
            size -= sizeOf(e.value)
            onRemoved(e.key, e.value)
        }
    }
}
