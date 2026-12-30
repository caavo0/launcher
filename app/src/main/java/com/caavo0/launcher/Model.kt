package com.caavo0.launcher

import android.content.ComponentName
import androidx.compose.ui.graphics.ImageBitmap

data class App(
    val label: String,
    val component: ComponentName,
    val icon: ImageBitmap,
    val mono: ImageBitmap?
) {
    val key: String get() = component.flattenToString()
    val packageName: String get() = component.packageName
}

/** Ana ekrandaki bir hucre: tek uygulama ya da klasor. */
sealed interface Item {
    val id: String

    data class Shortcut(val key: String) : Item {
        override val id get() = key
    }

    data class Folder(
        override val id: String,
        val name: String,
        val color: Int,
        val keys: List<String>
    ) : Item
}

enum class GlassMode(val title: String) { GLASS("Silk Glass"), BLUR("Silk Blur"), TINT("Silk Tint") }

data class Settings(
    val glass: GlassMode = GlassMode.GLASS,
    val wallpaper: Int = 0,
    val accent: Int = 0,
    val clockSize: Float = 76f,
    val iconSize: Float = 58f,
    val corner: Float = 0.28f,
    val columns: Int = 4,
    val labels: Boolean = true,
    val calendar: Boolean = true,
    val dockPanel: Boolean = true,
    val glassIcons: Boolean = false,
    val animations: Boolean = true,
    val fps: Boolean = false
)

data class Layout(val home: List<Item>, val dock: List<String>)

const val MAX_DOCK = 5
