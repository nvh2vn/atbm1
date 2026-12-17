package vn.edu.lumagallery.flavor

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.os.CancellationSignal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.edu.lumagallery.core.model.FailReason
import vn.edu.lumagallery.core.model.ImageLease
import vn.edu.lumagallery.core.model.ImageRequest
import vn.edu.lumagallery.core.model.ImageResult
import vn.edu.lumagallery.core.model.PipelineStats
import vn.edu.lumagallery.core.model.Priority
import vn.edu.lumagallery.core.model.Purpose
import vn.edu.lumagallery.core.model.ScrollHint
import vn.edu.lumagallery.core.model.TrimReason
import vn.edu.lumagallery.image.common.Decoding
import vn.edu.lumagallery.image.common.ImagePipeline
import java.io.File
import java.util.concurrent.atomic.AtomicLong

/**
 * Pipeline Optimized, mỗi kỹ thuật tương ứng một mục trong PLAN mục 6:
 * - O1 giải mã đúng kích thước đích theo bucket (không qua bitmap gốc lớn);
 * - O2 LRU theo byte + single-flight (gộp request cùng khóa, hủy khi không còn ai chờ);
 * - O3 cache thumbnail trên đĩa (có trần, ghi nguyên tử);
 * - O5 hàng đợi ưu tiên với 2 worker, hoãn thumbnail khi cuộn nhanh/kéo scrubber;
 * - O6 co cache theo `onTrimMemory`, trần theo RAM thiết bị.
 * Bật/tắt từng kỹ thuật bằng [OptimizedConfig] (chỉ build `benchmark` đọc cờ từ intent; release dùng toàn bộ).
 */
class OptimizedImagePipeline(private val context: Context, private val config: OptimizedConfig = OptimizedConfig.ALL) : ImagePipeline {
    private val resolver = context.contentResolver
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val gate = PriorityGate(config.workers)
    private val memory = BitmapLruCache(memoryBudget())
    private val disk = DiskThumbCache(File(context.cacheDir, "thumbs"), config.diskBytes)

    private class Flight(val deferred: Deferred<Bitmap?>) { var refs = 0 }
    private val lock = Any()
    private val inFlight = HashMap<ImageKey, Flight>()

    private val busy = MutableStateFlow(false)
    private val decodes = AtomicLong()
    private val hits = AtomicLong()

    private fun memoryBudget(): Long {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val dm = context.resources.displayMetrics
        val screenBytes = dm.widthPixels.toLong() * dm.heightPixels * Decoding.BYTES_PER_PIXEL
        var b = minOf(2 * screenBytes, (am.memoryClass.toLong() * 1024 * 1024 * 0.15).toLong())
        if (am.isLowRamDevice) b /= 2
        return b.coerceAtLeast(8L * 1024 * 1024)
    }

    override fun peek(request: ImageRequest): ImageLease? {
        if (!config.memoryCache) return null
        val bmp = if (request.purpose == Purpose.VIEWER_PREVIEW) memory.anyFor(request.media.id, request.media.version)
        else memory.get(ImageKeys.keyOf(request))
        if (bmp != null) hits.incrementAndGet()
        return bmp?.let { ImageLease(it) }
    }

    override suspend fun load(request: ImageRequest): ImageResult {
        val key = ImageKeys.keyOf(request)
        if (config.memoryCache) {
            memory.get(key)?.let { hits.incrementAndGet(); return ImageResult.Loaded(ImageLease(it), fromCache = true) }
        }
        // O5: thumbnail của ô mới xuất hiện chờ tới khi hết cuộn nhanh/kéo (và ổn định 120ms).
        if (config.scheduling && request.purpose.isThumbnail() && busy.value) awaitIdle()

        val flight: Flight = if (config.singleFlight) {
            synchronized(lock) {
                inFlight.getOrPut(key) { Flight(scope.async(start = CoroutineStart.LAZY) { produce(request, key) }) }.also { it.refs++ }
            }
        } else Flight(scope.async(start = CoroutineStart.LAZY) { produce(request, key) }).also { it.refs = 1 }
        flight.deferred.start()
        try {
            val bmp = flight.deferred.await()
            return if (bmp != null) ImageResult.Loaded(ImageLease(bmp), fromCache = false) else ImageResult.Failed(FailReason.DECODE_ERROR)
        } finally {
            synchronized(lock) {
                flight.refs--
                if (flight.refs == 0) {
                    if (!flight.deferred.isCompleted) flight.deferred.cancel() // không còn ai chờ: hủy
                    if (inFlight[key] === flight) inFlight.remove(key)
                }
            }
        }
    }

    private suspend fun awaitIdle() {
        while (busy.value) {
            busy.first { !it }
            delay(IDLE_SETTLE_MS)
        }
    }

    private suspend fun produce(request: ImageRequest, key: ImageKey): Bitmap? {
        val cacheable = config.diskCache && ImageKeys.diskCacheable(request.purpose, key)
        if (cacheable) {
            val d = withContext(Dispatchers.IO) { disk.read(key) }
            if (d != null) {
                hits.incrementAndGet()
                if (config.memoryCache) memory.put(key, d)
                return d
            }
        }
        gate.acquire(request.priority.rank())
        val bmp = try {
            withContext(Dispatchers.IO) { decode(request, key) }
        } finally {
            gate.release()
        }
        if (bmp != null) {
            decodes.incrementAndGet()
            if (config.memoryCache) memory.put(key, bmp)
            if (cacheable) scope.launch(Dispatchers.IO) { disk.write(key, bmp) }
        }
        return bmp
    }

    private suspend fun decode(request: ImageRequest, key: ImageKey): Bitmap? {
        val ref = request.media
        return try {
            if (!config.targetSizeDecode) {
                // Khi tắt O1 (chỉ dùng cho ablation): giải mã gốc như Baseline.
                return if (ref.isVideo) Decoding.videoFrameFull(context, ref) else Decoding.decodeImage(resolver, ref, null)
            }
            val (bw, bh) = ImageKeys.decodeBox(request.widthPx, request.heightPx, key.bucket)
            val box = android.util.Size(bw, bh)
            if (ref.isVideo) {
                val signal = CancellationSignal()
                val h = currentCoroutineContext().job.invokeOnCompletion { if (it is CancellationException) signal.cancel() }
                try { Decoding.videoThumbnail(resolver, ref, box, signal) } finally { h.dispose() }
            } else {
                Decoding.decodeImage(resolver, ref, box)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    override fun onScrollHint(hint: ScrollHint) { busy.value = config.scheduling && hint.busy }

    override fun trimMemory(reason: TrimReason) {
        if (!config.adaptiveTrim) return
        when (reason) {
            TrimReason.UI_HIDDEN -> memory.trimTo(memory.maxBytes() / 2)
            TrimReason.MODERATE -> memory.trimTo(memory.maxBytes() / 4)
            TrimReason.CRITICAL -> memory.clear()
        }
    }

    override suspend fun clearDiskCache() {
        withContext(Dispatchers.IO) { disk.clear() }
        memory.clear()
    }

    override fun diskCacheBytes(): Long = disk.sizeBytes()
    override fun stats() = PipelineStats(decodes = decodes.get(), cacheHits = hits.get(), guardRejections = 0)

    private fun Priority.rank() = when (this) { Priority.VISIBLE -> 0; Priority.VIEWER_NEIGHBOR -> 1; Priority.PREFETCH -> 2 }
    private fun Purpose.isThumbnail() = this == Purpose.GRID || this == Purpose.STRIP || this == Purpose.COVER

    private companion object {
        const val IDLE_SETTLE_MS = 120L
    }
}
