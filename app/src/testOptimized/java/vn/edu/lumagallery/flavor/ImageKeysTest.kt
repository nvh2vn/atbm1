package vn.edu.lumagallery.flavor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.edu.lumagallery.core.model.Purpose

class ImageKeysTest {
    private fun key(w: Int, h: Int, id: Long = 1, version: Long = 10) = ImageKeys.keyOf(id, version, false, w, h)

    @Test
    fun bucketIsSmallestAtLeastLongSide() {
        assertEquals(128, ImageKeys.bucketFor(1))
        assertEquals(128, ImageKeys.bucketFor(128))
        assertEquals(192, ImageKeys.bucketFor(129))
        assertEquals(512, ImageKeys.bucketFor(500))
        assertEquals(4096, ImageKeys.bucketFor(99999))
    }

    @Test
    fun cellsOfSimilarSizeShareKeysAndDifferentSizesDoNot() {
        assertEquals(key(360, 360), key(370, 360))
        assertFalse(key(360, 360) == key(216, 216))
    }

    @Test
    fun keyChangesWithVersionAndMedia() {
        assertFalse(key(256, 256, version = 10) == key(256, 256, version = 11))
        assertFalse(key(256, 256, id = 1) == key(256, 256, id = 2))
    }

    @Test
    fun decodeBoxKeepsAspectAndUsesBucketAsLongSide() {
        assertEquals(512 to 256, ImageKeys.decodeBox(400, 200, 512))
        assertEquals(256 to 512, ImageKeys.decodeBox(200, 400, 512))
        assertEquals(256 to 256, ImageKeys.decodeBox(256, 256, 256))
    }

    @Test
    fun onlySmallThumbnailsAreDiskCacheable() {
        assertTrue(ImageKeys.diskCacheable(Purpose.GRID, key(256, 256)))
        assertFalse(ImageKeys.diskCacheable(Purpose.VIEWER_FULL, key(256, 256)))
        assertFalse(ImageKeys.diskCacheable(Purpose.GRID, key(1500, 1500)))
    }

    @Test
    fun fileNameIsStableAndDistinguishesVideo() {
        assertEquals("i1_10_256", ImageKeys.keyOf(1, 10, false, 256, 256).fileName())
        assertEquals("v1_10_256", ImageKeys.keyOf(1, 10, true, 256, 256).fileName())
    }
}
