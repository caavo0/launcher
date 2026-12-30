package com.caavo0.launcher

import android.graphics.Rect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Drawer(
    apps: List<App>,
    settings: Settings,
    pull: NestedScrollConnection,
    launch: (App, Rect?) -> Unit,
    menu: (App, Rect?) -> Unit,
    openSettings: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val shown = remember(apps, query) { apps.filter { it.label.contains(query.trim(), ignoreCase = true) } }
    val state = rememberLazyGridState()
    LaunchedEffect(query) { state.scrollToItem(0) }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 17.sp),
            cursorBrush = SolidColor(LocalGlass.current.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { shown.firstOrNull()?.let { launch(it, null) } }),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { field ->
                Box(Modifier.glass(28.dp).padding(horizontal = 22.dp, vertical = 16.dp)) {
                    if (query.isEmpty()) Text("Uygulama ara", color = Mist, fontSize = 17.sp)
                    field()
                }
            }
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(settings.columns),
            state = state,
            contentPadding = PaddingValues(top = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.weight(1f).nestedScroll(pull)
        ) {
            items(shown, key = { it.key }) { app ->
                AppCell(
                    app, settings, showLabel = true,
                    modifier = Modifier.animateItem().press(onClick = { launch(app, it) }, onLongClick = { menu(app, it) })
                )
            }
        }
        Text(
            "Ayarlar",
            color = Mist, fontSize = 13.sp,
            modifier = Modifier.press(onClick = { openSettings() }).glass(18.dp).padding(horizontal = 18.dp, vertical = 8.dp)
        )
    }
}
