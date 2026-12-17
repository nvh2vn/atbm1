package vn.edu.lumagallery.image.common

import vn.edu.lumagallery.core.model.ImageLease
import vn.edu.lumagallery.core.model.ImageRequest
import vn.edu.lumagallery.core.model.ImageResult
import vn.edu.lumagallery.core.model.PipelineStats
import vn.edu.lumagallery.core.model.ScrollHint
import vn.edu.lumagallery.core.model.TrimReason

/**
 * Hợp đồng chung giữa UI và pipeline ảnh. UI chỉ biết giao diện này; flavor quyết định cách cài đặt.
 * `load` phải tôn trọng hủy coroutine (không nuốt CancellationException).
 */
interface ImagePipeline {
    suspend fun load(request: ImageRequest): ImageResult

    /** Tra cứu đồng bộ trong bộ nhớ (nếu có). Baseline luôn trả null. */
    fun peek(request: ImageRequest): ImageLease?

    fun onScrollHint(hint: ScrollHint)
    fun trimMemory(reason: TrimReason)
    suspend fun clearDiskCache()
    fun diskCacheBytes(): Long
    fun stats(): PipelineStats
}
