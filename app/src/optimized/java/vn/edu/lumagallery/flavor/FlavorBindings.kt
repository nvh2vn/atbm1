package vn.edu.lumagallery.flavor

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import vn.edu.lumagallery.data.media.MediaFilter
import vn.edu.lumagallery.data.media.MediaLibrary
import vn.edu.lumagallery.data.media.MediaStoreReader
import vn.edu.lumagallery.image.common.ImagePipeline

/** Điểm duy nhất nơi flavor chọn cài đặt. Phần còn lại của app không biết flavor nào đang chạy. */
object FlavorBindings {
    const val NAME = "optimized"

    /** Cấu hình kỹ thuật. Mặc định bật tất cả; build `benchmark` có thể ghi đè trước khi tạo pipeline. */
    @Volatile var config: OptimizedConfig = OptimizedConfig.ALL

    /** Chỉ được gọi bởi build `benchmark` trước khi pipeline được tạo (xem MainActivity). */
    fun applyBenchmarkConfig(spec: String?) { config = OptimizedConfig.parse(spec) }

    fun describeConfig(): String = "$NAME:${config.describe()}"

    fun createImagePipeline(context: Context): ImagePipeline = OptimizedImagePipeline(context, config)

    fun createLibrary(reader: MediaStoreReader, filter: MediaFilter, scope: CoroutineScope, changes: Flow<Unit>): MediaLibrary =
        PagedMediaLibrary(reader, filter, scope, changes)
}
