package com.caavo0.launcher

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun Home(
    dockApps: List<App>,
    showSetDefault: Boolean,
    onSetDefault: () -> Unit,
    onLaunch: (App) -> Unit,
    onOpenDrawer: () -> Unit
) {
    var drag by remember { mutableFloatStateOf(0f) }
    val openDrawer by rememberUpdatedState(onOpenDrawer)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { drag = 0f },
                    onDragEnd = { if (drag < -100f) openDrawer() }
                ) { _, amount -> drag += amount }
            }
            .safeDrawingPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(48.dp))
        Clock()
        if (showSetDefault) {
            TextButton(onClick = onSetDefault) { Text("Varsayılan yap", color = Color.White) }
        }
        Spacer(Modifier.weight(1f))
        Text("Yukarı kaydır", color = Color.DarkGray, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            dockApps.forEach { app ->
                AppItem(app, showLabel = false, onClick = { onLaunch(app) })
            }
        }
    }
}

// Saat ayri: her guncellemede butun ana ekran yeniden cizilmesin.
@Composable
private fun Clock() {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000 - System.currentTimeMillis() % 1000)
        }
    }
    val time = format("HH:mm", now)
    val date = format("d MMMM EEEE", now)
    Text(time, color = Color.White, fontSize = 80.sp, fontWeight = FontWeight.Thin)
    Text(date, color = Color.Gray, fontSize = 18.sp)
}

@Composable
fun Drawer(
    apps: List<App>,
    onLaunch: (App) -> Unit,
    onToggleDock: (App) -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val shown = remember(apps, query) { apps.filter { it.label.contains(query.trim(), ignoreCase = true) } }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Uygulama ara") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { shown.firstOrNull()?.let(onLaunch) }),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onClose) { Text("Kapat", color = Color.White) }
        }
        LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.padding(top = 12.dp)) {
            items(shown, key = { it.key }) { app ->
                AppItem(app, showLabel = true, onClick = { onLaunch(app) }, onLongClick = { onToggleDock(app) })
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppItem(
    app: App,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(app.icon, contentDescription = app.label, modifier = Modifier.size(52.dp))
        if (showLabel) {
            Text(
                app.label,
                color = Color.White,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

private fun format(pattern: String, date: Date): String =
    SimpleDateFormat(pattern, Locale.getDefault()).format(date)
