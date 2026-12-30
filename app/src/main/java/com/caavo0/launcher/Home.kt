package com.caavo0.launcher

import android.graphics.Rect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex

class HomeActions(
    val launch: (App, Rect?) -> Unit,
    val menu: (App, Rect?) -> Unit,
    val openFolder: (String) -> Unit,
    val move: (from: String, to: String, merge: Boolean) -> Unit,
    val openSettings: () -> Unit,
    val dragDrawer: (Float) -> Unit,
    val releaseDrawer: () -> Unit,
    val openDrawer: () -> Unit,
    val setDefault: () -> Unit,
    val openHidden: () -> Unit
)

@Composable
fun Home(
    layout: Layout,
    apps: Map<String, App>,
    settings: Settings,
    isDefault: Boolean,
    actions: HomeActions
) {
    val act by rememberUpdatedState(actions)
    val haptics = LocalHapticFeedback.current
    Column(
        Modifier
            .fillMaxSize()
            // Iki parmakla yukari: gizli uygulamalar. Ilk gecisten tuketildigi icin ikonlar tepki vermez.
            .pointerInput(Unit) {
                val threshold = 80.dp.toPx()
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var travelled = 0f
                    var opened = false
                    var twoFingers = false
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.count { it.pressed } >= 2) {
                            twoFingers = true
                            travelled += event.calculatePan().y
                            if (!opened && travelled < -threshold) {
                                opened = true
                                act.openHidden()
                            }
                        }
                        if (twoFingers) event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = { act.releaseDrawer() },
                    onDragCancel = { act.releaseDrawer() }
                ) { _, amount -> act.dragDrawer(amount) }
            }
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    act.openSettings()
                })
            }
            .safeDrawingPadding()
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val cellHeight = settings.iconSize + if (settings.labels) 36f else 18f
            val widgets = settings.clockSize * 1.25f + 132f + if (settings.calendar) 94f else 0f
            val firstRows = ((maxHeight.value - widgets - 12f) / cellHeight).toInt().coerceAtLeast(1)
            val rows = ((maxHeight.value - 24f) / cellHeight).toInt().coerceAtLeast(1)
            val pages = remember(layout.home, settings.columns, firstRows, rows) {
                val first = layout.home.take(firstRows * settings.columns)
                listOf(first) + layout.home.drop(first.size).chunked(rows * settings.columns)
            }
            val pager = rememberPagerState { pages.size }
            Column(Modifier.fillMaxSize()) {
                HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
                    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                        if (page == 0) {
                            Spacer(Modifier.height(12.dp))
                            ClockWidget(settings)
                            if (settings.calendar) {
                                Spacer(Modifier.height(10.dp))
                                CalendarWidget()
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Uygulama ara",
                                color = Mist, fontSize = 15.sp,
                                modifier = Modifier.fillMaxWidth()
                                    .press(onClick = { act.openDrawer() })
                                    .glass(24.dp)
                                    .padding(horizontal = 20.dp, vertical = 13.dp)
                            )
                            // Bos kalan yuksekligi ikonlarin ustune ve altina esit dagit.
                            Spacer(Modifier.weight(1f))
                        } else {
                            Spacer(Modifier.height(16.dp))
                        }
                        HomeGrid(pages.getOrElse(page) { emptyList() }, apps, settings, cellHeight, act)
                        if (page == 0) Spacer(Modifier.weight(1f))
                    }
                }
                if (pages.size > 1) {
                    Row(Modifier.align(Alignment.CenterHorizontally).padding(8.dp)) {
                        repeat(pages.size) { i ->
                            Box(
                                Modifier.padding(horizontal = 3.dp)
                                    .height(6.dp).width(if (i == pager.currentPage) 18.dp else 6.dp)
                                    .background(Color.White.copy(alpha = if (i == pager.currentPage) 0.9f else 0.4f), CircleShape)
                            )
                        }
                    }
                }
            }
        }

        if (!isDefault) {
            Text(
                "Varsayılan launcher yap",
                color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .press(onClick = { act.setDefault() })
                    .glass(20.dp)
                    .padding(horizontal = 18.dp, vertical = 9.dp)
            )
        }
        Box(
            Modifier.align(Alignment.CenterHorizontally)
                .press(onClick = { act.openDrawer() })
                .padding(horizontal = 40.dp, vertical = 10.dp)
                .size(width = 36.dp, height = 4.dp)
                .background(Color.White.copy(alpha = 0.6f), CircleShape)
        )
        Dock(layout.dock.mapNotNull { apps[it] }, settings, act)
    }
}

