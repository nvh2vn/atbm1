package vn.edu.lumagallery.flavor

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PriorityGateTest {
    @Test
    fun servesHigherPriorityFirstThenNewestFirst() = runTest {
        val gate = PriorityGate(1)
        gate.acquire(0) // chiếm slot duy nhất
        val order = mutableListOf<String>()
        fun enqueue(name: String, prio: Int) = launch(start = CoroutineStart.UNDISPATCHED) {
            gate.acquire(prio); order.add(name); gate.release()
        }
        enqueue("prefetch", 2)
        enqueue("visible-old", 0)
        enqueue("neighbor", 1)
        enqueue("visible-new", 0)
        advanceUntilIdle()
        gate.release()
        advanceUntilIdle()
        assertEquals(listOf("visible-new", "visible-old", "neighbor", "prefetch"), order)
    }

    @Test
    fun cancelledWaiterFreesItsPlace() = runTest {
        val gate = PriorityGate(1)
        gate.acquire(0)
        val ran = mutableListOf<String>()
        val a = launch(start = CoroutineStart.UNDISPATCHED) { gate.acquire(0); ran.add("a"); gate.release() }
        launch(start = CoroutineStart.UNDISPATCHED) { gate.acquire(0); ran.add("b"); gate.release() }
        advanceUntilIdle()
        a.cancel()
        advanceUntilIdle()
        assertEquals(1, gate.queued)
        gate.release()
        advanceUntilIdle()
        assertEquals(listOf("b"), ran)
    }
}
