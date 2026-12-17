package vn.edu.lumagallery.feature.library

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import vn.edu.lumagallery.core.designsystem.Luma
import vn.edu.lumagallery.core.designsystem.LumaMotion
import vn.edu.lumagallery.core.designsystem.LumaType
import vn.edu.lumagallery.core.designsystem.components.LocalImagePipeline
import vn.edu.lumagallery.core.designsystem.components.PhotoTile
import vn.edu.lumagallery.core.designsystem.components.TileRegistry
import vn.edu.lumagallery.core.designsystem.components.TimelineScrubber
import vn.edu.lumagallery.core.model.ScrollHint
import vn.edu.lumagallery.data.media.MediaLibrary
import kotlin.math.abs
import kotlin.math.roundToInt

/** Cho màn hình bên ngoài yêu cầu lưới cuộn tới một vị trí (hero thu về ô cần ô đó hiện ra). */
class GridController {
    var reveal: suspend (position: Int) -> Unit = {}
}

/**
 * Lưới ảnh theo nhóm ngày/tháng dùng chung cho Ảnh, Album, Tìm kiếm.
 * Gồm: header nhóm, chụm đổi mật độ (I1), kéo chọn dãy + tự cuộn (I10), scrubber (I3), gợi ý cuộn cho pipeline (I2).
 * UI này là mã chung của hai flavor.
 */
