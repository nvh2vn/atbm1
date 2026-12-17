package vn.edu.lumagallery.data.media

import androidx.compose.runtime.Immutable

/** Điều kiện lọc có thể kết hợp (chip Video + Yêu thích + Năm nay…). */
@Immutable
data class MediaFilter(
    val videosOnly: Boolean = false,
    val screenshotsOnly: Boolean = false,
    val favoritesOnly: Boolean = false,
    val trashedOnly: Boolean = false,
    val bucketId: Long? = null,
    val ids: Set<Long>? = null,
    val nameQuery: String? = null,
    val dateFromMs: Long? = null,
    val dateToMs: Long? = null,
    /** Nhiều khoảng ngày [từ, đến) nối bằng OR (ví dụ "tháng 3" ở mọi năm). */
    val dateRangesMs: List<Pair<Long, Long>>? = null,
) {
    companion object {
        val ALL = MediaFilter()
    }
}
