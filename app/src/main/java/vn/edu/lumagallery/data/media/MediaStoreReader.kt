package vn.edu.lumagallery.data.media

import android.content.ContentResolver
import android.content.ContentUris
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import vn.edu.lumagallery.core.model.DeviceBucket
import vn.edu.lumagallery.core.model.MediaItem
import vn.edu.lumagallery.core.model.MediaKind

/**
 * Truy vấn MediaStore dùng chung cho hai flavor (projection, sắp xếp ổn định, ánh xạ cột giống nhau).
 * Mọi hàm là blocking: gọi từ Dispatchers.IO. Cursor luôn được đóng bằng `use`.
 */
class MediaStoreReader(private val resolver: ContentResolver) {

    private val filesUri: Uri = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
    private val imagesUri: Uri = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    private val videosUri: Uri = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)

    /** Toàn bộ metadata theo thứ tự hiển thị (dùng bởi Baseline). */
    fun queryAll(filter: MediaFilter): List<MediaItem> {
        if (filter.ids?.isEmpty() == true) return emptyList()
        val out = ArrayList<MediaItem>()
        resolver.query(filesUri, ITEM_PROJECTION, args(filter), null)?.use { c ->
            val cols = ItemColumns(c)
            while (c.moveToNext()) out.add(cols.read(c))
        }
        return out
    }

    /** Chỉ mục gọn: chỉ `_id` và ngày (dùng bởi Optimized). */
    fun queryIndex(filter: MediaFilter): LibraryIndex {
        if (filter.ids?.isEmpty() == true) return LibraryIndex.EMPTY
        resolver.query(filesUri, INDEX_PROJECTION, args(filter), null)?.use { c ->
            val n = c.count
            val ids = LongArray(n)
            val dates = LongArray(n)
            val idCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
            val takenCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_TAKEN)
            val addedCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
            var i = 0
            while (c.moveToNext() && i < n) {
                ids[i] = c.getLong(idCol)
                dates[i] = effectiveDate(c.getLong(takenCol), c.getLong(addedCol))
                i++
            }
            return if (i == n) LibraryIndex(ids, dates) else LibraryIndex(ids.copyOf(i), dates.copyOf(i))
        }
        return LibraryIndex.EMPTY
    }

    /** Metadata đầy đủ của các `_id` cho trước (kể cả mục đã vào thùng rác nếu [includeTrashed]). */
    fun queryByIds(ids: List<Long>, includeTrashed: Boolean = false): Map<Long, MediaItem> {
        if (ids.isEmpty()) return emptyMap()
        val bundle = Bundle().apply {
            putString(ContentResolver.QUERY_ARG_SQL_SELECTION, "${MediaStore.Files.FileColumns._ID} IN (${ids.joinToString(",")})")
            putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, if (includeTrashed) MediaStore.MATCH_INCLUDE else MediaStore.MATCH_EXCLUDE)
        }
        val out = HashMap<Long, MediaItem>(ids.size * 2)
        resolver.query(filesUri, ITEM_PROJECTION, bundle, null)?.use { c ->
            val cols = ItemColumns(c)
            while (c.moveToNext()) {
                val it = cols.read(c)
                out[it.id] = it
            }
        }
        return out
    }

    fun queryOne(id: Long): MediaItem? = queryByIds(listOf(id), includeTrashed = true)[id]

    /** Gom theo thư mục: đếm và ảnh bìa (mục mới nhất). Một lượt quét 4 cột. */
    fun queryBuckets(): List<DeviceBucket> {
        val map = LinkedHashMap<Long, IntArray>()
        val names = HashMap<Long, String>()
        val covers = HashMap<Long, Long>()
        resolver.query(filesUri, BUCKET_PROJECTION, args(MediaFilter.ALL), null)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
            val bidCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_ID)
            val bnCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
            while (c.moveToNext()) {
                val bid = c.getLong(bidCol)
                val counter = map.getOrPut(bid) { intArrayOf(0) }
                counter[0]++
                if (bid !in covers) {
                    covers[bid] = c.getLong(idCol)
                    names[bid] = c.getString(bnCol) ?: ""
                }
            }
        }
        return map.map { (bid, cnt) -> DeviceBucket(bid, names[bid].orEmpty(), cnt[0], covers[bid]) }
            .sortedByDescending { it.count }
    }

    fun count(filter: MediaFilter): Int {
        if (filter.ids?.isEmpty() == true) return 0
        resolver.query(filesUri, arrayOf(MediaStore.Files.FileColumns._ID), args(filter), null)?.use { return it.count }
        return 0
    }

    // ---------------------------------------------------------------- nội bộ

    private fun args(f: MediaFilter): Bundle {
        val sel = StringBuilder()
        val sa = ArrayList<String>()
        fun and(clause: String) {
            if (sel.isNotEmpty()) sel.append(" AND ")
            sel.append('(').append(clause).append(')')
        }
        val mt = MediaStore.Files.FileColumns.MEDIA_TYPE
        if (f.videosOnly) and("$mt = ${MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO}")
        else and("$mt = ${MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE} OR $mt = ${MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO}")
        if (f.screenshotsOnly) {
            and("${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? OR ${MediaStore.MediaColumns.BUCKET_DISPLAY_NAME} = ?")
            sa.add("%Screenshots%"); sa.add("Screenshots")
        }
        f.bucketId?.let { and("${MediaStore.MediaColumns.BUCKET_ID} = $it") }
        f.ids?.let { ids -> and("${MediaStore.Files.FileColumns._ID} IN (${ids.joinToString(",")})") }
        f.nameQuery?.takeIf { it.isNotBlank() }?.let {
            and("${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? ESCAPE '\\'")
            sa.add("%" + it.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%")
        }
        f.dateFromMs?.let { and("${MediaStore.MediaColumns.DATE_TAKEN} >= $it") }
        f.dateToMs?.let { and("${MediaStore.MediaColumns.DATE_TAKEN} < $it") }
        f.dateRangesMs?.takeIf { it.isNotEmpty() }?.let { ranges ->
            and(ranges.joinToString(" OR ") { (a, b) -> "(${MediaStore.MediaColumns.DATE_TAKEN} >= $a AND ${MediaStore.MediaColumns.DATE_TAKEN} < $b)" })
        }

        return Bundle().apply {
            putString(ContentResolver.QUERY_ARG_SQL_SELECTION, sel.toString())
            putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, sa.toTypedArray())
            putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, SORT_ORDER)
            putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, if (f.trashedOnly) MediaStore.MATCH_ONLY else MediaStore.MATCH_EXCLUDE)
            if (f.favoritesOnly) putInt(MediaStore.QUERY_ARG_MATCH_FAVORITE, MediaStore.MATCH_ONLY)
        }
    }

    private inner class ItemColumns(c: Cursor) {
        val id = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
        val type = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)
        val mime = c.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
        val name = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
        val w = c.getColumnIndexOrThrow(MediaStore.MediaColumns.WIDTH)
        val h = c.getColumnIndexOrThrow(MediaStore.MediaColumns.HEIGHT)
        val orient = c.getColumnIndexOrThrow(MediaStore.MediaColumns.ORIENTATION)
        val taken = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_TAKEN)
        val added = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
        val modified = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
        val size = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
        val bid = c.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_ID)
        val bname = c.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
        val rel = c.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
        val dur = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DURATION)
        val fav = c.getColumnIndexOrThrow(MediaStore.MediaColumns.IS_FAVORITE)
        val trashed = c.getColumnIndexOrThrow(MediaStore.MediaColumns.IS_TRASHED)

        fun read(c: Cursor): MediaItem {
            val isVideo = c.getInt(type) == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
            val itemId = c.getLong(id)
            return MediaItem(
                id = itemId,
                uri = ContentUris.withAppendedId(if (isVideo) videosUri else imagesUri, itemId),
                kind = if (isVideo) MediaKind.VIDEO else MediaKind.IMAGE,
                mime = c.getString(mime) ?: "",
                displayName = c.getString(name) ?: "",
                width = c.getInt(w),
                height = c.getInt(h),
                orientation = c.getInt(orient),
                dateTakenMs = effectiveDate(c.getLong(taken), c.getLong(added)),
                dateModifiedSec = c.getLong(modified),
                sizeBytes = c.getLong(size),
                bucketId = c.getLong(bid),
                bucketName = c.getString(bname) ?: "",
                relativePath = c.getString(rel) ?: "",
                durationMs = c.getLong(dur),
                isFavorite = c.getInt(fav) == 1,
                isTrashed = c.getInt(trashed) == 1,
            )
        }
    }

    companion object {
        /** Ổn định: ngày chụp giảm dần rồi `_id` giảm dần. Mục thiếu `datetaken` xuống cuối (giới hạn đã ghi). */
        const val SORT_ORDER = "${MediaStore.MediaColumns.DATE_TAKEN} DESC, ${MediaStore.Files.FileColumns._ID} DESC"

        private val ITEM_PROJECTION = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.MEDIA_TYPE,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.WIDTH,
            MediaStore.MediaColumns.HEIGHT,
            MediaStore.MediaColumns.ORIENTATION,
            MediaStore.MediaColumns.DATE_TAKEN,
            MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.BUCKET_ID,
            MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
            MediaStore.MediaColumns.RELATIVE_PATH,
            MediaStore.MediaColumns.DURATION,
            MediaStore.MediaColumns.IS_FAVORITE,
            MediaStore.MediaColumns.IS_TRASHED,
        )

        private val INDEX_PROJECTION = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.MediaColumns.DATE_TAKEN,
            MediaStore.MediaColumns.DATE_ADDED,
        )

        private val BUCKET_PROJECTION = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.MediaColumns.BUCKET_ID,
            MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
        )

        /** Ngày hiệu lực: `datetaken` nếu có, ngược lại `date_added` (giây → ms). */
        fun effectiveDate(takenMs: Long, addedSec: Long): Long = if (takenMs > 0) takenMs else addedSec * 1000L
    }
}