@Composable
fun MediaGrid(
    library: MediaLibrary,
    columns: Int,
    selection: SelectionState,
    registry: TileRegistry,
    gridState: LazyGridState,
    contentPadding: PaddingValues,
    onColumnsStep: (delta: Int, anchorPosition: Int) -> Unit,
    onOpen: (position: Int, bitmap: ImageBitmap?) -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    emptyContent: @Composable () -> Unit = {},
    showScrubber: Boolean = true,
    /** Cho Album/Tìm kiếm: tiêu đề nhóm cuộn theo lưới nhưng không có scrubber khi ít ảnh. */
    controller: GridController? = null,
) {
    val state by library.state.collectAsState()
    val groupBy = if (columns <= 3) GroupBy.DAY else GroupBy.MONTH
    val model = remember(state.index, groupBy) { GridModel.build(state.index, groupBy) }
    val leadingCount = if (leading != null) 1 else 0
    val spacing: Dp = if (columns <= 3) 2.dp else 1.dp
    val density = LocalDensity.current
    val pipeline = LocalImagePipeline.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    // Cho chế độ chọn biết tập id hiện tại.
    selection.universe = { state.index.ids }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }
        val spacingPx = with(density) { spacing.toPx() }
        val cellPx = ((widthPx - spacingPx * (columns - 1)) / columns).roundToInt().coerceAtLeast(1)

        // ---- neo vị trí khi đổi số cột ----
        var anchor by remember { mutableStateOf<Int?>(null) }
        LaunchedEffect(columns, model) {
            val a = anchor ?: return@LaunchedEffect
            anchor = null
            if (model.entryCount > 0 && a in 0 until state.index.size) {
                val entry = model.entryIndexOfPosition(a) + leadingCount
                gridState.scrollToItem(entry, -(gridState.layoutInfo.viewportSize.height / 2 - cellPx / 2))
            }
        }

        // ---- cho phép màn ngoài yêu cầu hiện một vị trí ----
        val modelState = rememberUpdatedState(model)
        SideEffect {
            controller?.reveal = { pos ->
                val m = modelState.value
                if (pos in 0 until state.index.size && m.entryCount > 0) {
                    val entry = m.entryIndexOfPosition(pos) + leadingCount
                    val visible = gridState.layoutInfo.visibleItemsInfo.any { it.index == entry }
                    if (!visible) gridState.scrollToItem(entry, -(gridState.layoutInfo.viewportSize.height / 2 - cellPx / 2))
                }
            }
        }

        // ---- ensure metadata cho vùng đang hiển thị (+ đệm) ----
        LaunchedEffect(gridState, model) {
            snapshotFlow {
                val v = gridState.layoutInfo.visibleItemsInfo
                if (v.isEmpty()) IntRange.EMPTY
                else {
                    var lo = Int.MAX_VALUE; var hi = -1
                    for (it in v) {
                        val e = it.index - leadingCount
                        if (e in 0 until model.entryCount) {
                            val p = model.entries[e]
                            if (p >= 0) { if (p < lo) lo = p; if (p > hi) hi = p }
                        }
                    }
                    if (hi < 0) IntRange.EMPTY else lo..hi
                }
            }.collect { r -> if (!r.isEmpty()) library.ensure((r.first - columns * 4).coerceAtLeast(0)..(r.last + columns * 4)) }
        }

        // ---- gợi ý cuộn cho pipeline ----
        var scrubbing by remember { mutableStateOf(false) }
        val scrubbingState = rememberUpdatedState(scrubbing)
        LaunchedEffect(gridState, columns, cellPx) {
            var lastKey = 0L
            var lastT = System.nanoTime()
            var smooth = 0f
            var lastFast = false
            var lastScrub = false
            snapshotFlow { Triple(gridState.firstVisibleItemIndex, gridState.firstVisibleItemScrollOffset, gridState.isScrollInProgress) }
                .collect { (idx, off, inProgress) ->
                    val now = System.nanoTime()
                    val rowH = (cellPx + spacingPx).coerceAtLeast(1f)
                    val key = (idx / columns.toLong()) * rowH.toLong() + off
                    val dt = (now - lastT).coerceAtLeast(1) / 1e9f
                    val v = abs(key - lastKey) / dt
                    smooth = if (inProgress) smooth * 0.6f + v * 0.4f else 0f
                    lastKey = key; lastT = now
                    val fast = inProgress && smooth > LumaMotion.FAST_SCROLL_PX_PER_SEC
                    val scrub = scrubbingState.value
                    if (fast != lastFast || scrub != lastScrub) {
                        lastFast = fast; lastScrub = scrub
                        pipeline.onScrollHint(ScrollHint(fastScrolling = fast, scrubbing = scrub))
                    }
                }
        }
        LaunchedEffect(scrubbing) { pipeline.onScrollHint(ScrollHint(fastScrolling = false, scrubbing = scrubbing)) }

        // ---- chụm ----
        val pinchScale = remember { Animatable(1f) }
        var pinchOrigin by remember { mutableStateOf(TransformOrigin.Center) }
        val onStep = rememberUpdatedState { delta: Int, center: Offset ->
            val anchorPos = positionAt(gridState, model, leadingCount, center) ?: nearestVisiblePosition(gridState, model, leadingCount)
            if (anchorPos != null) anchor = anchorPos
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onColumnsStep(delta, anchorPos ?: -1)
        }

        // ---- kéo chọn ----
        var dragging by remember { mutableStateOf(false) }
        var dragPointer by remember { mutableStateOf(Offset.Zero) }
        var dragStart by remember { mutableStateOf(-1) }
        var dragBase by remember { mutableStateOf<Set<Long>>(emptySet()) }
        var dragRemove by remember { mutableStateOf(false) }
        var dragCurrent by remember { mutableStateOf(-1) }

        fun applyRange(to: Int) {
            if (dragStart < 0 || to < 0) return
            val a = minOf(dragStart, to); val b = maxOf(dragStart, to)
            val ids = state.index.ids
            val range = HashSet<Long>(b - a + 1)
            for (i in a..b) range.add(ids[i])
            selection.set(if (dragRemove) dragBase - range else dragBase + range)
        }
        LaunchedEffect(dragging) {
            if (!dragging) return@LaunchedEffect
            val edge = with(density) { 64.dp.toPx() }
            val maxSpeed = with(density) { 1600.dp.toPx() } / 60f
            while (dragging) {
                val h = gridState.layoutInfo.viewportSize.height.toFloat()
                val y = dragPointer.y
                val top = with(density) { contentPadding.calculateTopPadding().toPx() }
                val v = when {
                    y < top + edge -> -((top + edge - y) / edge).coerceIn(0f, 1f) * maxSpeed
                    y > h - edge -> ((y - (h - edge)) / edge).coerceIn(0f, 1f) * maxSpeed
                    else -> 0f
                }
                if (v != 0f) {
                    gridState.scrollBy(v)
                    val p = positionAt(gridState, model, leadingCount, dragPointer)
                    if (p != null && p != dragCurrent) { dragCurrent = p; applyRange(p) }
                }
                androidx.compose.runtime.withFrameNanos { }
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var zoom = 1f
                        var pinching = false
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.count { it.pressed } >= 2 && !selection.selecting) {
                                pinching = true
                                val c = event.calculateCentroid()
                                zoom *= event.calculateZoom()
                                pinchOrigin = TransformOrigin(
                                    (c.x / size.width).coerceIn(0f, 1f), (c.y / size.height).coerceIn(0f, 1f),
                                )
                                scope.launch { pinchScale.snapTo(zoom.coerceIn(0.6f, 1.6f)) }
                                if (zoom < 0.8f) { onStep.value(+1, c); zoom = 1f }
                                else if (zoom > 1.25f) { onStep.value(-1, c); zoom = 1f }
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                        if (pinching) scope.launch { pinchScale.animateTo(1f, LumaMotion.springStandard()) }
                    }
                }
                .graphicsLayer {
                    scaleX = pinchScale.value; scaleY = pinchScale.value
                    transformOrigin = pinchOrigin
                },
        ) {
            if (!state.loading && state.index.size == 0 && leading == null) {
                emptyContent()
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = gridState,
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(spacing),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(model, columns) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { off ->
                                val p = positionAt(gridState, model, leadingCount, off)
                                if (p != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (!selection.selecting) selection.enter()
                                    dragBase = selection.selected
                                    dragRemove = state.index.ids[p] in dragBase
                                    dragStart = p; dragCurrent = p
                                    dragPointer = off
                                    dragging = true
                                    applyRange(p)
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                dragPointer = change.position
                                val p = positionAt(gridState, model, leadingCount, change.position)
                                if (p != null && p != dragCurrent) { dragCurrent = p; applyRange(p) }
                            },
                            onDragEnd = { dragging = false; dragStart = -1 },
                            onDragCancel = { dragging = false; dragStart = -1 },
                        )
                    },
            ) {
                if (leading != null) {
                    item(key = "leading", span = { GridItemSpan(maxLineSpan) }, contentType = "leading") { leading() }
                }
                items(
                    count = model.entryCount,
                    key = { i -> val e = model.entries[i]; if (e < 0) "h${model.sections[-e - 1].key}" else state.index.ids[e] },
                    span = { i -> if (model.entries[i] < 0) GridItemSpan(maxLineSpan) else GridItemSpan(1) },
                    contentType = { i -> if (model.entries[i] < 0) 0 else 1 },
                ) { i ->
                    val e = model.entries[i]
                    if (e < 0) {
                        val sec = model.sections[-e - 1]
                        SectionHeader(
                            label = sec.label,
                            big = groupBy != GroupBy.DAY,
                            selecting = selection.selecting,
                            allSelected = selection.selecting && sectionAllSelected(state.index.ids, sec, selection.selected),
                            onToggle = {
                                val ids = state.index.ids
                                val rng = (sec.start until sec.start + sec.count).map { ids[it] }
                                selection.set(if (rng.all { it in selection.selected }) selection.selected - rng.toSet() else selection.selected + rng)
                            },
                        )
                    } else {
                        val tick = library.loadTick.value // đọc để vẽ lại khi có thêm metadata
                        val item = library.peek(e)
                        val id = state.index.ids[e]
                        PhotoTile(
                            item = item,
                            cellPx = cellPx,
                            columns = columns,
                            selecting = selection.selecting,
                            selected = id in selection.selected,
                            loadEnabled = tick >= 0,
                            registry = registry,
                            onClick = { bmp ->
                                if (selection.selecting) selection.toggle(id) else onOpen(e, bmp)
                            },
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        )
                    }
                }
            }

            // Tiêu đề dính: overlay đọc vị trí hiện tại, không animation trượt.
            val stickyLabel by remember(model) {
                derivedStateOf {
                    val first = gridState.firstVisibleItemIndex - leadingCount
                    if (first < 0 || model.entryCount == 0) null
                    else {
                        val ent = first.coerceAtMost(model.entryCount - 1)
                        val v = model.entries[ent]
                        val s = if (v < 0) -v - 1 else model.sectionIndexOfPosition(v)
                        model.sections.getOrNull(s)
                    }
                }
            }
            stickyLabel?.let { sec ->
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(top = contentPadding.calculateTopPadding())
                        .fillMaxWidth()
                        .background(Luma.colors.bg.copy(alpha = 0.96f)),
                ) {
                    Text(
                        sec.label,
                        style = if (groupBy == GroupBy.DAY) LumaType.sectionDay else LumaType.sectionMonth,
                        color = Luma.colors.onBg,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
                    )
                }
            }

            if (showScrubber) {
                val sectionsState = rememberUpdatedState(model)
                TimelineScrubber(
                    sectionCount = model.sections.size,
                    labelOf = { model.sections.getOrNull(it)?.let { s -> monthLabelOf(s, groupBy) } ?: "" },
                    yearOf = { model.sections.getOrNull(it)?.year ?: 0 },
                    scrollFraction = {
                        val total = model.entryCount + leadingCount
                        val vis = gridState.layoutInfo.visibleItemsInfo.size
                        if (total - vis <= 0) 0f else gridState.firstVisibleItemIndex.toFloat() / (total - vis)
                    },
                    isScrolling = gridState.isScrollInProgress,
                    enabled = model.entryCount > columns * 24,
                    onJumpToSection = { s ->
                        val m = sectionsState.value
                        scope.launch { gridState.scrollToItem(m.headerEntryIndex(s) + leadingCount) }
                    },
                    onDraggingChange = { scrubbing = it },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding()),
                )
            }
        }
    }
}

