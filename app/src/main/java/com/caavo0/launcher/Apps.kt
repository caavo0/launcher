package com.caavo0.launcher

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import android.provider.MediaStore
import java.text.Collator

// Ikonlar arka planda bir kez hazirlanir, kaydirirken is yapilmaz.
data class App(val label: String, val component: ComponentName, val icon: ImageBitmap) {
    val key: String get() = component.flattenToString()
}

fun loadApps(context: Context): List<App> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val collator = Collator.getInstance()
    return pm.queryIntentActivities(intent, 0)
        .filter { it.activityInfo.packageName != context.packageName }
        .map {
            App(
                label = it.loadLabel(pm).toString().trim(),
                component = ComponentName(it.activityInfo.packageName, it.activityInfo.name),
                icon = it.loadIcon(pm).toBitmap(144, 144).asImageBitmap().also { img -> img.prepareToDraw() }
            )
        }
        .sortedWith { a, b -> collator.compare(a.label, b.label) }
}

fun launchApp(context: Context, app: App) {
    val intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setComponent(app.component)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    val fade = ActivityOptions.makeCustomAnimation(context, android.R.anim.fade_in, android.R.anim.fade_out)
    runCatching { context.startActivity(intent, fade.toBundle()) }
}

private const val PREFS = "launcher"
private const val DOCK = "dock"
private const val FPS = "fps"
const val MAX_FAVORITES = 5

fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

fun loadFpsVisible(context: Context) = prefs(context).getBoolean(FPS, true)

fun saveFpsVisible(context: Context, visible: Boolean) =
    prefs(context).edit().putBoolean(FPS, visible).apply()

/** Kayitli favoriler; yoksa telefon, mesaj, tarayici ve kamera. */
fun loadFavorites(context: Context, apps: List<App>): List<String> {
    val saved = prefs(context).getString(DOCK, null)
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

fun saveFavorites(context: Context, keys: List<String>) {
    prefs(context).edit().putString(DOCK, keys.joinToString("|")).apply()
}
