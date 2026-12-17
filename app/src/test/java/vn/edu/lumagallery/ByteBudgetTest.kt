package vn.edu.lumagallery

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.edu.lumagallery.image.common.ByteBudget

@OptIn(ExperimentalCoroutinesApi::class)
class ByteBudgetTest {
    @Test
    fun acquireWithinBudgetDoesNotSuspend() = runTest {
        val b = ByteBudget(100)
        b.acquire(60)
        b.acquire(40)
        assertEquals(100, b.usedBytes)
    }

    @Test
    fun waitsUntilReleasedInFifoOrder() = runTest {
        val b = ByteBudget(100)
        b.acquire(100)
        val order = mutableListOf<Int>()
        val j1 = launch(start = CoroutineStart.UNDISPATCHED) { b.acquire(60); order.add(1) }
        val j2 = launch(start = CoroutineStart.UNDISPATCHED) { b.acquire(60); order.add(2) }
        advanceUntilIdle()
        assertTrue(order.isEmpty())
        b.release(100) // chỉ đủ chỗ cho một yêu cầu
        advanceUntilIdle()
        assertEquals(listOf(1), order)
        b.release(60)
        advanceUntilIdle()
        assertEquals(listOf(1, 2), order)
        j1.join(); j2.join()
    }

    @Test
    fun oversizedRequestPassesWhenNothingHeld() = runTest {
        val b = ByteBudget(100)
        b.acquire(500)
        assertEquals(500, b.usedBytes)
    }

    @Test
    fun cancelledWaiterDoesNotLeakBudget() = runTest {
        val b = ByteBudget(100)
        b.acquire(100)
        val j = launch(start = CoroutineStart.UNDISPATCHED) { b.acquire(50) }
        advanceUntilIdle()
        j.cancel()
        advanceUntilIdle()
        b.release(100)
        assertEquals(0, b.usedBytes)
        b.acquire(100) // không bị kẹt
        assertEquals(100, b.usedBytes)
    }
}
