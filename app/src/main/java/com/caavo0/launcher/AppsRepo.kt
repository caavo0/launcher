package com.caavo0.launcher

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.MediaStore
import android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
import android.view.View
import androidx.compose.ui.graphics.asImageBitmap
import java.text.Collator

private const val ICON_PX = 168

/** Uyarlanabilir ikonlarin katmanlari tam kareye cizilir; koseyi arayuz keser. */
private fun render(drawable: Drawable): Bitmap {
    val bitmap = Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    if (drawable is AdaptiveIconDrawable) {
        val extra = ICON_PX / 4
        listOfNotNull(drawable.background, drawable.foreground).forEach {
            it.setBounds(-extra, -extra, ICON_PX + extra, ICON_PX + extra)
            it.draw(canvas)
        }
    } else {
        drawable.setBounds(0, 0, ICON_PX, ICON_PX)
        drawable.draw(canvas)
    }
    return bitmap
}

private fun renderMono(drawable: Drawable): Bitmap? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || drawable !is AdaptiveIconDrawable) return null
    val mono = drawable.monochrome ?: return null
    val bitmap = Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888)
    val extra = ICON_PX / 4
    mono.setBounds(-extra, -extra, ICON_PX + extra, ICON_PX + extra)
    mono.draw(Canvas(bitmap))
    return bitmap
}

fun loadApps(context: Context): List<App> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val collator = Collator.getInstance()
    return pm.queryIntentActivities(intent, 0)
        .filter { it.activityInfo.packageName != context.packageName }
        .map {
            val drawable = it.loadIcon(pm)
            App(
                label = it.loadLabel(pm).toString().trim(),
                component = ComponentName(it.activityInfo.packageName, it.activityInfo.name),
                icon = render(drawable).asImageBitmap().also { b -> b.prepareToDraw() },
                mono = renderMono(drawable)?.asImageBitmap()
            )
        }
        .sortedWith { a, b -> collator.compare(a.label, b.label) }
}

/** Ilk kurulum: dock'a temel uygulamalar, ana ekrana bir sayfalik uygulama. */
fun defaultLayout(context: Context, apps: List<App>, oldDock: List<String>?): Layout {
    val pm = context.packageManager
    val basics = listOf(
        Intent(Intent.ACTION_DIAL),
        Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
        Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
        Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
    ).mapNotNull { intent ->
        val pkg = pm.resolveActivity(intent, 0)?.activityInfo?.packageName
        apps.firstOrNull { it.packageName == pkg }?.key
    }.distinct()
    val dock = oldDock?.filter { key -> apps.any { it.key == key } }?.takeIf { it.isNotEmpty() } ?: basics
    val home = apps.filter { it.key !in dock }.take(12).map { Item.Shortcut(it.key) }
    return Layout(home, dock.take(MAX_DOCK))
}

/** Uygulama, dokunulan ikonun oldugu yerden buyuyerek acilir. */
fun launchApp(context: Context, app: App, view: View, from: Rect?, animate: Boolean) {
    val intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setComponent(app.component)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    val options = when {
        !animate -> ActivityOptions.makeCustomAnimation(context, 0, 0)
        from != null -> ActivityOptions.makeClipRevealAnimation(view, from.left, from.top, from.width(), from.height())
        else -> null
    }
    runCatching { context.startActivity(intent, options?.toBundle()) }
}

fun appInfo(context: Context, app: App) {
    runCatching {
        context.startActivity(Intent(ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", app.packageName, null)))
    }
}

fun uninstall(context: Context, app: App) {
    runCatching { context.startActivity(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null))) }
}

/** Uygulamanin kendi kisayollari; yalnizca varsayilan launcher okuyabilir. */
fun shortcutsOf(context: Context, app: App): List<ShortcutInfo> = runCatching {
    val service = context.getSystemService(LauncherApps::class.java)
    if (!service.hasShortcutHostPermission()) return emptyList()
    val query = LauncherApps.ShortcutQuery()
        .setPackage(app.packageName)
        .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST)
    service.getShortcuts(query, Process.myUserHandle()).orEmpty().take(4)
}.getOrDefault(emptyList())

fun startShortcut(context: Context, shortcut: ShortcutInfo) {
    runCatching { context.getSystemService(LauncherApps::class.java).startShortcut(shortcut, null, null) }
}
