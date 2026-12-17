package vn.edu.lumagallery.app

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.edu.lumagallery.core.designsystem.Luma
import vn.edu.lumagallery.core.designsystem.LumaIcons
import vn.edu.lumagallery.core.designsystem.LumaTheme
import vn.edu.lumagallery.core.designsystem.LumaType
import vn.edu.lumagallery.core.designsystem.components.ActionBar
import vn.edu.lumagallery.core.designsystem.components.ActionBarItem
import vn.edu.lumagallery.core.designsystem.components.BottomDock
import vn.edu.lumagallery.core.designsystem.components.LocalImagePipeline
import vn.edu.lumagallery.core.designsystem.components.MainTab
import vn.edu.lumagallery.core.designsystem.components.SelectionTopBar
import vn.edu.lumagallery.core.designsystem.components.TileRegistry
import vn.edu.lumagallery.core.designsystem.components.ViewMode
import vn.edu.lumagallery.data.local.AppSettings
import vn.edu.lumagallery.data.local.SettingsStore
import vn.edu.lumagallery.data.media.MediaFilter
import vn.edu.lumagallery.data.media.MediaLibrary
import vn.edu.lumagallery.feature.collections.AlbumDetailScreen
import vn.edu.lumagallery.feature.collections.AlbumRoute
import vn.edu.lumagallery.feature.collections.CollectionsData
import vn.edu.lumagallery.feature.collections.CollectionsScreen
import vn.edu.lumagallery.feature.collections.loadCollections
import vn.edu.lumagallery.feature.library.GridController
import vn.edu.lumagallery.feature.library.LEVEL_MAX
import vn.edu.lumagallery.feature.library.LibraryScreen
import vn.edu.lumagallery.feature.library.LibraryScreenActions
import vn.edu.lumagallery.feature.library.SelectionState
import vn.edu.lumagallery.feature.onboarding.OnboardingScreen
import vn.edu.lumagallery.feature.search.SearchScreen
import vn.edu.lumagallery.feature.settings.SettingsScreen
import vn.edu.lumagallery.feature.viewer.ViewerOverlay
import vn.edu.lumagallery.feature.viewer.ViewerSession

@Composable
fun AppRoot(container: AppContainer, activity: ComponentActivity) {
    val settings by container.settings.settings.collectAsState(initial = AppSettings())
    LumaTheme(settings.theme) {
        val dark = Luma.colors.isDark
        SideEffect {
            val style = if (dark) SystemBarStyle.dark(AndroidColor.TRANSPARENT) else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        }
        CompositionLocalProvider(LocalImagePipeline provides container.pipeline) {
            AppContent(container, settings, activity)
        }
    }
}

@Composable
private fun AppContent(container: AppContainer, settings: AppSettings, activity: ComponentActivity) {
    val context = LocalContext.current
    var access by remember { mutableStateOf(MediaPermissions.current(context)) }
    var asked by rememberSaveable { mutableStateOf(false) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        access = MediaPermissions.current(context)
        container.refreshMedia()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val a = MediaPermissions.current(context)
        if (a != access) { access = a; container.refreshMedia() }
    }
    fun openAppSettings() {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
    }
    fun requestAccess() { asked = true; permLauncher.launch(MediaPermissions.requestSet()) }

    if (access == MediaAccess.DENIED) {
        val permanentlyDenied = asked && MediaPermissions.requestSet().none { ActivityCompat.shouldShowRequestPermissionRationale(activity, it) }
        OnboardingScreen(permanentlyDenied, onAllow = ::requestAccess, onOpenSettings = ::openAppSettings)
    } else {
        MainShell(container, settings, access, activity, onManageAccess = ::requestAccess, onOpenSystemSettings = ::openAppSettings)
    }
}

private class ActiveViewer(val session: ViewerSession, val registry: TileRegistry)

private sealed interface TextDialog {
    data class NewAlbum(val addIds: List<Long>) : TextDialog
    data class Rename(val route: AlbumRoute) : TextDialog
}

