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
    const val NAME = "baseline"

    fun createImagePipeline(context: Context): ImagePipeline = BaselineImagePipeline(context)

    fun createLibrary(reader: MediaStoreReader, filter: MediaFilter, scope: CoroutineScope, changes: Flow<Unit>): MediaLibrary =
        BaselineMediaLibrary(reader, filter, scope, changes)
}
