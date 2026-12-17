package vn.edu.lumagallery.app

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.merge
import vn.edu.lumagallery.data.local.AlbumDatabase
import vn.edu.lumagallery.data.local.AlbumRepository
import vn.edu.lumagallery.data.local.SettingsStore
import vn.edu.lumagallery.data.media.MediaChangeObserver
import vn.edu.lumagallery.data.media.MediaFilter
import vn.edu.lumagallery.data.media.MediaLibrary
import vn.edu.lumagallery.data.media.MediaStoreReader
import vn.edu.lumagallery.flavor.FlavorBindings
import vn.edu.lumagallery.image.common.ImagePipeline

/** DI thủ công: một pipeline ảnh duy nhất cho cả tiến trình. */
class AppContainer(app: Application) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val reader = MediaStoreReader(app.contentResolver)
    /** Tạo lười để build benchmark kịp áp cấu hình kỹ thuật từ intent trước khi pipeline xuất hiện. */
    val pipeline: ImagePipeline by lazy { FlavorBindings.createImagePipeline(app) }
    val settings = SettingsStore(app)
    val albums = AlbumRepository(AlbumDatabase.create(app).dao())

    private val observer = MediaChangeObserver(app.contentResolver)
    private val manualRefresh = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val changes: Flow<Unit> = merge(observer.changes, manualRefresh)

    /** Tăng mỗi lần MediaStore đổi hoặc làm mới thủ công; dùng cho các màn tổng hợp (Bộ sưu tập). */
    val revision = MutableStateFlow(0)

    init {
        scope.launch { changes.collect { revision.update { it + 1 } } }
    }

    /** Làm mới thủ công, ví dụ sau khi quyền thay đổi hoặc sau khi xóa/khôi phục. */
    fun refreshMedia() { manualRefresh.tryEmit(Unit) }

    /** Tạo thư viện cho một bộ lọc. Người gọi phải [MediaLibrary.close] khi xong. */
    fun library(filter: MediaFilter): MediaLibrary {
        val child = CoroutineScope(SupervisorJob(scope.coroutineContext[kotlinx.coroutines.Job]) + Dispatchers.Default)
        return TrackedLibrary(FlavorBindings.createLibrary(reader, filter, child, changes), child)
    }

    private class TrackedLibrary(private val inner: MediaLibrary, private val scope: CoroutineScope) : MediaLibrary by inner {
        override fun close() {
            scope.cancel()
            inner.close()
        }
    }
}
