package com.caavo0.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Alttan acilan canli duzenleme paneli: degisiklik aninda arkada gorunur. */
@Composable
fun SettingsSheet(
    settings: Settings,
    change: (Settings) -> Unit,
    pickPhoto: () -> Unit,
    setDefault: () -> Unit,
    openHidden: () -> Unit,
    onClose: () -> Unit
) {
    Scrim(onClose, Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().fillMaxHeight(0.58f)
                .glass(36.dp, strength = 1.5f)
                .background(Ink.copy(alpha = 0.45f))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Ayarlar", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(
                    "Gizli uygulamalar", color = LocalGlass.current.accent, fontSize = 13.sp,
                    modifier = Modifier.press(onClick = { openHidden() }).padding(8.dp)
                )
            }

            Title("Cam efekti")
            Chips(GlassMode.entries.map { it.title }, settings.glass.ordinal) { change(settings.copy(glass = GlassMode.entries[it])) }

            Title("Duvar kâğıdı")
            val ids = presets.indices.toList() + listOf(WALLPAPER_PHOTO, WALLPAPER_SYSTEM)
            Chips(presets.map { it.name } + listOf("Galeriden", "Telefonunki (bulanıksız)"), ids.indexOf(settings.wallpaper)) {
                if (ids[it] == WALLPAPER_PHOTO) pickPhoto() else change(settings.copy(wallpaper = ids[it]))
            }

            Title("Vurgu rengi")
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                accents.forEachIndexed { i, color ->
                    Box(
                        Modifier.press(onClick = { change(settings.copy(accent = i)) }).size(34.dp)
                            .background(color, CircleShape)
                            .border(if (i == settings.accent) 3.dp else 0.dp, if (i == settings.accent) Color.White else color, CircleShape)
                    )
                }
            }

            Range("Saat boyutu", settings.clockSize, 48f..112f) { change(settings.copy(clockSize = it)) }
            Range("İkon boyutu", settings.iconSize, 44f..72f) { change(settings.copy(iconSize = it)) }
            Range("Köşe yuvarlaklığı", settings.corner, 0f..0.5f) { change(settings.copy(corner = it)) }

            Title("Sütun sayısı")
            Chips(listOf("4", "5"), settings.columns - 4) { change(settings.copy(columns = it + 4)) }

            Toggle("Uygulama adları", settings.labels) { change(settings.copy(labels = it)) }
            Toggle("Takvim kartı", settings.calendar) { change(settings.copy(calendar = it)) }
            Toggle("Dock cam paneli", settings.dockPanel) { change(settings.copy(dockPanel = it)) }
            Toggle("Cam ikonlar", settings.glassIcons) { change(settings.copy(glassIcons = it)) }
            Toggle("Animasyonlar", settings.animations) { change(settings.copy(animations = it)) }
            Toggle("FPS sayacı", settings.fps) { change(settings.copy(fps = it)) }

            Text(
                "Varsayılan ana ekran uygulamasını seç", color = LocalGlass.current.accent,
                modifier = Modifier.press(onClick = { setDefault() }).padding(vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun Title(text: String) = Text(text, color = Mist, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))

@Composable
private fun Chips(labels: List<String>, selected: Int, onPick: (Int) -> Unit) {
    val accent = LocalGlass.current.accent
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { i, label ->
            Text(
                label, fontSize = 13.sp,
                color = if (i == selected) Ink else Color.White,
                modifier = Modifier.press(onClick = { onPick(i) })
                    .background(if (i == selected) accent else Color.White.copy(alpha = 0.14f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            )
        }
    }
}

@Composable
private fun Range(title: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val accent = LocalGlass.current.accent
    Title(title)
    Slider(value, onChange, valueRange = range, colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent))
}

@Composable
private fun Toggle(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(checked, onChange, colors = SwitchDefaults.colors(checkedTrackColor = LocalGlass.current.accent, checkedThumbColor = Ink))
    }
}
