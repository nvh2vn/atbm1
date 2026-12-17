package vn.edu.lumagallery.image.common

import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.ArrayDeque
import kotlin.coroutines.resume

/**
 * Trần tổng số byte bitmap đang được giữ. [acquire] chờ (hủy được) khi vượt trần, theo thứ tự FIFO.
 * Luôn cho một yêu cầu đi qua khi chưa có gì được giữ, để yêu cầu lớn hơn trần không bị kẹt mãi.
 */
class ByteBudget(private val maxBytes: Long) {
    private class Waiter(val bytes: Long, val cont: kotlinx.coroutines.CancellableContinuation<Unit>)

    private val lock = Any()
    private var used = 0L
    private val waiters = ArrayDeque<Waiter>()

    val usedBytes: Long get() = synchronized(lock) { used }

    private fun fits(bytes: Long) = used == 0L || used + bytes <= maxBytes

    suspend fun acquire(bytes: Long) {
        synchronized(lock) {
            if (waiters.isEmpty() && fits(bytes)) {
                used += bytes
                return
            }
        }
        suspendCancellableCoroutine { cont ->
            val w = Waiter(bytes, cont)
            synchronized(lock) { waiters.add(w) }
            cont.invokeOnCancellation { synchronized(lock) { waiters.remove(w) }; drain() }
            drain()
        }
    }

    fun release(bytes: Long) {
        synchronized(lock) { used = (used - bytes).coerceAtLeast(0) }
        drain()
    }

    private fun drain() {
        val ready = ArrayList<Waiter>()
        synchronized(lock) {
            while (true) {
                val head = waiters.peekFirst() ?: break
                if (!fits(head.bytes)) break
                waiters.pollFirst()
                used += head.bytes
                ready.add(head)
            }
        }
        for (w in ready) {
            // Nếu waiter đã bị hủy giữa chừng thì trả lại phần đã cấp.
            if (w.cont.isActive) w.cont.resume(Unit) else release(w.bytes)
        }
    }
}
