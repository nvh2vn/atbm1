package vn.edu.lumagallery.feature.viewer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import vn.edu.lumagallery.core.designsystem.LumaIcons
import vn.edu.lumagallery.core.designsystem.LumaMotion
import vn.edu.lumagallery.core.designsystem.LumaType
import vn.edu.lumagallery.core.designsystem.components.ImageLoad
import vn.edu.lumagallery.core.designsystem.components.rememberPeekedImage
import vn.edu.lumagallery.core.designsystem.components.rememberPipelineImage
import vn.edu.lumagallery.core.model.ImageRequest
import vn.edu.lumagallery.core.model.MediaItem
import vn.edu.lumagallery.core.model.Priority
import vn.edu.lumagallery.core.model.Purpose
import vn.edu.lumagallery.core.model.ref
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Callback cử chỉ của một trang trình xem. Tọa độ/offset tính bằng pixel. */
internal class PageCallbacks(
    val onTap: () -> Unit,
    val onDismissDrag: (total: Offset) -> Unit,
    val onDismissEnd: (total: Offset, velocityY: Float) -> Unit,
    val onSwipeUp: () -> Unit,
)

/**
 * Một trang trong trình xem: ảnh vừa khung, chụm/chạm hai lần/pan, vuốt xuống để đóng ở mức 1×, vuốt lên mở thông tin.
 * Khung đầu luôn là ảnh đã có sẵn (bitmap của ô cho trang đầu, hoặc cache nếu pipeline có), không để ô trống.
 */