@Composable
private fun Dock(apps: List<App>, settings: Settings, actions: HomeActions) {
    val panel = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
    Row(
        (if (settings.dockPanel) panel.glass((settings.iconSize * settings.corner + 16f).dp) else panel)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        apps.forEach { app ->
            AppIcon(
                app, settings,
                modifier = Modifier.press(onClick = { actions.launch(app, it) }, onLongClick = { actions.menu(app, it) })
            )
        }
        if (apps.isEmpty()) Text("Uygulamaya basılı tutup dock'a ekle", color = Mist, fontSize = 13.sp)
    }
}

/** Basili tutup birak: menu. Surukle: tasi; baska ikonun ortasina birak: klasor. */
@Composable
private fun HomeGrid(
    items: List<Item>,
    apps: Map<String, App>,
    settings: Settings,
    cellHeight: Float,
    actions: HomeActions
) {
    val bounds = remember { HashMap<String, androidx.compose.ui.geometry.Rect>() }
    Column {
        items.chunked(settings.columns).forEach { row ->
            Row(Modifier.fillMaxWidth().zIndex(1f)) {
                row.forEach { item ->
                    Box(Modifier.weight(1f).height(cellHeight.dp), contentAlignment = Alignment.TopCenter) {
                        Cell(item, apps, settings, bounds, items, actions)
                    }
                }
                repeat(settings.columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Cell(
    item: Item,
    apps: Map<String, App>,
    settings: Settings,
    bounds: HashMap<String, androidx.compose.ui.geometry.Rect>,
    items: List<Item>,
    actions: HomeActions
) {
    var drag by remember(item.id) { mutableStateOf(Offset.Zero) }
    var dragging by remember(item.id) { mutableStateOf(false) }
    val lift by animateFloatAsState(if (dragging) 1.15f else 1f, label = "lift")
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(item)
    val siblings by rememberUpdatedState(items)
    val act by rememberUpdatedState(actions)
    val all by rememberUpdatedState(apps)

    fun own() = bounds[current.id]

    fun drop() {
        val from = own() ?: return
        if (drag.getDistance() < 24f) {
            val app = (current as? Item.Shortcut)?.let { all[it.key] }
            if (app != null) act.menu(app, from.toAndroid()) else act.openFolder(current.id)
            return
        }
        val point = from.center + drag
        val target = siblings.firstOrNull { it.id != current.id && bounds[it.id]?.contains(point) == true } ?: return
        val rect = bounds.getValue(target.id)
        val centered = (point - rect.center).getDistance() < rect.width * 0.3f
        act.move(current.id, target.id, centered && current is Item.Shortcut)
    }

    Box(
        Modifier
            .zIndex(if (dragging) 10f else 0f)
            .onGloballyPositioned { if (!dragging) bounds[item.id] = it.boundsInRoot() }
            .graphicsLayer {
                translationX = drag.x
                translationY = drag.y
                scaleX = lift
                scaleY = lift
            }
            .pointerInput(item.id) {
                detectTapGestures(
                    onTap = {
                        val app = (current as? Item.Shortcut)?.let { all[it.key] }
                        if (app != null) act.launch(app, own()?.toAndroid()) else act.openFolder(current.id)
                    }
                )
            }
            .pointerInput(item.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        dragging = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDragEnd = {
                        drop()
                        dragging = false
                        drag = Offset.Zero
                    },
                    onDragCancel = {
                        dragging = false
                        drag = Offset.Zero
                    }
                ) { change, amount ->
                    change.consume()
                    drag += amount
                }
            }
    ) {
        when (item) {
            is Item.Shortcut -> apps[item.key]?.let { AppCell(it, settings, settings.labels) }
            is Item.Folder -> FolderTile(item, apps, settings)
        }
    }
}

@Composable
private fun FolderTile(folder: Item.Folder, apps: Map<String, App>, settings: Settings) {
    val size = settings.iconSize
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.size(size.dp)
                .glass((size * settings.corner).dp, color = accents.getOrElse(folder.color) { accents[0] })
                .padding((size * 0.1f).dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            folder.keys.mapNotNull { apps[it] }.take(4).chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    pair.forEach { AppIcon(it, settings.copy(glassIcons = false, glass = GlassMode.GLASS), size * 0.36f) }
                }
            }
        }
        if (settings.labels) {
            Text(folder.name, style = labelStyle, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        }
    }
}