private fun monthLabelOf(s: GridSection, groupBy: GroupBy): String =
    if (groupBy == GroupBy.DAY) vn.edu.lumagallery.core.util.Dates.monthLabel(s.year, s.month) else s.label

private fun sectionAllSelected(ids: LongArray, sec: GridSection, selected: Set<Long>): Boolean {
    for (i in sec.start until sec.start + sec.count) if (ids[i] !in selected) return false
    return true
}

/** Vị trí media của ô chứa điểm [p] (tọa độ cục bộ của lưới), hoặc null nếu trúng tiêu đề/khoảng trống. */
private fun positionAt(state: LazyGridState, model: GridModel, leadingCount: Int, p: Offset): Int? {
    for (info in state.layoutInfo.visibleItemsInfo) {
        val e = info.index - leadingCount
        if (e < 0 || e >= model.entryCount) continue
        val v = model.entries[e]
        if (v < 0) continue
        val x0 = info.offset.x; val y0 = info.offset.y
        if (p.x >= x0 && p.x < x0 + info.size.width && p.y >= y0 && p.y < y0 + info.size.height) return v
    }
    return null
}

private fun nearestVisiblePosition(state: LazyGridState, model: GridModel, leadingCount: Int): Int? {
    val info = state.layoutInfo
    val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2
    var best: Int? = null
    var bd = Int.MAX_VALUE
    for (it in info.visibleItemsInfo) {
        val e = it.index - leadingCount
        if (e < 0 || e >= model.entryCount) continue
        val v = model.entries[e]
        if (v < 0) continue
        val d = abs(it.offset.y + it.size.height / 2 - mid)
        if (d < bd) { bd = d; best = v }
    }
    return best
}

@Composable
private fun SectionHeader(label: String, big: Boolean, selecting: Boolean, allSelected: Boolean, onToggle: () -> Unit) {
    val c = Luma.colors
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = if (big) 18.dp else 14.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = if (big) LumaType.sectionMonth else LumaType.sectionDay, color = c.onBg, modifier = Modifier.weight(1f))
        if (selecting) {
            Text(
                if (allSelected) "Bỏ chọn" else "Chọn tất cả", style = LumaType.label, color = c.accent,
                modifier = Modifier.clickable(role = Role.Button, onClick = onToggle).padding(horizontal = 8.dp, vertical = 12.dp),
            )
        }
    }
}