@Composable
internal fun ViewerPage(
    item: MediaItem?,
    isCurrent: Boolean,
    heroBitmap: ImageBitmap?,
    deferFull: Boolean,
    playing: Boolean,
    onPlay: () -> Unit,
    callbacks: PageCallbacks,
    onShown: (ImageBitmap?) -> Unit,
    content: @Composable (MediaItem) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cw = constraints.maxWidth.toFloat()
        val ch = constraints.maxHeight.toFloat()
        if (item == null) return@BoxWithConstraints

        val scope = rememberCoroutineScope()
        var scale by remember(item.id) { mutableFloatStateOf(1f) }
        var offset by remember(item.id) { mutableStateOf(Offset.Zero) }
        val fit = remember(item.id, cw, ch) { fitRect(item.aspectRatio, cw, ch) }
        val maxScale = remember(item.id, cw) { max(4f, item.displayWidth / max(1f, fit.width)).coerceAtMost(12f) }
        val density = LocalDensity.current
        val slop = LocalViewConfiguration.current.touchSlop

        LaunchedEffect(isCurrent) { if (!isCurrent) { scale = 1f; offset = Offset.Zero } }

        // ---- tải ảnh: khung tạm (cache/hero) rồi ảnh vừa màn hình; khi zoom sâu thì xin kích thước lớn hơn ----
        val deepZoom = scale > 1.4f
        val previewReq = remember(item.id, item.version) {
            ImageRequest(item.ref(), PREVIEW_BOX, PREVIEW_BOX, Purpose.VIEWER_PREVIEW, Priority.VISIBLE)
        }
        val fullReq = remember(item.id, item.version, cw, ch, deepZoom, isCurrent, deferFull) {
            if (deferFull) null else {
                val w: Int
                val h: Int
                if (deepZoom) {
                    val longSide = min(max(item.displayWidth, item.displayHeight), MAX_ZOOM_LONG_SIDE)
                    val ar = item.aspectRatio
                    if (ar >= 1f) { w = longSide; h = (longSide / ar).toInt() } else { h = longSide; w = (longSide * ar).toInt() }
                } else { w = cw.toInt(); h = ch.toInt() }
                ImageRequest(item.ref(), max(1, w), max(1, h), Purpose.VIEWER_FULL, if (isCurrent) Priority.VISIBLE else Priority.VIEWER_NEIGHBOR)
            }
        }
        val peeked = rememberPeekedImage(previewReq)
        val full by rememberPipelineImage(fullReq)
        val fullBitmap = (full as? ImageLoad.Loaded)?.bitmap
        val shown = fullBitmap ?: peeked ?: heroBitmap
        LaunchedEffect(shown, isCurrent) { if (isCurrent) onShown(shown) }

        fun clampOffset(s: Float, o: Offset): Offset {
            val mx = max(0f, (fit.width * s - cw) / 2f)
            val my = max(0f, (fit.height * s - ch) / 2f)
            return Offset(o.x.coerceIn(-mx, mx), o.y.coerceIn(-my, my))
        }

        fun animateTo(targetScale: Float, targetOffset: Offset) {
            val s0 = scale; val o0 = offset
            scope.launch {
                androidx.compose.animation.core.animate(0f, 1f, animationSpec = tween(250, easing = FastOutSlowInEasing)) { f, _ ->
                    scale = s0 + (targetScale - s0) * f
                    offset = Offset(o0.x + (targetOffset.x - o0.x) * f, o0.y + (targetOffset.y - o0.y) * f)
                }
            }
        }

        val cb = rememberUpdatedState(callbacks)

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(item.id) {
                    detectTapGestures(
                        onTap = { cb.value.onTap() },
                        onDoubleTap = { p ->
                            if (item.isVideo) return@detectTapGestures
                            if (scale > 1.01f) animateTo(1f, Offset.Zero)
                            else {
                                val ts = min(2.5f, maxScale)
                                val c = Offset(p.x - cw / 2f, p.y - ch / 2f)
                                animateTo(ts, clampOffset(ts, (offset - c) * (ts / scale) + c))
                            }
                        },
                    )
                }
                .pointerInput(item.id, cw, ch) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        val tracker = VelocityTracker()
                        var total = Offset.Zero
                        var mode = Mode.UNDECIDED
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val pressed = event.changes.count { it.pressed }
                            if (pressed >= 2) {
                                mode = Mode.PINCH
                                val z = event.calculateZoom()
                                val pan = event.calculatePan()
                                val c = event.calculateCentroid() - Offset(cw / 2f, ch / 2f)
                                if (z != 1f || pan != Offset.Zero) {
                                    val ns = (scale * z).coerceIn(0.85f, maxScale * 1.15f)
                                    offset = clampOffset(max(ns, 1f), (offset - c) * (ns / scale) + c + pan)
                                    scale = ns
                                    event.changes.forEach { it.consume() }
                                }
                            } else if (pressed == 1 && mode != Mode.PINCH && mode != Mode.PASS) {
                                val ch1 = event.changes.first { it.pressed }
                                val delta = ch1.positionChange()
                                total += delta
                                tracker.addPosition(ch1.uptimeMillis, ch1.position)
                                if (mode == Mode.UNDECIDED && total.getDistance() > slop) {
                                    mode = when {
                                        scale > 1.01f -> Mode.PAN
                                        abs(total.y) > abs(total.x) * 1.2f -> if (total.y > 0) Mode.DISMISS else Mode.UP
                                        else -> Mode.PASS
                                    }
                                }
                                when (mode) {
                                    Mode.PAN -> {
                                        val next = clampOffset(scale, offset + delta)
                                        if (next != offset) { offset = next; ch1.consume() }
                                    }
                                    Mode.DISMISS -> { cb.value.onDismissDrag(total); ch1.consume() }
                                    Mode.UP -> ch1.consume()
                                    else -> Unit
                                }
                            }
                        } while (event.changes.any { it.pressed })
                        when (mode) {
                            Mode.PINCH -> {
                                val ts = scale.coerceIn(1f, maxScale)
                                animateTo(ts, if (ts <= 1f) Offset.Zero else clampOffset(ts, offset))
                            }
                            Mode.DISMISS -> cb.value.onDismissEnd(total, tracker.calculateVelocity().y)
                            Mode.UP -> if (total.y < -with(density) { 48.dp.toPx() }) cb.value.onSwipeUp()
                            else -> Unit
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val s = shown
            if (s != null) {
                Image(
                    bitmap = s, contentDescription = item.displayName, contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale; scaleY = scale
                            translationX = offset.x; translationY = offset.y
                        },
                )
            } else if (full is ImageLoad.Failed) {
                Column(Modifier.semantics { contentDescription = "Không mở được ảnh này" }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(LumaIcons.BrokenImage, null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                    Text("Không mở được ảnh này", style = LumaType.body, color = Color.Gray, textAlign = TextAlign.Center)
                    Text(item.displayName, style = LumaType.caption, color = Color.Gray, textAlign = TextAlign.Center)
                }
            }
            if (item.isVideo) {
                if (playing && isCurrent) {
                    InlineVideoPlayer(item.uri, Modifier.fillMaxSize())
                } else {
                    Box(
                        Modifier.size(64.dp).clip(CircleShape).background(Color(0x73000000)).clickable(onClick = onPlay),
                        contentAlignment = Alignment.Center,
                    ) { Icon(LumaIcons.Play, "Phát video", tint = Color.White, modifier = Modifier.size(30.dp)) }
                }
            }
            content(item)
        }
    }
}

private enum class Mode { UNDECIDED, PINCH, PAN, DISMISS, UP, PASS }

/** Khung tạm lấy từ cache lưới (nếu pipeline có). Kích thước chỉ là gợi ý để tra cứu. */
private const val PREVIEW_BOX = 256

/** Giới hạn cạnh dài khi zoom sâu mà chưa dùng tile (O7 là P2). */
private const val MAX_ZOOM_LONG_SIDE = 4096
