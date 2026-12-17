package vn.edu.lumagallery.feature.viewer

import android.content.Context
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.edu.lumagallery.app.MediaPermissions
import vn.edu.lumagallery.core.model.MediaItem
import vn.edu.lumagallery.core.util.Dates
import vn.edu.lumagallery.data.local.AlbumRepository
import java.util.Locale

/** Đọc chi tiết khi mở bảng thông tin. EXIF chỉ đọc lúc cần, không đọc trước. Không ghi vị trí vào log. */
class MediaDetailsLoader(private val context: Context, private val albums: AlbumRepository) {

    suspend fun load(item: MediaItem): MediaDetails = withContext(Dispatchers.IO) {
        var camera: String? = null
        var exposure: String? = null
        var location: String? = null
        if (!item.isVideo) {
            runCatching {
                val uri = if (MediaPermissions.canReadLocation(context)) MediaStore.setRequireOriginal(item.uri) else item.uri
                context.contentResolver.openInputStream(uri)?.use { s ->
                    val exif = ExifInterface(s)
                    val make = exif.getAttribute(ExifInterface.TAG_MAKE)
                    val model = exif.getAttribute(ExifInterface.TAG_MODEL)
                    camera = listOfNotNull(make, model).joinToString(" ").ifBlank { null }
                    val f = exif.getAttributeDouble(ExifInterface.TAG_F_NUMBER, 0.0)
                    val t = exif.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME, 0.0)
                    val iso = exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)
                    val focal = exif.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, 0.0)
                    exposure = buildList {
                        if (f > 0) add("f/%.1f".format(Locale.US, f))
                        if (t > 0) add(if (t < 1) "1/${Math.round(1 / t)}s" else "%.1fs".format(Locale.US, t))
                        if (iso != null) add("ISO $iso")
                        if (focal > 0) add("%.0f mm".format(Locale.US, focal))
                    }.joinToString(" · ").ifBlank { null }
                    val ll = exif.latLong
                    if (ll != null && MediaPermissions.canReadLocation(context)) location = "%.5f, %.5f".format(Locale.US, ll[0], ll[1])
                }
            }
        }
        val d = item.localDate
        MediaDetails(
            fileName = item.displayName,
            dateText = "${Dates.dayName(d)}, ${Dates.shortDate(d)}",
            timeText = Dates.time(item.dateTakenMs),
            sizeText = formatSize(item.sizeBytes),
            resolutionText = "${item.displayWidth} × ${item.displayHeight}" + if (!item.isVideo && item.megapixels >= 0.1f) " · %.1f MP".format(Locale.US, item.megapixels) else "",
            folder = item.bucketName.ifBlank { item.relativePath },
            mime = item.mime,
            camera = camera,
            exposure = exposure,
            location = location,
            albums = runCatching { albums.albumsOf(item.id).map { it.name } }.getOrDefault(emptyList()),
        )
    }

    companion object {
        /** Đơn vị thập phân (MB = 10^6) như hệ thống hiển thị. */
        fun formatSize(bytes: Long): String = when {
            bytes >= 1_000_000_000 -> "%.1f GB".format(Locale.US, bytes / 1e9)
            bytes >= 1_000_000 -> "%.1f MB".format(Locale.US, bytes / 1e6)
            bytes >= 1_000 -> "%.0f KB".format(Locale.US, bytes / 1e3)
            else -> "$bytes B"
        }
    }
}
