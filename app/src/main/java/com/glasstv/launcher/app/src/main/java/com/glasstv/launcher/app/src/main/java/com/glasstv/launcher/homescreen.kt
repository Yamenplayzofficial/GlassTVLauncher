package com.glasstv.launcher

import android.os.SystemClock
import android.text.format.DateFormat as AndroidDateFormat
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private const val SHELF_KEY = "key_recent_shelf"
private const val LABEL_KEY = "key_all_apps_label"
private const val EMPTY_KEY = "key_empty"
private const val BOTTOM_KEY = "key_bottom_spacer"
private val DefaultTint = Color(0xFF4A5BD8)

private class DragState {
    var key by mutableStateOf<String?>(null)
    var pointer by mutableStateOf(Offset.Zero)
    var grab by mutableStateOf(Offset.Zero)
    var suppressClickUntil: Long = 0L
}

// ---------------------------------------------------------------------------------------------
// Root
// ---------------------------------------------------------------------------------------------

@Composable
fun LauncherRoot(
    viewModel: LauncherViewModel,
    onRequestDefault: () -> Unit,
    onOpenSystemSettings: () -> Unit,
) {
    val context = LocalContext.current
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val recents by viewModel.recentApps.collectAsStateWithLifecycle()
    val glass by viewModel.glassIntensity.collectAsStateWithLifecycle()
    val isDefault by viewModel.isDefaultHome.collectAsStateWithLifecycle()
    val epoch by viewModel.iconEpoch.collectAsStateWithLifecycle()
    val homeSignal by viewModel.homeSignal.collectAsStateWithLifecycle()
    val now by rememberNow()

    val highlight = remember { mutableStateOf<AppEntry?>(null) }
    val gridState = rememberLazyGridState()

    var searchActive by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    val visibleApps = remember(apps, query, searchActive) {
        val q = query.trim()
        if (searchActive && q.isNotEmpty()) apps.filter { it.label.contains(q, ignoreCase = true) } else apps
    }

    val onLaunch: (AppEntry) -> Unit = { app ->
        if (launchApp(context, app)) {
            viewModel.recordLaunch(app)
        } else {
            Toast.makeText(context, "${app.label} is no longer available", Toast.LENGTH_SHORT).show()
            viewModel.refresh()
        }
    }

    BackHandler {
        if (showSettings) {
            showSettings = false
        } else if (searchActive) {
            searchActive = false
            query = ""
        }
    }

    // Home button pressed while the launcher is already showing: go back to the start.
    LaunchedEffect(homeSignal) {
        if (homeSignal > 0) {
            showSettings = false
            searchActive = false
            query = ""
            gridState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(query, searchActive) {
        gridState.scrollToItem(0)
    }

    CompositionLocalProvider(LocalGlassIntensity provides glass) {
        Box(Modifier.fillMaxSize()) {
            GlassBackground(highlight = highlight, repository = viewModel.repository)

            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    )
                    .imePadding()
            ) {
                TopBar(
                    now = now,
                    searchActive = searchActive,
                    query = query,
                    onQueryChange = { query = it },
                    onOpenSearch = { searchActive = true },
                    onCloseSearch = {
                        searchActive = false
                        query = ""
                    },
                    onSettings = { showSettings = true },
                    onSubmit = { visibleApps.firstOrNull()?.let(onLaunch) },
                )

                if (!isDefault && !searchActive) {
                    DefaultBanner(onRequestDefault)
                    Spacer(Modifier.height(4.dp))
                }

                AppGrid(
                    apps = visibleApps,
                    recents = recents,
                    showShelf = !searchActive && recents.isNotEmpty(),
                    canReorder = !searchActive,
                    searching = searchActive,
                    gridState = gridState,
                    repository = viewModel.repository,
                    epoch = epoch,
                    highlight = highlight,
                    onLaunch = onLaunch,
                    onMove = viewModel::moveApp,
                    onCommit = viewModel::commitOrder,
                    modifier = Modifier.weight(1f),
                )
            }

            SettingsOverlay(
                visible = showSettings,
                isDefault = isDefault,
                glass = glass,
                onGlassChange = viewModel::setGlassIntensity,
                onGlassFinished = viewModel::saveGlassIntensity,
                onSetDefault = onRequestDefault,
                onOpenSystemSettings = onOpenSystemSettings,
                onResetLayout = viewModel::resetLayout,
                onDismiss = { showSettings = false },
            )
        }
    }
}

