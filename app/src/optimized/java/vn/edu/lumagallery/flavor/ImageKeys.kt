package vn.edu.lumagallery.flavor

import vn.edu.lumagallery.core.model.ImageRequest
import vn.edu.lumagallery.core.model.Purpose

/**
 * Khóa cache của Optimized: id + phiên bản (dateModified) + bucket kích thước + chế độ.
 * Bucket hóa kích thước để các mức cột khác nhau và dải thumbnail dùng chung bản đã giải mã.
 */
data class ImageKey(val mediaId: Long, val version: Long, val bucket: Int, val isVideo: Boolean) {
    /** Tên tệp cache đĩa, ổn định giữa các lần chạy. */
    fun fileName(): String = "${if (isVideo) "v" else "i"}${mediaId}_${version}_$bucket"
}

object ImageKeys {
    /** Các cạnh dài hợp lệ (px). Giá trị nhỏ nhất ≈ ô 7 cột/dải thumbnail. */
    val BUCKETS = intArrayOf(128, 192, 256, 384, 512, 768, 1024, 1536, 2048, 3072, 4096)

    /** Bucket nhỏ nhất ≥ [longSide] (không vượt bucket lớn nhất). */
    fun bucketFor(longSide: Int): Int {
        for (b in BUCKETS) if (b >= longSide) return b
        return BUCKETS.last()
    }

    fun keyOf(mediaId: Long, version: Long, isVideo: Boolean, widthPx: Int, heightPx: Int): ImageKey =
        ImageKey(mediaId, version, bucketFor(maxOf(widthPx, heightPx)), isVideo)

    fun keyOf(r: ImageRequest): ImageKey = keyOf(r.media.id, r.media.version, r.media.isVideo, r.widthPx, r.heightPx)

    /** Khung giải mã (rộng, cao): cạnh dài = bucket, giữ tỉ lệ của yêu cầu. */
    fun decodeBox(widthPx: Int, heightPx: Int, bucket: Int): Pair<Int, Int> {
        val ar = widthPx.toFloat() / heightPx.coerceAtLeast(1)
        return if (ar >= 1f) bucket to (bucket / ar).toInt().coerceAtLeast(1) else (bucket * ar).toInt().coerceAtLeast(1) to bucket
    }

    /** Cache đĩa chỉ cho thumbnail nhỏ; ảnh trình xem lớn quá tốn đĩa mà ít lợi. */
    fun diskCacheable(purpose: Purpose, key: ImageKey): Boolean =
        purpose != Purpose.VIEWER_FULL && purpose != Purpose.ZOOM_TILE && key.bucket <= 512
}
