package com.caavo0.launcher

import android.content.pm.ShortcutInfo
import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Karartilmis arka plan; disina dokununca kapanir. */
@Composable
fun Scrim(onClose: () -> Unit, alignment: Alignment = Alignment.Center, content: @Composable () -> Unit) {
    val close by rememberUpdatedState(onClose)
    Box(
        Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
            .pointerInput(Unit) { detectTapGestures { close() } }
            .safeDrawingPadding()
            .padding(12.dp),
        contentAlignment = alignment
    ) {
        Box(Modifier.pointerInput(Unit) { detectTapGestures { } }) { content() }
    }
}

@Composable
private fun MenuRow(text: String, color: Color = Color.White, onClick: () -> Unit) {
    Text(
        text, color = color, fontSize = 15.sp,
        modifier = Modifier.fillMaxWidth().press(onClick = { onClick() }).padding(horizontal = 20.dp, vertical = 12.dp)
    )
}

class MenuActions(
    val shortcut: (ShortcutInfo) -> Unit,
    val toggleHome: () -> Unit,
    val toggleDock: () -> Unit,
    val addToFolder: (String) -> Unit,
    val newFolder: () -> Unit,
    val info: () -> Unit,
    val uninstall: () -> Unit,
    val toggleHidden: () -> Unit
)

@Composable
fun AppMenu(
    app: App,
    layout: Layout,
    settings: Settings,
    shortcuts: List<ShortcutInfo>,
    actions: MenuActions,
    hidden: Boolean,
    onClose: () -> Unit
) {
    var folders by remember { mutableStateOf(false) }
    Scrim(onClose) {
        Column(
            Modifier.widthIn(max = 280.dp).fillMaxWidth().glass(28.dp, strength = 1.6f)
                .background(Ink.copy(alpha = 0.35f))
                .heightIn(max = 520.dp).verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
        ) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                AppIcon(app, settings, 40f)
                Text(app.label, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 14.dp))
            }
            if (hidden) {
                MenuRow("Gizlemeyi kaldır") { actions.toggleHidden() }
                MenuRow("Uygulama bilgisi") { actions.info() }
                MenuRow("Kaldır", Color(0xFFFF9C9C)) { actions.uninstall() }
            } else if (folders) {
                layout.home.filterIsInstance<Item.Folder>().forEach { folder ->
                    MenuRow(folder.name) { actions.addToFolder(folder.id) }
                }
                MenuRow("+ Yeni klasör", LocalGlass.current.accent) { actions.newFolder() }
            } else {
                shortcuts.forEach { s ->
                    MenuRow(s.shortLabel?.toString().orEmpty(), LocalGlass.current.accent) { actions.shortcut(s) }
                }
                val onHome = layout.home.any { it.id == app.key }
                MenuRow(if (onHome) "Ana ekrandan kaldır" else "Ana ekrana ekle") { actions.toggleHome() }
                MenuRow(if (app.key in layout.dock) "Dock'tan çıkar" else "Dock'a ekle") { actions.toggleDock() }
                MenuRow("Klasöre ekle") { folders = true }
                MenuRow("Gizle") { actions.toggleHidden() }
                MenuRow("Uygulama bilgisi") { actions.info() }
                MenuRow("Kaldır", Color(0xFFFF9C9C)) { actions.uninstall() }
            }
        }
    }
}

@Composable
fun FolderView(
    folder: Item.Folder,
    apps: Map<String, App>,
    settings: Settings,
    launch: (App, Rect?) -> Unit,
    change: (Item.Folder) -> Unit,
    delete: () -> Unit,
    onClose: () -> Unit
) {
    var editing by remember { mutableStateOf(false) }
    Scrim(onClose) {
        Column(
            Modifier.fillMaxWidth()
                .glass(36.dp, strength = 1.4f, color = accents.getOrElse(folder.color) { accents[0] })
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BasicTextField(
                value = folder.name,
                onValueChange = { change(folder.copy(name = it.take(24))) },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp)
            )
            folder.keys.mapNotNull { apps[it] }.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                    row.forEach { app ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            AppCell(app, settings, true, Modifier.press(onClick = { launch(app, it) }))
                            if (editing) {
                                Text(
                                    "çıkar", color = Color(0xFFFFB0B0), fontSize = 12.sp,
                                    modifier = Modifier.press(onClick = { change(folder.copy(keys = folder.keys - app.key)) }).padding(6.dp)
                                )
                            }
                        }
                    }
                    repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                }
            }
            if (editing) {
                Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    accents.forEachIndexed { i, color ->
                        Box(Modifier.press(onClick = { change(folder.copy(color = i)) }).size(if (i == folder.color) 34.dp else 26.dp).background(color, CircleShape))
                    }
                }
                Text("Klasörü sil", color = Color(0xFFFFB0B0), modifier = Modifier.press(onClick = { delete() }).padding(10.dp))
            }
            Text(
                if (editing) "Bitti" else "Düzenle", color = Mist, fontSize = 13.sp,
                modifier = Modifier.press(onClick = { editing = !editing }).padding(8.dp)
            )
        }
    }
}

@Composable
fun HiddenView(
    apps: List<App>,
    settings: Settings,
    launch: (App, Rect?) -> Unit,
    menu: (App) -> Unit,
    onClose: () -> Unit
) {
    Scrim(onClose) {
        Column(
            Modifier.fillMaxWidth().glass(36.dp, strength = 1.4f)
                .background(Ink.copy(alpha = 0.55f))
                .heightIn(max = 560.dp).verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Gizli uygulamalar", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 18.dp))
            if (apps.isEmpty()) {
                Text("Bir uygulamaya basılı tutup Gizle'yi seç.", color = Mist, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
            apps.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                    row.forEach { app ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            AppCell(app, settings, true, Modifier.press(onClick = { launch(app, it) }, onLongClick = { menu(app) }))
                        }
                    }
                    repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
}
