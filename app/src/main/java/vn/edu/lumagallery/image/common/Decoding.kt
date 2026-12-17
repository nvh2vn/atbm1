package vn.edu.lumagallery.image.common

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.MediaMetadataRetriever
import android.os.CancellationSignal
import android.util.Size
import vn.edu.lumagallery.core.model.MediaRef
import java.io.IOException

/** Ảnh quá lớn để giải mã an toàn theo chính sách guard. */
class ImageTooLargeException(val estimatedBytes: Long) : IOException("Bitmap dự kiến $estimatedBytes byte vượt ngưỡng")

object Decoding {
    const val BYTES_PER_PIXEL = 4

    fun bitmapBytes(w: Int, h: Int): Long = w.toLong() * h * BYTES_PER_PIXEL

    /** Kích thước đích giữ tỉ lệ, vừa trong khung [boxW]×[boxH], không phóng to quá nguồn. */
    fun fitWithin(srcW: Int, srcH: Int, boxW: Int, boxH: Int): Size {
        if (srcW <= 0 || srcH <= 0) return Size(boxW.coerceAtLeast(1), boxH.coerceAtLeast(1))
        // So cạnh dài với cạnh dài, cạnh ngắn với cạnh ngắn: không phụ thuộc việc `info.size` đã xoay theo EXIF hay chưa.
        val srcLong = maxOf(srcW, srcH).toFloat()
        val srcShort = minOf(srcW, srcH).toFloat()
        val boxLong = maxOf(boxW, boxH).toFloat()
        val boxShort = minOf(boxW, boxH).toFloat()
        val scale = minOf(boxLong / srcLong, boxShort / srcShort, 1f)
        return Size((srcW * scale).toInt().coerceAtLeast(1), (srcH * scale).toInt().coerceAtLeast(1))
    }

    /**
     * Giải mã ảnh bằng [ImageDecoder] (tự áp dụng EXIF orientation), allocator phần mềm, ARGB_8888.
     * - [target] == null: giải mã đủ độ phân giải gốc (Baseline).
     * - [target] != null: giải mã thẳng ở kích thước đó, không qua bitmap trung gian lớn (Optimized, O1).
     * [maxBytes]: nếu bitmap kết quả vượt ngưỡng thì ném [ImageTooLargeException] ngay ở header, trước khi cấp phát.
     */
    fun decodeImage(resolver: ContentResolver, ref: MediaRef, target: Size?, maxBytes: Long = Long.MAX_VALUE): Bitmap {
        val source = ImageDecoder.createSource(resolver, ref.uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val w = info.size.width
            val h = info.size.height
            if (target == null) {
                val bytes = bitmapBytes(w, h)
                if (bytes > maxBytes) throw ImageTooLargeException(bytes)
            } else {
                val t = fitWithin(w, h, target.width, target.height)
                if (t.width < w || t.height < h) decoder.setTargetSize(t.width, t.height)
            }
        }
    }

    /** Khung hình video ở độ phân giải gốc (Baseline): `MediaMetadataRetriever`. */
    fun videoFrameFull(context: Context, ref: MediaRef): Bitmap? {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(context, ref.uri)
            return r.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } finally {
            r.release()
        }
    }

    /** Khung hình video đã thu nhỏ (Optimized): thumbnail của hệ thống theo kích thước đích. */
    fun videoThumbnail(resolver: ContentResolver, ref: MediaRef, target: Size, signal: CancellationSignal?): Bitmap =
        resolver.loadThumbnail(ref.uri, target, signal)
}
