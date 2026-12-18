package vn.edu.lumagallery.feature.viewer

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.edu.lumagallery.core.designsystem.Luma
import vn.edu.lumagallery.core.designsystem.LumaIcons
import vn.edu.lumagallery.core.designsystem.LumaMotion
import vn.edu.lumagallery.core.designsystem.LumaType
import vn.edu.lumagallery.core.designsystem.components.IconAction
import vn.edu.lumagallery.core.designsystem.components.TileRegistry
import vn.edu.lumagallery.core.util.Dates
import kotlin.math.max
import kotlin.math.roundToInt

private enum class Phase { OPENING, BROWSING, CLOSING }

/**
 * Trình xem toàn màn hình (S-06). Hero mở/đóng (I4), vuốt ngang (I5), zoom (I6), vuốt xuống để đóng (I7),
 * thông tin (I8), filmstrip (I9). Là mã chung của hai flavor; chỉ phát ImageRequest, không biết pipeline.
 */
@Composable
fun ViewerOverlay(
    session: ViewerSession,
    actions: ViewerActions,
    registry: TileRegistry,
    reduceMotion: Boolean,
    onClose: () -> Unit,
) {
    val library = session.library
    val libState by library.state.collectAsState()
    val count = libState.index.size
    val colors = Luma.colors
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var rootOffset by remember { mutableStateOf(Offset.Zero) }

    // Thư viện rỗng (ví dụ xóa hết) thì đóng.
    LaunchedEffect(count, libState.loading) { if (!libState.loading && count == 0) onClose() }
    if (count == 0) { Box(Modifier.fillMaxSize().onGloballyPositioned { rootOffset = it.positionInWindow() }); return }

    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { rootOffset = it.positionInWindow() }) {
        val cw = constraints.maxWidth.toFloat()
        val ch = constraints.maxHeight.toFloat()
        val pager = rememberPagerState(initialPage = session.startPosition.coerceIn(0, count - 1)) { count }

        var phase by remember { mutableStateOf(Phase.OPENING) }
        val openProgress = remember { Animatable(0f) }
        val closeProgress = remember { Animatable(0f) }
        val dragAnim = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
        var focus by remember { mutableStateOf(false) }
        var infoOpen by remember { mutableStateOf(false) }
        var deferFull by remember { mutableStateOf(false) }
        var playingId by remember { mutableStateOf<Long?>(null) }
        var currentBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
        var closingFrom by remember { mutableStateOf<Rect?>(null) }
        var closingTo by remember { mutableStateOf<Rect?>(null) }
        var closingStartAlpha by remember { mutableStateOf(1f) }
        val favorites = remember { mutableStateMapOf<Long, Boolean>() }
        var viewerClosed by remember { mutableStateOf(false) }

        val startItem = remember { library.peek(session.startPosition) }
        val srcRect = remember(rootOffset) { session.sourceBounds?.translate(-rootOffset) }

        // ---- mở: hero ----
        LaunchedEffect(Unit) {
            val ms = if (reduceMotion) LumaMotion.FADE_MS else LumaMotion.HERO_MS
            openProgress.animateTo(1f, tween(ms, easing = LumaMotion.easeStandard))
            phase = Phase.BROWSING
        }

        // Ẩn ô nguồn khi đang mượn ảnh của nó.
        val currentId = library.peek(pager.currentPage)?.id
        SideEffect { registry.hiddenId = if (viewerClosed) null else (currentId ?: startItem?.id) }
        DisposableEffect(Unit) { onDispose { registry.hiddenId = null } }

        // Ẩn thanh hệ thống ở chế độ tập trung.
        val view = LocalView.current
        DisposableEffect(focus) {
            val window = (view.context.findActivity())?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            if (focus) controller?.hide(WindowInsetsCompat.Type.systemBars()) else controller?.show(WindowInsetsCompat.Type.systemBars())
            onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
        }

        // Giữ metadata nạp cho các trang lân cận.
        LaunchedEffect(pager.currentPage) { library.ensure(max(0, pager.currentPage - 3)..(pager.currentPage + 3)) }
        // Đang vuốt qua trang khác thì thu zoom/video: trạng thái theo trang đã tự reset; dừng video khi rời trang.
        LaunchedEffect(pager.currentPage) { playingId = null }

        // Spring vượt đích có thể cho giá trị âm hoặc > 0.46; kẹp lại vì dùng làm fraction/kích thước layout.
        val infoFractionRaw by animateFloatAsState(if (infoOpen) 0.46f else 0f, LumaMotion.springStandard(), label = "info")
        val infoFraction = infoFractionRaw.coerceIn(0f, 0.46f)
        val chromeAlpha by animateFloatAsState(
            if (focus || phase != Phase.BROWSING || dragAnim.value != Offset.Zero) 0f else 1f,
            tween(LumaMotion.CHROME_MS), label = "chrome",
        )

        // ---- hình học vuốt xuống ----
        val drag = dragAnim.value
        val dragFrac = (drag.y / (0.5f * ch)).coerceIn(0f, 1f)
        val dragScale = 1f - 0.25f * dragFrac
        val dragBgAlpha = 1f - (drag.y / (0.4f * ch)).coerceIn(0f, 1f)

        // ---- đóng ----
        suspend fun doClose() {
            if (phase == Phase.CLOSING) return
            val pos = pager.currentPage
            val item = library.peek(pos)
            infoOpen = false
            val aspect = item?.aspectRatio ?: 1f
            val fit = fitRect(aspect, cw, ch)
            val d = dragAnim.value
            val s = 1f - 0.25f * (d.y / (0.5f * ch)).coerceIn(0f, 1f)
            val w = fit.width * s
            val h = fit.height * s
            val cx = fit.center.x + d.x
            val cy = fit.center.y + d.y
            closingFrom = Rect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
            closingStartAlpha = (1f - (d.y / (0.4f * ch)).coerceIn(0f, 1f))
            var target: Rect? = null
            if (item != null && !reduceMotion) {
                target = session.boundsOf(item.id)
                if (target == null) {
                    session.reveal(pos)
                    var tries = 0
                    while (target == null && tries < 12) { delay(16); target = session.boundsOf(item.id); tries++ }
                }
            }
            closingTo = target?.translate(-rootOffset)
            dragAnim.snapTo(Offset.Zero)
            phase = Phase.CLOSING
            closeProgress.animateTo(1f, tween(if (reduceMotion) LumaMotion.FADE_MS else LumaMotion.HERO_CLOSE_MS, easing = LumaMotion.easeStandard))
            viewerClosed = true
            onClose()
        }

        PredictiveBackHandler(enabled = phase == Phase.BROWSING && !infoOpen) { progress ->
            try {
                progress.collect { ev -> dragAnim.snapTo(Offset(0f, ev.progress * ch * 0.35f)) }
                doClose()
            } catch (e: CancellationException) {
                dragAnim.animateTo(Offset.Zero, LumaMotion.springStandard())
                throw e
            }
        }
        BackHandler(enabled = infoOpen) { infoOpen = false }

        // ---- nền ----
        val baseBg = if (focus) Color.Black else if (colors.isDark) Color.Black else colors.bg
        val bgColor by animateColorAsState(baseBg, tween(LumaMotion.CHROME_MS), label = "viewerBg")
        val bgAlpha = when (phase) {
            Phase.OPENING -> openProgress.value
            Phase.BROWSING -> dragBgAlpha
            Phase.CLOSING -> closingStartAlpha * (1f - closeProgress.value)
        }
        Box(Modifier.fillMaxSize().alpha(bgAlpha.coerceIn(0f, 1f)).background(bgColor))

        // ---- hero (mở/đóng) ----
        if (phase != Phase.BROWSING) {
            val opening = phase == Phase.OPENING
            val item = if (opening) startItem else library.peek(pager.currentPage)
            val aspect = item?.aspectRatio ?: 1f
            val fit = fitRect(aspect, cw, ch)
            val from: Rect?
            val to: Rect?
            val f: Float
            if (opening) { from = srcRect; to = fit; f = openProgress.value }
            else { from = closingFrom; to = closingTo; f = closeProgress.value }
            val bitmap = if (opening) session.heroBitmap else currentBitmap
            if (from != null && to != null && !reduceMotion) {
                HeroImage(bitmap, lerp(from, to, f), Color(0xFF222222))
            } else {
                // Giảm chuyển động hoặc không có ô đích: chỉ mờ dần, ảnh đứng yên ở khung vừa màn hình.
                val a = if (opening) openProgress.value else 1f - closeProgress.value
                HeroImage(bitmap, from?.let { if (opening) fit else (closingFrom ?: fit) } ?: fit, Color(0xFF222222), alpha = a)
            }
        }

        // ---- pager ----
        if (phase == Phase.BROWSING) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(1f - infoFraction)
                    .graphicsLayer {
                        translationX = drag.x; translationY = drag.y
                        scaleX = dragScale; scaleY = dragScale
                    },
            ) {
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.fillMaxSize(),
                    pageSpacing = 16.dp,
                    beyondViewportPageCount = 1,
                    key = { page -> libState.index.ids.getOrNull(page) ?: page.toLong() },
                ) { page ->
                    val item = library.peek(page)
                    val isCurrent = page == pager.currentPage
                    ViewerPage(
                        item = item,
                        isCurrent = isCurrent,
                        heroBitmap = if (page == session.startPosition && !pager.isScrollInProgress) session.heroBitmap else null,
                        deferFull = deferFull,
                        playing = playingId == item?.id,
                        onPlay = { playingId = item?.id },
                        callbacks = remember(page) {
                            PageCallbacks(
                                onTap = { if (infoOpen) infoOpen = false else focus = !focus },
                                onDismissDrag = { total -> scope.launch { dragAnim.snapTo(total) } },
                                onDismissEnd = { total, vy ->
                                    scope.launch {
                                        val past = total.y > LumaMotion.DISMISS_FRACTION * ch
                                        val fast = vy > LumaMotion.DISMISS_VELOCITY_DP * density.density
                                        if (past || fast) {
                                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                            doClose()
                                        } else dragAnim.animateTo(Offset.Zero, LumaMotion.springBounce())
                                    }
                                },
                                onSwipeUp = { infoOpen = true },
                            )
                        },
                        onShown = { if (isCurrent) currentBitmap = it },
                        content = {},
                    )
                }
            }
        }

        // ---- chrome ----
        val fg = if (colors.isDark) Color.White else colors.onBg
        val scrimBase = if (colors.isDark) Color.Black.copy(alpha = 0.55f) else colors.bg.copy(alpha = 0.95f)
        if (phase == Phase.BROWSING && chromeAlpha > 0.01f) {
            val item = library.peek(pager.currentPage)
            Column(Modifier.fillMaxSize().alpha(chromeAlpha)) {
                Row(
                    Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(scrimBase, Color.Transparent))).statusBarsPadding().padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconAction(LumaIcons.Back, "Quay lại", { scope.launch { doClose() } }, tint = fg)
                    Column(Modifier.weight(1f).padding(start = 4.dp)) {
                        if (item != null) {
                            Text(Dates.shortDate(item.localDate), style = LumaType.sectionDay, color = fg)
                            Text("${Dates.dayName(item.localDate)} · ${Dates.time(item.dateTakenMs)}", style = LumaType.caption, color = fg.copy(alpha = 0.85f))
                        }
                    }
                    IconAction(LumaIcons.Info, "Thông tin", { infoOpen = !infoOpen }, tint = fg)
                }
                Box(Modifier.weight(1f))
                Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, scrimBase))).navigationBarsPadding().padding(top = 28.dp, bottom = 8.dp)) {
                    Filmstrip(
                        library = library, count = count, currentPage = pager.currentPage,
                        onScrub = { p -> deferFull = true; scope.launch { pager.scrollToPage(p) } },
                        onScrubSettled = { deferFull = false },
                        onPick = { p -> scope.launch { pager.animateScrollToPage(p) } },
                    )
                    if (item != null) {
                        val fav = favorites[item.id] ?: item.isFavorite
                        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceAround) {
                            if (session.inTrash) {
                                IconAction(LumaIcons.Restore, "Khôi phục", { actions.restore(item) }, tint = fg)
                                IconAction(LumaIcons.Trash, "Xóa vĩnh viễn", { actions.deletePermanently(item) }, tint = colors.danger)
                            } else {
                                IconAction(
                                    if (fav) LumaIcons.HeartFilled else LumaIcons.Heart, if (fav) "Bỏ yêu thích" else "Yêu thích",
                                    {
                                        val nv = !fav
                                        favorites[item.id] = nv
                                        actions.toggleFavorite(item, nv) { ok -> if (!ok) favorites[item.id] = !nv }
                                    },
                                    tint = if (fav) colors.favorite else fg,
                                )
                                IconAction(LumaIcons.Share, "Chia sẻ", { actions.share(item) }, tint = fg)
                                IconAction(LumaIcons.AddToAlbum, "Thêm vào album", { actions.addToAlbum(item) }, tint = fg)
                                IconAction(LumaIcons.Trash, "Xóa", { actions.trash(item) }, tint = fg)
                            }
                        }
                    }
                }
            }
        }

        // ---- bảng thông tin ----
        if (phase == Phase.BROWSING && infoFraction > 0.01f) {
            val item = library.peek(pager.currentPage)
            if (item != null) {
                InfoSheet(
                    item = item, actions = actions, onDismiss = { infoOpen = false },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.46f)
                        .offset { IntOffset(0, ((1f - infoFraction / 0.46f) * ch * 0.46f).roundToInt()) },
                )
            }
        }
    }
}

@Composable
private fun HeroImage(bitmap: ImageBitmap?, rect: Rect, placeholder: Color, alpha: Float = 1f) {
    val density = LocalDensity.current
    val w = with(density) { rect.width.coerceAtLeast(1f).toDp() }
    val h = with(density) { rect.height.coerceAtLeast(1f).toDp() }
    Box(
        Modifier
            .offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
            .size(w, h)
            .alpha(alpha.coerceIn(0f, 1f))
            .background(placeholder),
    ) {
        if (bitmap != null) Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
