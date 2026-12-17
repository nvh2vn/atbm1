package vn.edu.lumagallery.flavor

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.IOException

/**
 * Cache thumbnail trên đĩa (O3). Tệp đã thu nhỏ, ghi ra tệp tạm rồi đổi tên nguyên tử, có trần dung lượng,
 * loại bỏ theo lastModified (LRU). Không lưu tệp nguồn. Nằm trong thư mục cache riêng của app.
 */
class DiskThumbCache(private val dir: File, private val maxBytes: Long = 64L * 1024 * 1024) {
    private val lock = Any()
    @Volatile private var approxSize = -1L

    init { dir.mkdirs() }

    private fun file(key: ImageKey) = File(dir, key.fileName() + EXT)

    fun read(key: ImageKey): Bitmap? {
        val f = file(key)
        if (!f.isFile) return null
        return try {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            val bmp = BitmapFactory.decodeFile(f.path, opts)
            if (bmp == null) { f.delete(); return null }
            f.setLastModified(System.currentTimeMillis()) // đánh dấu vừa dùng
            bmp
        } catch (e: Exception) {
            f.delete()
            null
        }
    }

    fun write(key: ImageKey, bitmap: Bitmap) {
        val target = file(key)
        val tmp = File(dir, key.fileName() + ".tmp")
        try {
            tmp.outputStream().use { out ->
                val ok = if (bitmap.hasAlpha()) bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                else bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                if (!ok) throw IOException("compress failed")
            }
            if (!tmp.renameTo(target)) { tmp.delete(); return }
            synchronized(lock) {
                approxSize = if (approxSize >= 0) approxSize + target.length() else -1
                if (approxSize < 0 || approxSize > maxBytes) trim()
            }
        } catch (e: Exception) {
            tmp.delete() // đĩa đầy/lỗi I/O: bỏ qua, ảnh vẫn hiển thị được từ bộ nhớ
        }
    }

    /** Dọn theo LRU cho tới khi dưới 90% trần. */
    private fun trim() {
        val files = dir.listFiles { f -> f.name.endsWith(EXT) } ?: return
        var total = files.sumOf { it.length() }
        if (total > maxBytes) {
            for (f in files.sortedBy { it.lastModified() }) {
                if (total <= maxBytes * 9 / 10) break
                total -= f.length()
                f.delete()
            }
        }
        approxSize = total
    }

    fun sizeBytes(): Long = dir.listFiles()?.sumOf { it.length() } ?: 0L

    fun clear() {
        synchronized(lock) {
            dir.listFiles()?.forEach { it.delete() }
            approxSize = 0
        }
    }

    private companion object {
        const val EXT = ".thumb"
        const val JPEG_QUALITY = 88
    }
}
