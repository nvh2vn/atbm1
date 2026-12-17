package vn.edu.lumagallery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.edu.lumagallery.image.common.ByteLruCache

class ByteLruCacheTest {
    private fun cache(max: Long, removed: MutableList<String> = mutableListOf()) =
        ByteLruCache<String, Int>(max, sizeOf = { it.toLong() }, onRemoved = { k, _ -> removed.add(k) })

    @Test
    fun staysWithinByteBudgetAndEvictsLeastRecentlyUsed() {
        val removed = mutableListOf<String>()
        val c = cache(100, removed)
        c.put("a", 40); c.put("b", 40)
        assertEquals(80, c.sizeBytes())
        c.get("a") // a gần đây hơn b
        c.put("c", 40) // 120 > 100 → loại b
        assertEquals(listOf("b"), removed)
        assertNull(c.get("b"))
        assertEquals(40, c.get("a"))
        assertTrue(c.sizeBytes() <= 100)
    }

    @Test
    fun entryLargerThanBudgetIsDroppedImmediately() {
        val c = cache(50)
        c.put("big", 80)
        assertNull(c.get("big"))
        assertEquals(0, c.sizeBytes())
    }

    @Test
    fun replacingKeyAdjustsSize() {
        val c = cache(100)
        c.put("a", 30); c.put("a", 50)
        assertEquals(50, c.sizeBytes())
        assertEquals(1, c.count())
    }

    @Test
    fun trimToAndClear() {
        val c = cache(100)
        c.put("a", 30); c.put("b", 30); c.put("c", 30)
        c.trimTo(40)
        assertEquals(1, c.count())
        assertEquals(30, c.sizeBytes())
        c.clear()
        assertEquals(0, c.count())
        assertEquals(0, c.sizeBytes())
    }
}
