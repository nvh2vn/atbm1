package vn.edu.lumagallery.core.designsystem.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import vn.edu.lumagallery.core.designsystem.Luma
import vn.edu.lumagallery.core.designsystem.LumaType
import kotlin.math.roundToInt

/**
 * Thanh kéo nhanh theo mốc thời gian (INTERACTION_SPEC I3). Hiện khi cuộn xa, ẩn sau 1,5 giây.
 * Vị trí kéo ánh xạ theo số nhóm (tháng/ngày), không theo số ảnh.
 */
@Composable
fun TimelineScrubber(
    sectionCount: Int,
    labelOf: (Int) -> String,
    yearOf: (Int) -> Int,
    /** Tỉ lệ cuộn hiện tại 0..1 (để vẽ tay nắm khi không kéo). */
    scrollFraction: () -> Float,
    isScrolling: Boolean,
    enabled: Boolean,
    onJumpToSection: (Int) -> Unit,
    onDraggingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Luma.colors
    val haptic = LocalHapticFeedback.current
    var visible by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var lastYear by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(isScrolling, dragging, enabled) {
        if (!enabled) { visible = false; return@LaunchedEffect }
        if (isScrolling || dragging) visible = true else { delay(1500); visible = false }
    }
    val alpha by animateFloatAsState(if (visible && enabled) 1f else 0f, label = "scrubAlpha")
    val slide by animateDpAsState(if (visible && enabled) 0.dp else 12.dp, label = "scrubSlide")
    val handleWidth by animateDpAsState(if (dragging) 12.dp else 6.dp, label = "scrubWidth")

    BoxWithConstraints(modifier.fillMaxHeight().width(36.dp).alpha(alpha)) {
        val trackPx = with(LocalDensity.current) { maxHeight.toPx() }
        val handlePx = with(LocalDensity.current) { 44.dp.toPx() }
        val fraction = if (dragging) dragFraction else scrollFraction().coerceIn(0f, 1f)
        val y = (fraction * (trackPx - handlePx)).roundToInt()

        if (dragging && sectionCount > 0) {
            val section = (dragFraction * (sectionCount - 1)).roundToInt().coerceIn(0, sectionCount - 1)
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(-with(density) { 28.dp.roundToPx() }, y + (handlePx / 2).roundToInt() - with(density) { 18.dp.roundToPx() }) }
                    .shadow(4.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.surface)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) { Text(labelOf(section), style = LumaType.label, color = c.onBg, maxLines = 1) }
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(with(density) { slide.roundToPx() }, y) }
                .padding(end = 3.dp)
                .size(width = handleWidth, height = 44.dp)
                .clip(CircleShape)
                .background(if (dragging) c.accent else c.onBgMuted.copy(alpha = 0.85f)),
        )
        // Vùng nhận kéo: cả dải 36dp bên phải.
        Box(
            Modifier
                .fillMaxHeight()
                .width(36.dp)
                .align(Alignment.TopEnd)
                .pointerInput(sectionCount, enabled) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            onDraggingChange(true)
                            dragFraction = ((offset.y - handlePx / 2) / (trackPx - handlePx)).coerceIn(0f, 1f)
                            jump(sectionCount, dragFraction, onJumpToSection)
                        },
                        onDragEnd = { dragging = false; onDraggingChange(false) },
                        onDragCancel = { dragging = false; onDraggingChange(false) },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            dragFraction = ((change.position.y - handlePx / 2) / (trackPx - handlePx)).coerceIn(0f, 1f)
                            if (sectionCount > 0) {
                                val s = (dragFraction * (sectionCount - 1)).roundToInt().coerceIn(0, sectionCount - 1)
                                val yr = yearOf(s)
                                if (lastYear != null && lastYear != yr) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                lastYear = yr
                            }
                            jump(sectionCount, dragFraction, onJumpToSection)
                        },
                    )
                },
        )
    }
}

private fun jump(count: Int, fraction: Float, onJump: (Int) -> Unit) {
    if (count <= 0) return
    onJump((fraction * (count - 1)).roundToInt().coerceIn(0, count - 1))
}
