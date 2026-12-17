package vn.edu.lumagallery

import org.junit.Assert.assertEquals
import org.junit.Test
import vn.edu.lumagallery.image.common.Decoding

class DecodingTest {
    @Test
    fun bitmapBytesMatchesPlanExample() {
        // PLAN 6.2: 4000×3000 ARGB_8888 ≈ 45,78 MiB; 300×225 ≈ 0,257 MiB.
        assertEquals(48_000_000L, Decoding.bitmapBytes(4000, 3000))
        assertEquals(270_000L, Decoding.bitmapBytes(300, 225))
    }
}
