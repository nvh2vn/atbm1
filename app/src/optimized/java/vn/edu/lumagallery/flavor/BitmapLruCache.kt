package vn.edu.lumagallery.flavor

import android.graphics.Bitmap
import vn.edu.lumagallery.image.common.ByteLruCache

/**
 * Cache bitmap theo **số byte** (allocationByteCount), không theo số mục (O2).
 * Có chỉ mục phụ theo mediaId để trình xem tìm "bất kỳ bản nào của ảnh này" làm khung tạm.
 */
class BitmapLruCache(maxBytes: Long) {
    private val lock = Any()
    private val byMedia = HashMap<Long, MutableSet<ImageKey>>()
    private val cache = ByteLruCache<ImageKey, Bitmap>(
        maxBytes,
        sizeOf = { it.allocationByteCount.toLong() },
        onRemoved = { key, _ ->
            val set = byMedia[key.mediaId]
            if (set != null) { set.remove(key); if (set.isEmpty()) byMedia.remove(key.mediaId) }
        },
    )

    fun get(key: ImageKey): Bitmap? = synchronized(lock) { cache.get(key) }

    fun put(key: ImageKey, bitmap: Bitmap) = synchronized(lock) {
        byMedia.getOrPut(key.mediaId) { HashSet() }.add(key)
        cache.put(key, bitmap)
    }

    /** Bản lớn nhất đang có của ảnh [mediaId] cùng [version]; null nếu không có. */
    fun anyFor(mediaId: Long, version: Long): Bitmap? = synchronized(lock) {
        val keys = byMedia[mediaId] ?: return null
        var best: ImageKey? = null
        for (k in keys) if (k.version == version && (best == null || k.bucket > best.bucket)) best = k
        best?.let { cache.get(it) }
    }

    fun trimTo(bytes: Long) = synchronized(lock) { cache.trimTo(bytes) }
    fun clear() = synchronized(lock) { cache.clear(); byMedia.clear() }
    fun sizeBytes(): Long = synchronized(lock) { cache.sizeBytes() }
    fun maxBytes(): Long = synchronized(lock) { cache.maxBytes() }
}
