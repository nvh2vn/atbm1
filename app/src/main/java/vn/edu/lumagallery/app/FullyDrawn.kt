package vn.edu.lumagallery.app

/**
 * Tín hiệu "nội dung đầu tiên đã sẵn sàng" để gọi `reportFullyDrawn()` (đo TTFD).
 * Phát khi ô ảnh đầu tiên có ảnh, hoặc khi thư viện đã tải xong mà rỗng. Chỉ phát một lần.
 */
object FullyDrawn {
    @Volatile private var callback: (() -> Unit)? = null

    fun register(cb: () -> Unit) { callback = cb }

    fun signal() {
        val cb = callback ?: return
        callback = null
        cb()
    }
}
