package com.caavo0.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.AlarmClock
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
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
            .padding(horizontal = 32.dp, vertical = 24.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Clock(onToggleFps)
        Spacer(Modifier.weight(1f))
        favorites.forEach { app ->
            Text(
                app.label,
                color = Bone,
                fontSize = 28.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = { onLaunch(app) })
                    .padding(vertical = 9.dp)
            )
        }
        Spacer(Modifier.height(28.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "tüm uygulamalar ↑",
                color = Ash,
                fontSize = 14.sp,
                modifier = Modifier.combinedClickable(onClick = onOpenDrawer).padding(vertical = 8.dp)
            )
            if (showSetDefault) {
                Text(
                    "varsayılan yap",
                    color = Signal,
                    fontSize = 14.sp,
                    modifier = Modifier.combinedClickable(onClick = onSetDefault).padding(vertical = 8.dp)
                )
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

    Column(Modifier.combinedClickable(onClick = openAlarms)) {
        ClockDigits(format("HH", now), Bone)
        ClockDigits(format("mm", now), Signal)
    }
    Spacer(Modifier.height(16.dp))
    Text(
        format("EEEE, d MMMM", now),
        color = Bone,
        fontSize = 17.sp,
        modifier = Modifier.combinedClickable(onClick = {}, onLongClick = onToggleFps)
    )
    Spacer(Modifier.height(10.dp))
    // Gunun ne kadari gecti.
    Box(Modifier.width(160.dp).height(2.dp).background(Ash.copy(alpha = 0.35f))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(dayPassed).background(Signal))
    }
}

@Composable
private fun ClockDigits(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text,
        style = TextStyle(
            color = color,
            fontFamily = Condensed,
            fontSize = 128.sp,
            lineHeight = 116.sp,
            fontFeatureSettings = "tnum"
        )
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Drawer(
    apps: List<App>,
    favorites: List<String>,
    onLaunch: (App) -> Unit,
    onToggleFavorite: (App) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val shown = remember(apps, query) { apps.filter { it.label.contains(query.trim(), ignoreCase = true) } }
    val letters = remember(shown) { shown.map { it.letter }.distinct() }
    val firstIndex = remember(shown) {
        letters.associateWith { letter -> shown.indexOfFirst { it.letter == letter } }
    }
    val state = rememberLazyListState()
    LaunchedEffect(query) { state.scrollToItem(0) }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(start = 32.dp, end = 8.dp)) {
        Row(Modifier.weight(1f)) {
            LazyColumn(state = state, modifier = Modifier.weight(1f).padding(top = 24.dp)) {
                items(shown.size, key = { shown[it].key }) { i ->
                    val app = shown[i]
                    val newLetter = i == 0 || shown[i - 1].letter != app.letter
                    Column {
                        if (newLetter) {
                            Text(
                                app.letter,
                                color = Signal,
                                fontFamily = Condensed,
                                fontSize = 15.sp,
                                modifier = Modifier.padding(top = 18.dp, bottom = 4.dp)
                            )
                        }
                        Text(
                            if (app.key in favorites) "${app.label}  •" else app.label,
                            color = Bone,
                            fontSize = 22.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onLaunch(app) },
                                    onLongClick = { onToggleFavorite(app) }
                                )
                                .padding(vertical = 10.dp)
                        )
                    }
                }
            }
            if (query.isEmpty()) {
                LetterIndex(letters) { letter -> firstIndex[letter]?.let { state.requestScrollToItem(it) } }
            }
        }

        // Arama altta: basparmakla erisilir.
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = TextStyle(color = Bone, fontSize = 22.sp),
            cursorBrush = SolidColor(Signal),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { shown.firstOrNull()?.let(onLaunch) }),
            modifier = Modifier.fillMaxWidth().padding(end = 24.dp),
            decorationBox = { field ->
                Column {
                    Box(Modifier.fillMaxWidth().height(2.dp).background(Signal))
                    Box(Modifier.padding(vertical = 16.dp)) {
                        if (query.isEmpty()) Text("ara", color = Ash, fontSize = 22.sp)
                        field()
                    }
                }
            }
        )
    }
}

/** Sagdaki harf seridi: dokun ya da parmagini kaydir. */
@Composable
private fun LetterIndex(letters: List<String>, onPick: (String) -> Unit) {
    val pick by rememberUpdatedState(onPick)
    val current by rememberUpdatedState(letters)

    fun at(y: Float, height: Int) {
        if (current.isEmpty() || height == 0) return
        val i = (y / height * current.size).toInt().coerceIn(0, current.lastIndex)
        pick(current[i])
    }

    Column(
        Modifier
            .fillMaxHeight()
            .padding(vertical = 40.dp)
            .width(32.dp)
            .pointerInput(Unit) { detectTapGestures { at(it.y, size.height) } }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ -> at(change.position.y, size.height) }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        letters.forEach {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(it, color = Ash, fontSize = 11.sp)
            }
        }
    }
}

private fun format(pattern: String, date: Date): String =
    SimpleDateFormat(pattern, Locale.getDefault()).format(date)
