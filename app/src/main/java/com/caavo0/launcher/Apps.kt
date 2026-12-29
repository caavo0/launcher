package com.caavo0.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

data class App(val label: String, val component: ComponentName, val icon: ImageBitmap) {
    val key: String get() = component.flattenToString()
}

fun loadApps(context: Context): List<App> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .filter { it.activityInfo.packageName != context.packageName }
        .map {
            App(
                label = it.loadLabel(pm).toString(),
                component = ComponentName(it.activityInfo.packageName, it.activityInfo.name),
                icon = it.loadIcon(pm).toBitmap(128, 128).asImageBitmap().also { img -> img.prepareToDraw() }
            )
        }
        .sortedBy { it.label.lowercase() }
}

fun launchApp(context: Context, app: App) {
    val intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setComponent(app.component)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    runCatching { context.startActivity(intent) }
}

private const val PREFS = "launcher"
private const val DOCK = "dock"
const val DOCK_SIZE = 4

/** Kayitli dock; yoksa telefon, mesaj, tarayici ve kamera. */
fun loadDock(context: Context, apps: List<App>): List<String> {
    val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(DOCK, null)
    if (saved != null) return saved.split("|").filter { key -> apps.any { it.key == key } }

    val pm = context.packageManager
    return listOf(
        Intent(Intent.ACTION_DIAL),
        Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
        Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
        Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
    ).mapNotNull { intent ->
        val pkg = pm.resolveActivity(intent, 0)?.activityInfo?.packageName
        apps.firstOrNull { it.component.packageName == pkg }?.key
    }.distinct()
}

fun saveDock(context: Context, keys: List<String>) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .edit().putString(DOCK, keys.joinToString("|")).apply()
}
