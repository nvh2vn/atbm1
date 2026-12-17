package vn.edu.lumagallery.feature.viewer

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import vn.edu.lumagallery.core.designsystem.Luma
import vn.edu.lumagallery.core.designsystem.components.FadeInImage
import vn.edu.lumagallery.core.designsystem.components.ImageLoad
import vn.edu.lumagallery.core.designsystem.components.coverBox
import vn.edu.lumagallery.core.designsystem.components.rememberPipelineImage
import vn.edu.lumagallery.core.model.ImageRequest
import vn.edu.lumagallery.core.model.Purpose
import vn.edu.lumagallery.core.model.ref
import vn.edu.lumagallery.data.media.MediaLibrary
import androidx.compose.foundation.Image

private val SLOT_WIDTH = 38.dp
private val THUMB_HEIGHT = 48.dp

/**
 * Dải thumbnail ở đáy trình xem (I9). Đồng bộ hai chiều với pager:
 * kéo dải → [onScrub] (nhảy trang, chưa tải ảnh nét); dừng ≥ 120ms → [onScrubSettled].
 */
@Composable
internal fun Filmstrip(
    library: MediaLibrary,
    count: Int,
    currentPage: Int,
    onScrub: (page: Int) -> Unit,
    onScrubSettled: () -> Unit,
    onPick: (page: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = currentPage.coerceIn(0, (count - 1).coerceAtLeast(0)))
    val screenW = LocalConfiguration.current.screenWidthDp.dp
    val pad = (screenW - SLOT_WIDTH) / 2
    var programmatic by remember { mutableStateOf(false) }
    val onScrubS = rememberUpdatedState(onScrub)
    val onSettledS = rememberUpdatedState(onScrubSettled)
    val pageS = rememberUpdatedState(currentPage)

    // dải → pager (khi người dùng kéo)
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.isScrollInProgress }.collect { (idx, scrolling) ->
            if (programmatic) return@collect
            if (scrolling) {
                if (idx != pageS.value && idx in 0 until count) onScrubS.value(idx)
            }
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
            if (!scrolling && !programmatic) { delay(120); onSettledS.value() }
        }
    }
    // pager → dải
    LaunchedEffect(currentPage, count) {
        if (!listState.isScrollInProgress && listState.firstVisibleItemIndex != currentPage && currentPage in 0 until count) {
            programmatic = true
            try { listState.animateScrollToItem(currentPage) } finally { programmatic = false }
        }
    }

    val cellPx = with(LocalDensity.current) { THUMB_HEIGHT.roundToPx() }
    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth().height(THUMB_HEIGHT + 4.dp),
        contentPadding = PaddingValues(horizontal = pad),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        flingBehavior = rememberSnapFlingBehavior(listState),
    ) {
        items(count, key = { it }) { pos ->
            val item = library.peek(pos)
            val tick = library.loadTick.value
            val req = remember(item?.id, item?.version, cellPx, tick >= 0) {
                item?.let {
                    val (w, h) = coverBox(cellPx, it.aspectRatio)
                    ImageRequest(it.ref(), w, h, Purpose.STRIP)
                }
            }
            val load by rememberPipelineImage(req)
            val current = pos == currentPage
            Box(
                Modifier
                    .width(SLOT_WIDTH - 2.dp)
                    .height(THUMB_HEIGHT)
                    .padding(vertical = if (current) 0.dp else 2.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Luma.colors.surfaceContainer)
                    .then(if (current) Modifier.border(2.dp, androidx.compose.ui.graphics.Color.White, RoundedCornerShape(6.dp)) else Modifier)
                    .clickable { onPick(pos) },
            ) {
                (load as? ImageLoad.Loaded)?.let { FadeInImage(it, contentScale = ContentScale.Crop) }
            }
        }
    }
}
