package vn.edu.lumagallery.flavor

import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import vn.edu.lumagallery.core.model.FailReason
import vn.edu.lumagallery.core.model.ImageLease
import vn.edu.lumagallery.core.model.ImageRequest
import vn.edu.lumagallery.core.model.ImageResult
import vn.edu.lumagallery.core.model.PipelineStats
import vn.edu.lumagallery.core.model.ScrollHint
import vn.edu.lumagallery.core.model.TrimReason
import vn.edu.lumagallery.image.common.ByteBudget
import vn.edu.lumagallery.image.common.Decoding
import vn.edu.lumagallery.image.common.ImagePipeline
import vn.edu.lumagallery.image.common.ImageTooLargeException
import java.util.concurrent.atomic.AtomicLong

/**
 * Pipeline Baseline: cách làm cơ bản nhưng đúng và an toàn (docs: PLAN mục 6.1, DECISIONS D-006).
 *
 * - Giải mã ở **độ phân giải gốc** rồi để UI co khi vẽ. Không downsample.
 * - Không cache bitmap dùng chung, không cache đĩa, không gộp request, bỏ qua `ScrollHint`.
 * - Guard an toàn (không phải tối ưu): tối đa [MAX_CONCURRENT_DECODES] decode đồng thời; từ chối ảnh có bitmap
 *   dự kiến > [MAX_SINGLE_BITMAP_BYTES]; trần tổng byte bitmap đang được UI giữ = `largeMemoryClass`.
 * - Request bị hủy (ô rời màn hình) thì thôi chờ/giải mã; kết quả được trả lại cho UI qua [ImageLease],
 *   UI đóng lease khi ô bị dispose.
 */
class BaselineImagePipeline(private val context: Context) : ImagePipeline {
    private val resolver = context.contentResolver
    private val gate = Semaphore(MAX_CONCURRENT_DECODES)
    private val budget: ByteBudget

    private val decodes = AtomicLong()
    private val rejections = AtomicLong()

    init {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        budget = ByteBudget(am.largeMemoryClass.toLong() * 1024 * 1024)
    }

    override suspend fun load(request: ImageRequest): ImageResult {
        val ref = request.media
        val estimate = estimateBytes(request)
        budget.acquire(estimate)
        var handedOver = false
        try {
            val bitmap = gate.withPermit {
                withContext(Dispatchers.IO) {
                    if (ref.isVideo) {
                        Decoding.videoFrameFull(context, ref)
                    } else {
                        Decoding.decodeImage(resolver, ref, target = null, maxBytes = MAX_SINGLE_BITMAP_BYTES)
                    }
                }
            } ?: return ImageResult.Failed(FailReason.DECODE_ERROR)
            decodes.incrementAndGet()
            val held = bitmap.allocationByteCount.toLong()
            // Đổi phần ước lượng thành kích thước thật: giữ đúng số byte đã cấp phát.
            if (held != estimate) {
                if (held > estimate) budget.acquire(held - estimate) else budget.release(estimate - held)
            }
            handedOver = true
            return ImageResult.Loaded(ImageLease(bitmap) { budget.release(held) }, fromCache = false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: ImageTooLargeException) {
            rejections.incrementAndGet()
            return ImageResult.Failed(FailReason.TOO_LARGE)
        } catch (e: java.io.FileNotFoundException) {
            return ImageResult.Failed(FailReason.NOT_FOUND)
        } catch (e: Exception) {
            return ImageResult.Failed(FailReason.DECODE_ERROR)
        } finally {
            if (!handedOver) budget.release(estimate)
        }
    }

    private fun estimateBytes(request: ImageRequest): Long {
        val m = request.media
        if (m.width > 0 && m.height > 0) return Decoding.bitmapBytes(m.width, m.height).coerceAtMost(MAX_SINGLE_BITMAP_BYTES)
        return Decoding.bitmapBytes(4000, 3000)
    }

    override fun peek(request: ImageRequest): ImageLease? = null
    override fun onScrollHint(hint: ScrollHint) = Unit
    override fun trimMemory(reason: TrimReason) = Unit
    override suspend fun clearDiskCache() = Unit
    override fun diskCacheBytes(): Long = 0L
    override fun stats() = PipelineStats(decodes = decodes.get(), cacheHits = 0, guardRejections = rejections.get())

    companion object {
        const val MAX_CONCURRENT_DECODES = 4
        const val MAX_SINGLE_BITMAP_BYTES = 128L * 1024 * 1024
    }
}
