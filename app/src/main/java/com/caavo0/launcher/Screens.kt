package com.caavo0.launcher

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.AlarmClock
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Home(
    favorites: List<App>,
    showSetDefault: Boolean,
    onSetDefault: () -> Unit,
    onLaunch: (App) -> Unit,
    onOpenDrawer: () -> Unit,
    onToggleFps: () -> Unit
) {
    val openDrawer by rememberUpdatedState(onOpenDrawer)
    var drag by remember { mutableFloatStateOf(0f) }

    Column(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { drag = 0f },
                    onDragEnd = { if (drag < -80f) openDrawer() }
                ) { _, amount -> drag += amount }
            }
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(56.dp))
        Clock(onToggleFps)
        Spacer(Modifier.weight(1f))
        if (showSetDefault) {
            Text(
                "Varsayılan yap",
                color = Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .softClick(onClick = onSetDefault)
                    .background(Signal, CircleShape)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            )
            Spacer(Modifier.height(20.dp))
        }
        Text("⌃", color = Ash, fontSize = 20.sp, modifier = Modifier.softClick(onClick = onOpenDrawer).padding(horizontal = 24.dp))
        Spacer(Modifier.height(8.dp))
        if (favorites.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Glass, RoundedCornerShape(32.dp))
                    .border(1.dp, Edge, RoundedCornerShape(32.dp))
                    .padding(vertical = 14.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                favorites.forEach { app ->
                    Image(
                        app.icon,
                        contentDescription = app.label,
                        modifier = Modifier.softClick(onClick = { onLaunch(app) }).size(52.dp)
                    )
                }
            }
        }
    }
}

/** Dakikada bir guncellenir; saniyelik dongu yok. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Clock(onToggleFps: () -> Unit) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(Date()) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                now = Date()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        now = Date()
        onDispose { context.unregisterReceiver(receiver) }
    }

    val calendar = Calendar.getInstance().apply { time = now }
    val dayPassed = (calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)) / 1440f
    val openAlarms = {
        runCatching { context.startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS)) }
        Unit
    }

    Crossfade(format("HH:mm", now), animationSpec = tween(600), label = "clock") { time ->
        Text(
            time,
            color = Bone,
            fontSize = 88.sp,
            fontWeight = FontWeight.ExtraLight,
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier.softClick(onClick = openAlarms)
        )
    }
    Text(
        format("d MMMM, EEEE", now),
        color = Ash,
        fontSize = 17.sp,
        modifier = Modifier.softClick(onClick = {}, onLongClick = onToggleFps)
    )
    Spacer(Modifier.height(18.dp))
    // Gunun ne kadari gecti.
    Box(Modifier.width(120.dp).height(4.dp).background(Glass, CircleShape)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(dayPassed).background(Signal, CircleShape))
    }
}

@Composable
fun Drawer(
    apps: List<App>,
    favorites: List<String>,
    onLaunch: (App) -> Unit,
    onToggleFavorite: (App) -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val shown = remember(apps, query) { apps.filter { it.label.contains(query.trim(), ignoreCase = true) } }
    val state = rememberLazyGridState()
    LaunchedEffect(query) { state.scrollToItem(0) }

    // Liste en ustteyken asagi cekince cekmece kapanir.
    val close by rememberUpdatedState(onClose)
    val pullToClose = remember {
        object : NestedScrollConnection {
            var pulled = 0f
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0) pulled += available.y
                return Offset.Zero
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pulled > 120f) close()
                pulled = 0f
                return Velocity.Zero
            }
        }
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp)) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            state = state,
            contentPadding = PaddingValues(top = 32.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).nestedScroll(pullToClose)
        ) {
            items(shown, key = { it.key }) { app ->
                Column(
                    Modifier
                        .softClick(onClick = { onLaunch(app) }, onLongClick = { onToggleFavorite(app) })
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(app.icon, contentDescription = null, modifier = Modifier.size(56.dp))
                    Text(
                        app.label,
                        color = if (app.key in favorites) Signal else Bone,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp)
                    )
                }
            }
        }

        // Arama altta: basparmakla erisilir.
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = TextStyle(color = Bone, fontSize = 17.sp),
            cursorBrush = SolidColor(Signal),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { shown.firstOrNull()?.let(onLaunch) }),
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            decorationBox = { field ->
                Box(
                    Modifier
                        .background(Glass, CircleShape)
                        .border(1.dp, Edge, CircleShape)
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    if (query.isEmpty()) Text("Uygulama ara", color = Ash, fontSize = 17.sp)
                    field()
                }
            }
        )
    }
}

/** Dokununca hafifce kuculen, dalga efektsiz tiklama. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.softClick(onClick: () -> Unit, onLongClick: (() -> Unit)? = null): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, spring(stiffness = 500f), label = "press")
    return graphicsLayer { scaleX = scale; scaleY = scale }
        .combinedClickable(source, indication = null, onClick = onClick, onLongClick = onLongClick)
}

private fun format(pattern: String, date: Date): String =
    SimpleDateFormat(pattern, Locale.getDefault()).format(date)
