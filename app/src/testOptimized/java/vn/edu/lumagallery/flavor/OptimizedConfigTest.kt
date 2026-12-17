package vn.edu.lumagallery.flavor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OptimizedConfigTest {
    @Test
    fun nullOrAllEnablesEverything() {
        assertEquals(OptimizedConfig.ALL, OptimizedConfig.parse(null))
        assertEquals(OptimizedConfig.ALL, OptimizedConfig.parse("all"))
        assertEquals("O1,O2mem,O2sf,O3,O4,O5,O6", OptimizedConfig.ALL.describe())
    }

    @Test
    fun listsOnlyRequestedTechniques() {
        val c = OptimizedConfig.parse("O1, o2")
        assertTrue(c.targetSizeDecode && c.memoryCache && c.singleFlight)
        assertFalse(c.diskCache || c.pagedMetadata || c.scheduling || c.adaptiveTrim)
        assertEquals("O1,O2mem,O2sf", c.describe())
    }

    @Test
    fun noneDisablesAll() {
        assertEquals("none", OptimizedConfig.parse("none").describe())
    }
}
