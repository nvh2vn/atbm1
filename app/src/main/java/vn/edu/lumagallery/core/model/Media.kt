package vn.edu.lumagallery.core.model

import android.net.Uri
import androidx.compose.runtime.Immutable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class MediaKind { IMAGE, VIDEO }

/** Một ảnh hoặc video trong MediaStore. Không chứa bitmap. */
@Immutable
data class MediaItem(
    val id: Long,
    val uri: Uri,
    val kind: MediaKind,
    val mime: String,
    val displayName: String,
    /** Kích thước thô trong MediaStore (chưa xoay theo [orientation]). */
    val width: Int,
    val height: Int,
    /** Độ xoay cần áp dụng khi hiển thị: 0, 90, 180, 270. */
    val orientation: Int,
    val dateTakenMs: Long,
    val dateModifiedSec: Long,
    val sizeBytes: Long,
    val bucketId: Long,
    val bucketName: String,
    val relativePath: String,
    val durationMs: Long,
    val isFavorite: Boolean,
    val isTrashed: Boolean,
) {
    val isVideo: Boolean get() = kind == MediaKind.VIDEO

    private val swapped: Boolean get() = orientation == 90 || orientation == 270

    /** Kích thước sau khi xoay, theo hướng người dùng nhìn thấy. */
    val displayWidth: Int get() = if (swapped) height else width
    val displayHeight: Int get() = if (swapped) width else height

    /** Tỉ lệ rộng/cao khi hiển thị; 1 nếu thiếu metadata. */
    val aspectRatio: Float
        get() = if (displayWidth > 0 && displayHeight > 0) displayWidth.toFloat() / displayHeight else 1f

    val megapixels: Float get() = width.toLong().times(height).toFloat() / 1_000_000f

    /** Mốc phiên bản dùng trong khóa cache: đổi khi file bị sửa. */
    val version: Long get() = dateModifiedSec

    val localDate: LocalDate
        get() = Instant.ofEpochMilli(dateTakenMs).atZone(ZoneId.systemDefault()).toLocalDate()
}

/** Album ảo do người dùng tạo (lưu bằng Room). Không nhân bản file. */
@Immutable
data class VirtualAlbum(val id: Long, val name: String, val count: Int, val coverId: Long?)

/** Thư mục (bucket) trên thiết bị. */
@Immutable
data class DeviceBucket(val bucketId: Long, val name: String, val count: Int, val coverId: Long?)