@Composable
private fun rememberNow(): State<Date> = produceState(initialValue = Date()) {
    while (true) {
        value = Date()
        delay(60_000L - System.currentTimeMillis() % 60_000L + 20L)
    }
}

// ---------------------------------------------------------------------------------------------
// Background
// ---------------------------------------------------------------------------------------------

@Composable
private fun GlassBackground(highlight: State<AppEntry?>, repository: AppRepository) {
    val entry = highlight.value
    val icon by produceState<AppIcon?>(null, entry) {
        value = entry?.let { withContext(Dispatchers.Default) { repository.icon(it) } }
    }
    val tint by animateColorAsState(icon?.tint ?: DefaultTint, tween(800), label = "bgTint")

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF05060A))
    ) {
        Crossfade(targetState = icon?.image, animationSpec = tween(700), label = "bgIcon") { image ->
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.5f,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(48.dp, androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded),
                )
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(tint.copy(alpha = 0.50f), Color.Transparent),
                            center = Offset(size.width * 0.25f, size.height * 0.18f),
                            radius = size.maxDimension * 0.9f,
                        )
                    )
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(tint.copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(size.width * 0.9f, size.height * 0.85f),
                            radius = size.maxDimension * 0.7f,
                        )
                    )
                }
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0x55000000), Color(0xB3000000))))
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Top bar
// ---------------------------------------------------------------------------------------------

@Composable
private fun TopBar(
    now: Date,
    searchActive: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSettings: () -> Unit,
    onSubmit: () -> Unit,
) {
    val context = LocalContext.current
    val timeFormat = remember(context) { AndroidDateFormat.getTimeFormat(context) }
    val dateFormat = remember {
        SimpleDateFormat(
            AndroidDateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEMMMd"),
            Locale.getDefault(),
        )
    }

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (searchActive) {
            SearchField(query, onQueryChange, onSubmit, Modifier.weight(1f))
        } else {
            Column(Modifier.weight(1f)) {
                Text(
                    timeFormat.format(now),
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    dateFormat.format(now),
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 14.sp,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        if (searchActive) {
            GlassIconButton(Icons.Default.Close, "Close search", onCloseSearch)
        } else {
            GlassIconButton(Icons.Default.Search, "Search apps", onOpenSearch)
            Spacer(Modifier.width(12.dp))
            GlassIconButton(Icons.Default.Settings, "Launcher settings", onSettings)
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    Row(
        modifier
            .height(52.dp)
            .glass(CircleShape)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.8f))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text("Search apps", color = Color.White.copy(alpha = 0.5f), fontSize = 17.sp)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 17.sp),
                cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onSubmit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus),
            )
        }
    }
}

@Composable
private fun GlassIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(52.dp)
            .glass(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = Color.White)
    }
}

