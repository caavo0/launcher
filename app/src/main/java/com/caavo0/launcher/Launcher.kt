package com.caavo0.launcher

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Butun ekran durumu; Activity tutar. */
class LauncherState(private val store: Store) {
    var apps by mutableStateOf(emptyList<App>())
    var layout by mutableStateOf(Layout(emptyList(), emptyList()))
        private set
    var settings by mutableStateOf(store.settings())
        private set
    var isDefault by mutableStateOf(true)
    var openFolder by mutableStateOf<String?>(null)
    var menu by mutableStateOf<App?>(null)
    var editing by mutableStateOf(false)
    var hidden by mutableStateOf(store.hidden())
        private set
    var showHidden by mutableStateOf(false)
    var homePressed by mutableStateOf(0)

    fun update(value: Settings) {
        settings = value
        store.save(value)
    }

    fun update(value: Layout) {
        layout = value
        store.save(value)
    }

    fun loaded(list: List<App>, fallback: () -> Layout) {
        apps = list
        val keys = list.mapTo(HashSet()) { it.key }
        val current = store.layout() ?: fallback()
        if (list.isEmpty()) return
        // Silinen uygulamalari duzenden cikar.
        val home = current.home.mapNotNull { item ->
            when (item) {
                is Item.Shortcut -> item.takeIf { it.key in keys }
                is Item.Folder -> item.copy(keys = item.keys.filter { it in keys })
            }
        }
        update(Layout(home, current.dock.filter { it in keys }))
    }

    fun move(from: String, to: String, merge: Boolean) {
        val home = layout.home.toMutableList()
        val source = home.firstOrNull { it.id == from } ?: return
        val targetIndex = home.indexOfFirst { it.id == to }
        if (targetIndex < 0) return
        val target = home[targetIndex]
        if (merge && source is Item.Shortcut) {
            home[targetIndex] = when (target) {
                is Item.Folder -> target.copy(keys = (target.keys + source.key).distinct())
                is Item.Shortcut -> Item.Folder(newId(), "Klasör", 0, listOf(target.key, source.key))
            }
            home.remove(source)
        } else {
            home.remove(source)
            home.add(targetIndex.coerceAtMost(home.size), source)
        }
        update(layout.copy(home = home))
    }

    private fun newId() = "folder:" + System.currentTimeMillis()

    fun addToFolder(app: App, folderId: String?) {
        val home = layout.home.filter { it.id != app.key }.toMutableList()
        val index = home.indexOfFirst { it.id == folderId }
        if (index >= 0) {
            val folder = home[index] as Item.Folder
            home[index] = folder.copy(keys = (folder.keys + app.key).distinct())
        } else {
            home.add(0, Item.Folder(newId(), "Klasör", 0, listOf(app.key)))
        }
        update(layout.copy(home = home))
    }

    /** Gizlenen uygulama ana ekrandan, klasorlerden ve dock'tan da cikar. */
    fun toggleHidden(key: String) {
        hidden = if (key in hidden) hidden - key else hidden + key
        store.saveHidden(hidden)
        if (key in hidden) {
            val home = layout.home.filter { it.id != key }.map {
                if (it is Item.Folder) it.copy(keys = it.keys - key) else it
            }
            update(Layout(home, layout.dock - key))
        }
    }

    fun closeAll() {
        showHidden = false
        menu = null
        openFolder = null
        editing = false
        homePressed++
    }
}

