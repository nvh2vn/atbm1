package vn.edu.lumagallery.flavor

import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.PriorityQueue
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume

/**
 * Cổng giới hạn số decode đồng thời, ưu tiên VISIBLE > VIEWER_NEIGHBOR > PREFETCH (O5).
 * Cùng mức ưu tiên thì request **mới hơn** được phục vụ trước (khi cuộn, thứ đang trên màn hình là thứ mới nhất).
 * Hủy được: waiter bị hủy rời hàng đợi, không chiếm slot.
 */
class PriorityGate(private val permits: Int) {
    private class Waiter(val priority: Int, val seq: Long, val cont: kotlinx.coroutines.CancellableContinuation<Unit>)

    private val lock = Any()
    private var running = 0
    private val seq = AtomicLong()
    private val waiting = PriorityQueue<Waiter>(compareBy<Waiter> { it.priority }.thenByDescending { it.seq })

    val queued: Int get() = synchronized(lock) { waiting.size }

    suspend fun acquire(priority: Int) {
        synchronized(lock) {
            if (running < permits && waiting.isEmpty()) { running++; return }
        }
        suspendCancellableCoroutine<Unit> { cont ->
            val w = Waiter(priority, seq.incrementAndGet(), cont)
            synchronized(lock) { waiting.add(w) }
            cont.invokeOnCancellation { synchronized(lock) { waiting.remove(w) } }
            pump()
        }
    }

    fun release() {
        synchronized(lock) { running-- }
        pump()
    }

    private fun pump() {
        while (true) {
            val w = synchronized(lock) {
                if (running < permits) waiting.poll()?.also { running++ } else null
            } ?: return
            // Nếu đã bị hủy trước khi chạy tới đây thì trả lại slot.
            w.cont.resume(Unit) { release() }
        }
    }
}
