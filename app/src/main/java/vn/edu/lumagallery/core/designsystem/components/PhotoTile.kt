package vn.edu.lumagallery.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vn.edu.lumagallery.R
import vn.edu.lumagallery.core.designsystem.Luma
import vn.edu.lumagallery.core.designsystem.LumaIcons
import vn.edu.lumagallery.core.designsystem.LumaMotion
import vn.edu.lumagallery.core.designsystem.LumaType
import vn.edu.lumagallery.core.model.ImageRequest
import vn.edu.lumagallery.core.model.MediaItem
import vn.edu.lumagallery.core.model.Purpose
import vn.edu.lumagallery.core.model.ref
import vn.edu.lumagallery.core.util.Dates
import kotlin.math.ceil

/** Khung chứa đủ để ảnh phủ kín ô vuông [cellPx] (crop giữa) mà không bị mờ: cạnh ngắn của ảnh ≥ ô. */
fun coverBox(cellPx: Int, aspect: Float): Pair<Int, Int> =
    if (aspect >= 1f) ceil(cellPx * aspect).toInt() to cellPx else cellPx to ceil(cellPx / aspect).toInt()

/** Sổ đăng ký bounds các ô đang hiển thị, để hero transition biết ô nào ở đâu. */
class TileRegistry {
    /** Ô đang được trình xem "mượn" (ẩn đi trong lúc ảnh bay ra/vào). */
    var hiddenId by mutableStateOf<Long?>(null)

    private val map = HashMap<Long, LayoutCoordinates>()
    fun register(id: Long, coords: LayoutCoordinates) { map[id] = coords }
    fun unregister(id: Long, coords: LayoutCoordinates?) { if (map[id] === coords) map.remove(id) }
    fun boundsInWindow(id: Long): androidx.compose.ui.geometry.Rect? =
        map[id]?.takeIf { it.isAttached }?.boundsInWindow()
}

/**
 * Ô ảnh của lưới. Request ảnh phát ra từ đây là `GRID`, ưu tiên `VISIBLE`.
 * [loadEnabled] = false (đang hoãn) thì chỉ hiện nền placeholder.
 */
@Composable
fun PhotoTile(
    item: MediaItem?,
    cellPx: Int,
    columns: Int,
    selecting: Boolean,
    selected: Boolean,
    loadEnabled: Boolean,
    registry: TileRegistry?,
    onClick: (bitmap: ImageBitmap?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Luma.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val inset by animateFloatAsState(
        targetValue = when {
            selected -> LumaMotion.SELECT_INSET
            pressed -> LumaMotion.PRESS_SCALE
            else -> 1f
        },
        animationSpec = LumaMotion.springSnappy(),
        label = "tileScale",
    )
    val request = if (item != null && loadEnabled) {
        remember(item.id, item.version, cellPx) {
            val (w, h) = coverBox(cellPx, item.aspectRatio)
            ImageRequest(media = item.ref(), widthPx = w, heightPx = h, purpose = Purpose.GRID)
        }
    } else null
    val load by rememberPipelineImage(request)

    if (load is ImageLoad.Loaded) LaunchedEffect(Unit) { vn.edu.lumagallery.app.FullyDrawn.signal() }

    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    DisposableEffect(item?.id, coords) {
        val c = coords
        val id = item?.id
        if (registry != null && c != null && id != null) registry.register(id, c)
        onDispose { if (registry != null && id != null) registry.unregister(id, c) }
    }

    val description = when {
        item == null -> stringResource(R.string.a11y_loading_photo)
        item.isVideo -> stringResource(R.string.a11y_video, Dates.shortDate(item.localDate))
        else -> stringResource(R.string.a11y_photo, Dates.shortDate(item.localDate))
    }
    val hidden = registry != null && item != null && registry.hiddenId == item.id
    Box(
        modifier
            .alpha(if (hidden) 0f else 1f)
            .background(if (selected) colors.accent.copy(alpha = 0.18f) else colors.surfaceContainer)
            .onGloballyPositioned { coords = it }
            .semantics { contentDescription = description }
            .clickable(interactionSource = interaction, indication = null, enabled = item != null) {
                onClick((load as? ImageLoad.Loaded)?.bitmap)
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { scaleX = inset; scaleY = inset }
                .then(if (selected) Modifier.clip(RoundedCornerShape(6.dp)) else Modifier),
        ) {
            when (val l = load) {
                is ImageLoad.Loaded -> FadeInImage(l)
                is ImageLoad.Failed -> Icon(
                    LumaIcons.BrokenImage, contentDescription = null,
                    tint = colors.onBgMuted, modifier = Modifier.align(Alignment.Center).size(24.dp),
                )
                else -> Unit
            }
        }
        if (item != null) {
            if (item.isVideo && columns < 7) {
                Row(Modifier.align(Alignment.BottomEnd).padding(end = 5.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(LumaIcons.Play, null, tint = Color.White, modifier = Modifier.size(12.dp))
                    Text(Dates.duration(item.durationMs), style = LumaType.badge, color = Color.White)
                }
            }
            if (item.isFavorite && columns <= 3) {
                Icon(
                    LumaIcons.HeartFilled, null, tint = Color.White,
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 5.dp, bottom = 4.dp).size(14.dp),
                )
            }
        }
        if (selecting) {
            val s = if (columns >= 5) 16.dp else 22.dp
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(if (columns >= 5) 3.dp else 6.dp)
                    .size(s)
                    .clip(CircleShape)
                    .background(if (selected) colors.accent else Color.Transparent)
                    .then(if (selected) Modifier else Modifier.background(Color(0x55000000))),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Icon(LumaIcons.Check, null, tint = colors.onAccent, modifier = Modifier.size(s - 6.dp))
            }
        }
    }
}

@Composable
fun FadeInImage(load: ImageLoad.Loaded, modifier: Modifier = Modifier.fillMaxSize(), contentScale: ContentScale = ContentScale.Crop) {
    val alpha = remember(load.bitmap) { Animatable(if (load.fromCache) 1f else 0f) }
    LaunchedEffect(load.bitmap) {
        if (!load.fromCache) alpha.animateTo(1f, tween(LumaMotion.FADE_MS))
    }
    Image(
        bitmap = load.bitmap, contentDescription = null, contentScale = contentScale,
        modifier = modifier.alpha(alpha.value),
    )
}