@Composable
private fun rememberLibrary(container: AppContainer, filter: MediaFilter): MediaLibrary {
    val lib = remember(filter) { container.library(filter) }
    DisposableEffect(lib) { onDispose { lib.close() } }
    return lib
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainShell(
    container: AppContainer,
    settings: AppSettings,
    access: MediaAccess,
    activity: ComponentActivity,
    onManageAccess: () -> Unit,
    onOpenSystemSettings: () -> Unit,
) {
    val c = Luma.colors
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var tab by rememberSaveable { mutableStateOf(MainTab.PHOTOS) }
    var viewMode by rememberSaveable { mutableStateOf(ViewMode.ALL) }
    var level by rememberSaveable { mutableIntStateOf(1) }
    var inited by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!inited) {
            level = SettingsStore.COLUMN_STEPS.indexOf(container.settings.settings.first().defaultColumns).coerceAtLeast(0)
            inited = true
        }
    }
    var compactDock by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    val routes = remember { mutableStateListOf<AlbumRoute>() }
    val selection = remember { SelectionState() }

    // ---- hộp thoại hệ thống (xóa/yêu thích) ----
    val pending = remember { mutableStateOf<CompletableDeferred<Boolean>?>(null) }
    val intentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        pending.value?.complete(r.resultCode == Activity.RESULT_OK)
    }
    var addToAlbumIds by remember { mutableStateOf<List<Long>?>(null) }
    var textDialog by remember { mutableStateOf<TextDialog?>(null) }
    var deleteAlbum by remember { mutableStateOf<AlbumRoute?>(null) }

    val actions = remember {
        MediaActions(
            activity = activity, container = container, scope = scope,
            systemRequest = { pi: PendingIntent ->
                val d = CompletableDeferred<Boolean>()
                pending.value = d
                intentLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                d.await()
            },
            message = { text, action, onAction ->
                scope.launch {
                    val r = snackbar.showSnackbar(text, action, duration = SnackbarDuration.Short)
                    if (r == SnackbarResult.ActionPerformed) onAction?.invoke()
                }
            },
            pickAlbum = { ids -> addToAlbumIds = ids },
        )
    }

    // ---- dữ liệu ----
    val library = rememberLibrary(container, MediaFilter.ALL)
    val favorites = rememberLibrary(container, MediaFilter(favoritesOnly = true))
    val registry = remember { TileRegistry() }
    val controller = remember { GridController() }
    val libGrid = rememberLazyGridState()
    val searchRegistry = remember { TileRegistry() }
    val searchController = remember { GridController() }
    val searchGrid = rememberLazyGridState()
    var searchActive by remember { mutableStateOf(false) }

    val rev by container.revision.collectAsState()
    val albumList by container.albums.observeAlbums().collectAsState(emptyList())
    val links by container.albums.observeAllItems().collectAsState(emptyList())
    val needCollections = tab != MainTab.PHOTOS || routes.isNotEmpty()
    var collections by remember { mutableStateOf<CollectionsData?>(null) }
    LaunchedEffect(needCollections, rev, albumList, links, access) {
        if (needCollections) collections = withContext(Dispatchers.IO) { loadCollections(container.reader, albumList, links) }
    }

    var viewer by remember { mutableStateOf<ActiveViewer?>(null) }
    fun openViewer(lib: MediaLibrary, position: Int, bitmap: ImageBitmap?, reg: TileRegistry, ctl: GridController, inTrash: Boolean) {
        val id = lib.state.value.index.ids.getOrNull(position) ?: return
        viewer = ActiveViewer(
            ViewerSession(lib, position, bitmap, reg.boundsInWindow(id), { reg.boundsInWindow(it) }, { ctl.reveal(it) }, inTrash),
            reg,
        )
    }

    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomPad = navInset + 92.dp

    BackHandler(enabled = selection.selecting || showSettings || routes.isNotEmpty()) {
        when {
            selection.selecting -> selection.exit()
            showSettings -> showSettings = false
            routes.isNotEmpty() -> routes.removeAt(routes.lastIndex)
        }
    }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        val route = routes.lastOrNull()
        when {
            showSettings -> SettingsScreen(
                settings = settings, access = access, pipeline = container.pipeline,
                onBack = { showSettings = false },
                onTheme = { scope.launch { container.settings.setTheme(it) } },
                onReduceMotion = { scope.launch { container.settings.setReduceMotion(it) } },
                onColumns = { n -> scope.launch { container.settings.setDefaultColumns(n) }; level = SettingsStore.COLUMN_STEPS.indexOf(n).coerceAtLeast(0) },
                onManageAccess = onOpenSystemSettings,
            )
            route != null -> androidx.compose.runtime.key(route) {
                val albumGrid = rememberLazyGridState()
                val albumReg = remember { TileRegistry() }
                val albumCtl = remember { GridController() }
                var albumLevel by rememberSaveable { mutableIntStateOf(level) }
                val ids = if (route.isVirtual) container.albums.observeMediaIds(route.albumId!!).collectAsState(emptyList()).value.toSet() else null
                val lib = rememberLibrary(container, if (ids != null) route.filter.copy(ids = ids) else route.filter)
                AlbumDetailScreen(
                    route = route, library = lib, columnsLevel = albumLevel, onColumnsLevel = { albumLevel = it.coerceIn(0, LEVEL_MAX) },
                    selection = selection, registry = albumReg, controller = albumCtl, gridState = albumGrid, bottomPadding = bottomPad,
                    onBack = { selection.exit(); routes.removeAt(routes.lastIndex) },
                    onOpen = { pos, bmp -> openViewer(lib, pos, bmp, albumReg, albumCtl, route.isTrash) },
                    onRename = { textDialog = TextDialog.Rename(route) },
                    onDelete = { deleteAlbum = route },
                    onRestoreAll = { actions.restoreIds(lib.state.value.index.ids.toList()) },
                )
            }
            tab == MainTab.PHOTOS -> LibraryScreen(
                library = library, favorites = favorites, viewMode = viewMode, columnsLevel = level,
                selection = selection, registry = registry, controller = controller, gridState = libGrid,
                access = access, bottomPadding = bottomPad,
                actions = LibraryScreenActions(
                    onOpen = { pos, bmp -> openViewer(library, pos, bmp, registry, controller, false) },
                    onColumnsLevel = { n ->
                        if (n > LEVEL_MAX) { viewMode = ViewMode.MONTHS }
                        else level = n.coerceIn(0, LEVEL_MAX)
                    },
                    onViewMode = { viewMode = it },
                    onManageAccess = onManageAccess,
                    onOpenSettings = { showSettings = true },
                    onRequestCamera = {
                        runCatching { activity.startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) }
                    },
                    onJump = { mode, pos ->
                        viewMode = mode
                        if (mode == ViewMode.ALL) level = 1
                        // Chờ lưới ở chế độ mới dựng xong (nó đăng ký lại `reveal`) rồi cuộn tới vị trí.
                        scope.launch {
                            kotlinx.coroutines.delay(80)
                            controller.reveal(pos)
                        }
                    },
                ),
                onCompactDock = { compactDock = it },
            )
            tab == MainTab.COLLECTIONS -> CollectionsScreen(
                data = collections, bottomPadding = bottomPad,
                onOpen = { routes.add(it) },
                onCreateAlbum = { textDialog = TextDialog.NewAlbum(emptyList()) },
                onRenameAlbum = { textDialog = TextDialog.Rename(it) },
                onDeleteAlbum = { deleteAlbum = it },
            )
            else -> SearchScreen(
                collections = collections,
                libraryFor = { f -> if (f == null) null else rememberLibrary(container, f) },
                onFilterChanged = { searchActive = it },
                selection = selection, registry = searchRegistry, controller = searchController, gridState = searchGrid,
                bottomPadding = bottomPad,
                onOpenAlbum = { routes.add(it) },
                onOpen = { lib, pos, bmp -> openViewer(lib, pos, bmp, searchRegistry, searchController, false) },
            )
        }

        // ---- chế độ chọn ----
        val selectingTrash = route?.isTrash == true
        if (selection.selecting) {
            SelectionTopBar(
                count = selection.selected.size, allSelected = selection.allSelected,
                onCancel = { selection.exit() },
                onToggleAll = { if (selection.allSelected) selection.clearSelection() else selection.selectAll() },
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding(),
            )
        }
        if (!showSettings) {
            Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp)) {
                if (selection.selecting) {
                    val ids = selection.selected.toList()
                    val items = if (selectingTrash) listOf(
                        ActionBarItem(LumaIcons.Restore, "Khôi phục") { actions.restoreIds(ids) { selection.exit() } },
                        ActionBarItem(LumaIcons.Trash, "Xóa vĩnh viễn", danger = true) { actions.deleteIds(ids) { selection.exit() } },
                    ) else listOf(
                        ActionBarItem(LumaIcons.Share, "Chia sẻ") { actions.shareIds(ids) },
                        ActionBarItem(LumaIcons.AddToAlbum, "Thêm vào album") { addToAlbumIds = ids },
                        ActionBarItem(LumaIcons.Heart, "Yêu thích") { actions.favoriteIds(ids, true) { selection.exit() } },
                        ActionBarItem(LumaIcons.Trash, "Xóa", danger = true) { actions.trashIds(ids) { selection.exit() } },
                    )
                    ActionBar(items, enabled = ids.isNotEmpty())
                } else {
                    BottomDock(
                        tab = tab, viewMode = viewMode, compact = compactDock && route == null,
                        onTab = { t -> routes.clear(); selection.exit(); compactDock = false; tab = t },
                        onViewMode = { viewMode = it; compactDock = false },
                    )
                }
            }
        }

        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = bottomPad - 8.dp))

        // ---- trình xem ----
        viewer?.let { v ->
            ViewerOverlay(
                session = v.session, actions = actions, registry = v.registry,
                reduceMotion = settings.reduceMotion,
                onClose = { viewer = null },
            )
        }
    }

    // ---- hộp thoại ----
    addToAlbumIds?.let { ids ->
        val sheetState = rememberModalBottomSheetState()
        ModalBottomSheet(onDismissRequest = { addToAlbumIds = null }, sheetState = sheetState, containerColor = c.surface) {
            Text("Thêm vào album", style = LumaType.title, color = c.onBg, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            LazyColumn(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
                item {
                    SheetRow("Album mới", "Tạo và thêm ${ids.size} mục") { addToAlbumIds = null; textDialog = TextDialog.NewAlbum(ids) }
                }
                items(albumList, key = { it.id }) { a ->
                    SheetRow(a.name, "${links.count { it.albumId == a.id }} mục") {
                        scope.launch {
                            container.albums.addMedia(a.id, ids)
                            snackbar.showSnackbar("Đã thêm ${ids.size} mục vào “${a.name}”", duration = SnackbarDuration.Short)
                        }
                        addToAlbumIds = null
                        selection.exit()
                    }
                }
            }
        }
    }
    textDialog?.let { d ->
        var text by remember(d) { mutableStateOf(if (d is TextDialog.Rename) d.route.title else "") }
        AlertDialog(
            onDismissRequest = { textDialog = null },
            title = { Text(if (d is TextDialog.Rename) "Đổi tên album" else "Album mới") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, label = { Text("Tên album") }) },
            confirmButton = {
                TextButton(enabled = text.isNotBlank(), onClick = {
                    val name = text
                    textDialog = null
                    scope.launch {
                        when (d) {
                            is TextDialog.NewAlbum -> {
                                val id = container.albums.create(name)
                                if (d.addIds.isNotEmpty()) container.albums.addMedia(id, d.addIds)
                                selection.exit()
                                snackbar.showSnackbar("Đã tạo album “${name.trim()}”", duration = SnackbarDuration.Short)
                            }
                            is TextDialog.Rename -> {
                                d.route.albumId?.let { container.albums.rename(it, name) }
                                routes.indexOf(d.route).takeIf { it >= 0 }?.let { routes[it] = d.route.copy(title = name.trim()) }
                            }
                        }
                    }
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { textDialog = null }) { Text("Hủy") } },
        )
    }
    deleteAlbum?.let { r ->
        AlertDialog(
            onDismissRequest = { deleteAlbum = null },
            title = { Text("Xóa album “${r.title}”?") },
            text = { Text("Ảnh vẫn còn trong thư viện. Chỉ album bị xóa.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteAlbum = null
                    scope.launch {
                        r.albumId?.let { container.albums.delete(it) }
                        routes.remove(r)
                    }
                }) { Text("Xóa album") }
            },
            dismissButton = { TextButton(onClick = { deleteAlbum = null }) { Text("Hủy") } },
        )
    }
}

@Composable
private fun SheetRow(title: String, subtitle: String, onClick: () -> Unit) {
    val c = Luma.colors
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp)) {
        Text(title, style = LumaType.body, color = c.onBg)
        Text(subtitle, style = LumaType.caption, color = c.onBgMuted)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