@Composable
fun LauncherRoot(state: LauncherState, setDefault: () -> Unit, openHidden: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val settings = state.settings
    var size by remember { mutableStateOf(IntSize.Zero) }
    var wallpapers by remember { mutableStateOf<Wallpapers?>(null) }
    var photoVersion by remember { mutableStateOf(0) }

    LaunchedEffect(settings.wallpaper, size, photoVersion) {
        if (size.width == 0) return@LaunchedEffect
        wallpapers = if (settings.wallpaper == WALLPAPER_SYSTEM) null else withContext(Dispatchers.Default) {
            buildWallpapers(context, settings.wallpaper, size.width, size.height)
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            if (withContext(Dispatchers.IO) { savePhoto(context, uri) }) {
                state.update(state.settings.copy(wallpaper = WALLPAPER_PHOTO))
                photoVersion++
            } else {
                Toast.makeText(context, "Fotoğraf açılamadı", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Cekmece 0..1 arasinda parmagi takip eder.
    val drawer = remember { Animatable(0f) }
    val drawerVisible by remember { derivedStateOf { drawer.value > 0.001f } }
    fun settle(open: Boolean) {
        if (!open) focus.clearFocus()
        scope.launch {
            drawer.animateTo(if (open) 1f else 0f, if (state.settings.animations) spring(0.86f, 320f) else snap())
        }
    }
    fun drag(pixels: Float) {
        if (size.height > 0) scope.launch { drawer.snapTo((drawer.value - pixels / (size.height * 0.6f)).coerceIn(0f, 1f)) }
    }

    val pull = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0 && drawer.value < 1f) {
                    drag(available.y)
                    return available
                }
                return Offset.Zero
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0) {
                    drag(available.y)
                    return available
                }
                return Offset.Zero
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (drawer.value >= 1f) return Velocity.Zero
                settle(drawer.value > 0.75f && available.y < 800f)
                return available
            }
        }
    }

    LaunchedEffect(state.homePressed) { if (state.homePressed > 0) settle(false) }
    BackHandler {
        when {
            state.menu != null -> state.menu = null
            state.openFolder != null -> state.openFolder = null
            state.editing -> state.editing = false
            state.showHidden -> state.showHidden = false
            else -> settle(false)
        }
    }

    val apps = remember(state.apps) { state.apps.associateBy { it.key } }
    val launch = { app: App, from: android.graphics.Rect? ->
        launchApp(context, app, view, from, state.settings.animations)
    }
    val actions = HomeActions(
        launch = launch,
        menu = { app, _ -> state.menu = app },
        openFolder = { state.openFolder = it },
        move = state::move,
        openSettings = { state.editing = true },
        dragDrawer = { drag(it) },
        releaseDrawer = { if (drawer.value > 0f) settle(drawer.value > 0.18f) },
        openDrawer = { settle(true) },
        setDefault = setDefault,
        openHidden = openHidden
    )

    val style = GlassStyle(settings.glass, accents.getOrElse(settings.accent) { accents[0] }, wallpapers)
    CompositionLocalProvider(LocalGlass provides style) {
        Box(Modifier.fillMaxSize().onSizeChanged { size = it }) {
            wallpapers?.let { Image(it.sharp, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }

            Box(Modifier.fillMaxSize().graphicsLayer {
                val p = drawer.value
                alpha = (1f - p * 1.6f).coerceIn(0f, 1f)
                scaleX = 1f - 0.06f * p
                scaleY = 1f - 0.06f * p
            }) {
                Home(state.layout, apps, settings, state.isDefault, actions)
            }

            if (drawerVisible) {
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = drawer.value }) {
                    val blurred = wallpapers?.blurred
                    if (blurred != null) Image(blurred, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                    Box(Modifier.fillMaxSize().background(Ink.copy(alpha = if (blurred != null) 0.38f else 0.8f)))
                }
                Box(Modifier.fillMaxSize().graphicsLayer {
                    translationY = (1f - drawer.value) * this.size.height * 0.25f
                    alpha = drawer.value
                }) {
                    Drawer(state.apps.filter { it.key !in state.hidden }, settings, pull, launch, { app, _ -> state.menu = app }, { state.editing = true })
                }
            }

            val time = if (settings.animations) 260 else 0
            val enter = if (time == 0) EnterTransition.None else
                fadeIn(tween(time)) + scaleIn(tween(time, easing = FastOutSlowInEasing), initialScale = 0.82f)
            val exit = if (time == 0) ExitTransition.None else
                fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0.86f)

            val folder = state.layout.home.filterIsInstance<Item.Folder>().firstOrNull { it.id == state.openFolder }
            val lastFolder = rememberLast(folder)
            AnimatedVisibility(folder != null, enter = enter, exit = exit) {
                lastFolder?.let { f ->
                    FolderView(
                        f, apps, settings, launch,
                        change = { new -> state.update(state.layout.copy(home = state.layout.home.map { if (it.id == new.id) new else it })) },
                        delete = {
                            state.openFolder = null
                            state.update(state.layout.copy(home = state.layout.home.flatMap { item ->
                                if (item.id == f.id) f.keys.map { Item.Shortcut(it) }.filter { s -> state.layout.home.none { it.id == s.id } }
                                else listOf(item)
                            }))
                        },
                        onClose = { state.openFolder = null }
                    )
                }
            }

            AnimatedVisibility(state.showHidden, enter = enter, exit = exit) {
                HiddenView(
                    state.apps.filter { it.key in state.hidden }, settings,
                    launch = { app, from -> state.showHidden = false; launch(app, from) },
                    menu = { state.menu = it },
                    onClose = { state.showHidden = false }
                )
            }

            val lastMenu = rememberLast(state.menu)
            AnimatedVisibility(state.menu != null, enter = enter, exit = exit) {
                lastMenu?.let { app ->
                    val shortcuts = remember(app) { shortcutsOf(context, app) }
                    val layout = state.layout
                    fun done() { state.menu = null }
                    AppMenu(app, layout, settings, shortcuts, MenuActions(
                        shortcut = { startShortcut(context, it); done() },
                        toggleHome = {
                            val without = layout.home.filter { it.id != app.key }
                            state.update(layout.copy(home = if (without.size < layout.home.size) without else layout.home + Item.Shortcut(app.key)))
                            done()
                        },
                        toggleDock = {
                            when {
                                app.key in layout.dock -> state.update(layout.copy(dock = layout.dock - app.key))
                                layout.dock.size >= MAX_DOCK -> Toast.makeText(context, "Dock dolu", Toast.LENGTH_SHORT).show()
                                else -> state.update(layout.copy(dock = layout.dock + app.key))
                            }
                            done()
                        },
                        addToFolder = { state.addToFolder(app, it); done() },
                        newFolder = { state.addToFolder(app, null); done() },
                        info = { appInfo(context, app); done() },
                        uninstall = { uninstall(context, app); done() },
                        toggleHidden = { state.toggleHidden(app.key); done() }
                    ), hidden = app.key in state.hidden, onClose = ::done)
                }
            }

            AnimatedVisibility(
                state.editing,
                enter = if (time == 0) EnterTransition.None else fadeIn(tween(time)) + slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 3 },
                exit = if (time == 0) ExitTransition.None else fadeOut(tween(200)) + slideOutVertically(tween(220)) { it / 3 }
            ) {
                SettingsSheet(
                    settings, state::update,
                    pickPhoto = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    setDefault = setDefault,
                    openHidden = { state.editing = false; openHidden() },
                    onClose = { state.editing = false }
                )
            }

            if (settings.fps) FpsCounter(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(start = 8.dp))
        }
    }
}

/** Kapanis animasyonu surerken son icerigi tutar. */
@Composable
private fun <T : Any> rememberLast(value: T?): T? {
    val holder = remember { arrayOfNulls<Any>(1) }
    if (value != null) holder[0] = value
    @Suppress("UNCHECKED_CAST")
    return holder[0] as T?
}