@Composable
private fun DefaultBanner(onClick: () -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .glass(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Home, contentDescription = null, tint = Color.White)
        Spacer(Modifier.width(12.dp))
        Text(
            "Make Glass TV your home screen",
            modifier = Modifier.weight(1f),
            color = Color.White,
            fontSize = 15.sp,
        )
        Text("Set default", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------------------------------------------
// App grid (tap = launch, long-press + drag = rearrange)
// ---------------------------------------------------------------------------------------------

@Composable
private fun AppGrid(
    apps: List<AppEntry>,
    recents: List<AppEntry>,
    showShelf: Boolean,
    canReorder: Boolean,
    searching: Boolean,
    gridState: LazyGridState,
    repository: AppRepository,
    epoch: Int,
    highlight: MutableState<AppEntry?>,
    onLaunch: (AppEntry) -> Unit,
    onMove: (String, String) -> Unit,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val drag = remember { DragState() }
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val appKeys = remember(apps) { apps.mapTo(HashSet()) { it.key } }
    val currentKeys by rememberUpdatedState(appKeys)
    val moveCallback by rememberUpdatedState(onMove)
    val commitCallback by rememberUpdatedState(onCommit)
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    fun hitTest(pos: Offset): LazyGridItemInfo? =
        gridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
            val k = info.key as? String
            k != null && k in currentKeys &&
                pos.x >= info.offset.x && pos.x < info.offset.x + info.size.width &&
                pos.y >= info.offset.y && pos.y < info.offset.y + info.size.height
        }

    fun tryMove() {
        val dragged = drag.key ?: return
        val target = hitTest(drag.pointer)?.key as? String ?: return
        if (target != dragged) moveCallback(dragged, target)
    }

    fun endDrag() {
        if (drag.key != null) {
            drag.key = null
            drag.suppressClickUntil = SystemClock.uptimeMillis() + 350L
            commitCallback()
        }
    }

    // Auto-scroll while dragging an icon near the top/bottom edge.
    LaunchedEffect(drag.key != null) {
        if (drag.key == null) return@LaunchedEffect
        val edge = with(density) { 88.dp.toPx() }
        while (isActive) {
            val height = gridState.layoutInfo.viewportSize.height.toFloat()
            val y = drag.pointer.y
            val delta = when {
                y < edge -> -((edge - y) / edge).coerceIn(0f, 1f) * 26f
                y > height - edge -> ((y - (height - edge)) / edge).coerceIn(0f, 1f) * 26f
                else -> 0f
            }
            if (delta != 0f) {
                gridState.dispatchRawDelta(delta)
                tryMove()
            }
            delay(16)
        }
    }

    val dragModifier = if (canReorder) {
        Modifier.pointerInput(Unit) {
            detectDragGesturesAfterLongPress(
                onDragStart = { pos ->
                    val hit = hitTest(pos)
                    if (hit != null) {
                        drag.key = hit.key as String
                        drag.grab = pos - Offset(hit.offset.x.toFloat(), hit.offset.y.toFloat())
                        drag.pointer = pos
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
                onDrag = { change, _ ->
                    if (drag.key != null) {
                        change.consume()
                        drag.pointer = change.position
                        tryMove()
                    }
                },
                onDragEnd = { endDrag() },
                onDragCancel = { endDrag() },
            )
        }
    } else {
        Modifier
    }

    BoxWithConstraints(modifier) {
        val minCell = if (maxWidth >= 840.dp) 136.dp else 104.dp

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minCell),
            state = gridState,
            userScrollEnabled = drag.key == null,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .then(dragModifier),
        ) {
            if (showShelf) {
                item(key = SHELF_KEY, span = { GridItemSpan(maxLineSpan) }) {
                    RecentShelf(recents, repository, epoch, highlight, onLaunch)
                }
            }

            item(key = LABEL_KEY, span = { GridItemSpan(maxLineSpan) }) {
                SectionLabel(if (searching) "Results" else "All Apps")
            }

            if (apps.isEmpty()) {
                item(key = EMPTY_KEY, span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        if (searching) "No apps match your search" else "Loading apps…",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 15.sp,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }

            items(items = apps, key = { it.key }) { app ->
                val isDragged = drag.key == app.key
                AppTile(
                    app = app,
                    repository = repository,
                    epoch = epoch,
                    isDragged = isDragged,
                    dragTranslation = {
                        if (isDragged) {
                            val info = gridState.layoutInfo.visibleItemsInfo
                                .firstOrNull { item -> item.key == app.key }
                            if (info != null) {
                                Offset(
                                    drag.pointer.x - drag.grab.x - info.offset.x,
                                    drag.pointer.y - drag.grab.y - info.offset.y,
                                )
                            } else {
                                Offset.Zero
                            }
                        } else {
                            Offset.Zero
                        }
                    },
                    highlight = highlight,
                    canClick = { drag.key == null && SystemClock.uptimeMillis() >= drag.suppressClickUntil },
                    onClick = { onLaunch(app) },
                    modifier = if (isDragged) Modifier.zIndex(1f) else Modifier.animateItem(),
                )
            }

            item(key = BOTTOM_KEY, span = { GridItemSpan(maxLineSpan) }) {
                Spacer(Modifier.height(32.dp + bottomInset))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = Color.White,
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 6.dp),
    )
}

@Composable
private fun RecentShelf(
    recents: List<AppEntry>,
    repository: AppRepository,
    epoch: Int,
    highlight: MutableState<AppEntry?>,
    onLaunch: (AppEntry) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("Recent")
        Box(
            Modifier
                .fillMaxWidth()
                .glass(RoundedCornerShape(30.dp))
                .padding(vertical = 18.dp)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(recents, key = { it.key }) { app ->
                    AppTile(
                        app = app,
                        repository = repository,
                        epoch = epoch,
                        isDragged = false,
                        dragTranslation = { Offset.Zero },
                        highlight = highlight,
                        canClick = { true },
                        onClick = { onLaunch(app) },
                        modifier = Modifier.width(112.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppTile(
    app: AppEntry,
    repository: AppRepository,
    epoch: Int,
    isDragged: Boolean,
    dragTranslation: () -> Offset,
    highlight: MutableState<AppEntry?>,
    canClick: () -> Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val active = pressed || isDragged

    val scale by animateFloatAsState(
        targetValue = if (active) 1.14f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 380f),
        label = "tileScale",
    )
    val lift by animateDpAsState(if (active) 26.dp else 6.dp, label = "tileLift")

    val icon by produceState<AppIcon?>(repository.cachedIcon(app), app.key, epoch) {
        value = withContext(Dispatchers.Default) { repository.icon(app) }
    }

    LaunchedEffect(active) {
        if (active) highlight.value = app
    }

    val shape = RoundedCornerShape(percent = 22)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val t = dragTranslation()
                translationX = t.x
                translationY = t.y
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = interaction, indication = null) {
                if (canClick()) onClick()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth(0.72f)
                .aspectRatio(1f)
                .shadow(
                    elevation = lift,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.4f),
                    spotColor = Color.Black.copy(alpha = 0.55f),
                )
                .clip(shape)
                .background(Color(0x33FFFFFF))
        ) {
            icon?.let {
                Image(
                    bitmap = it.image,
                    contentDescription = app.label,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            // soft specular sheen across the top of the icon
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent)))
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .border(0.6.dp, Color.White.copy(alpha = 0.28f), shape)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            app.label,
            color = Color.White.copy(alpha = if (active) 1f else 0.82f),
            fontSize = 13.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Settings overlay
// ---------------------------------------------------------------------------------------------

@Composable
private fun SettingsOverlay(
    visible: Boolean,
    isDefault: Boolean,
    glass: Float,
    onGlassChange: (Float) -> Unit,
    onGlassFinished: () -> Unit,
    onSetDefault: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onResetLayout: () -> Unit,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(180)),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .pointerInput(Unit) { detectTapGestures { onDismiss() } },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .safeDrawingPadding()
                    .padding(20.dp)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .glass(RoundedCornerShape(32.dp), elevation = 24.dp, base = Color(0xCC0B0B14))
                    .pointerInput(Unit) { detectTapGestures { } }
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text("Launcher", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)

                SettingRow(
                    title = "Default launcher",
                    subtitle = if (isDefault) "Glass TV is your home screen." else "Pressing Home opens another launcher.",
                    action = if (isDefault) "Change" else "Set default",
                    onAction = onSetDefault,
                )

                Column {
                    Text(
                        "Liquid Glass intensity  ${(glass * 100).roundToInt()}%",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Slider(
                        value = glass,
                        onValueChange = onGlassChange,
                        onValueChangeFinished = onGlassFinished,
                        valueRange = 0.4f..1.6f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                        ),
                    )
                }

                SettingRow(
                    title = "App layout",
                    subtitle = "Long-press and drag icons to rearrange. Reset to A–Z order.",
                    action = "Reset",
                    onAction = onResetLayout,
                )

                SettingRow(
                    title = "Android settings",
                    subtitle = "Open the system Settings app.",
                    action = "Open",
                    onAction = onOpenSystemSettings,
                )

                Text(
                    "Glass TV Launcher 0.1 (Stage 1). An independent project, not affiliated with or endorsed by Apple.",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                )

                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    GlassButton("Done", onDismiss)
                }
            }
        }
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String, action: String, onAction: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
        }
        Spacer(Modifier.width(12.dp))
        GlassButton(action, onAction)
    }
}

@Composable
private fun GlassButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .glass(CircleShape, elevation = 4.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}
