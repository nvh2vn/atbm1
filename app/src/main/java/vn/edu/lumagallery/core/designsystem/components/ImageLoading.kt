package vn.edu.lumagallery.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import vn.edu.lumagallery.core.model.FailReason
import vn.edu.lumagallery.core.model.ImageLease
import vn.edu.lumagallery.core.model.ImageRequest
import vn.edu.lumagallery.core.model.ImageResult
import vn.edu.lumagallery.image.common.ImagePipeline

val LocalImagePipeline = compositionLocalOf<ImagePipeline> { error("ImagePipeline chưa được cung cấp") }

@Stable
sealed interface ImageLoad {
    data object Idle : ImageLoad
    data object Loading : ImageLoad
    data class Loaded(val bitmap: ImageBitmap, val fromCache: Boolean) : ImageLoad
    data class Failed(val reason: FailReason) : ImageLoad
}

private class LeaseHolder {
    private var lease: ImageLease? = null
    fun set(new: ImageLease?) {
        val old = lease
        lease = new
        old?.close()
    }
}

/**
 * Tải ảnh qua [ImagePipeline] cho vòng đời của composable. Hủy khi [request] đổi hoặc composable bị dispose,
 * và đóng lease khi không còn dùng. Khi request đổi, ảnh cũ được giữ tới khi ảnh mới sẵn sàng để không nhấp nháy.
 * [request] = null nghĩa là không tải (ví dụ đang hoãn khi cuộn nhanh hoặc chưa có metadata).
 */
@Composable
fun rememberPipelineImage(request: ImageRequest?): State<ImageLoad> {
    val pipeline = LocalImagePipeline.current
    val state = remember { mutableStateOf<ImageLoad>(ImageLoad.Idle) }
    val holder = remember { LeaseHolder() }
    DisposableEffect(Unit) { onDispose { holder.set(null) } }
    LaunchedEffect(request) {
        if (request == null) return@LaunchedEffect
        val cached = pipeline.peek(request)
        if (cached != null) {
            holder.set(cached)
            state.value = ImageLoad.Loaded(cached.bitmap.asImageBitmap(), fromCache = true)
            return@LaunchedEffect
        }
        if (state.value !is ImageLoad.Loaded) state.value = ImageLoad.Loading
        when (val r = pipeline.load(request)) {
            is ImageResult.Loaded -> {
                holder.set(r.lease)
                state.value = ImageLoad.Loaded(r.lease.bitmap.asImageBitmap(), r.fromCache)
            }
            is ImageResult.Failed -> {
                holder.set(null)
                state.value = ImageLoad.Failed(r.reason)
            }
        }
    }
    return state
}

/** Chỉ tra cứu bộ nhớ (không tải): dùng làm khung tạm cho trình xem. Trả về null nếu pipeline không có cache. */
@Composable
fun rememberPeekedImage(request: ImageRequest?): ImageBitmap? {
    val pipeline = LocalImagePipeline.current
    val holder = remember { LeaseHolder() }
    DisposableEffect(Unit) { onDispose { holder.set(null) } }
    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(request) {
        val lease = request?.let { pipeline.peek(it) }
        holder.set(lease)
        bitmap = lease?.bitmap?.asImageBitmap()
    }
    return bitmap
}
