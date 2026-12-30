package com.caavo0.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Ayarlar ve ana ekran duzeni, SharedPreferences icinde. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)

    fun settings(): Settings {
        val d = Settings()
        return Settings(
            glass = GlassMode.entries.getOrElse(prefs.getInt("glass", d.glass.ordinal)) { d.glass },
            wallpaper = prefs.getInt("wallpaper", d.wallpaper),
            accent = prefs.getInt("accent", d.accent),
            clockSize = prefs.getFloat("clockSize", d.clockSize),
            iconSize = prefs.getFloat("iconSize", d.iconSize),
            corner = prefs.getFloat("corner", d.corner),
            columns = prefs.getInt("columns", d.columns),
            labels = prefs.getBoolean("labels", d.labels),
            calendar = prefs.getBoolean("calendar", d.calendar),
            dockPanel = prefs.getBoolean("dockPanel", d.dockPanel),
            glassIcons = prefs.getBoolean("glassIcons", d.glassIcons),
            animations = prefs.getBoolean("animations", d.animations),
            fps = prefs.getBoolean("showFps", d.fps)
        )
    }

    fun save(s: Settings) {
        prefs.edit()
            .putInt("glass", s.glass.ordinal).putInt("wallpaper", s.wallpaper).putInt("accent", s.accent)
            .putFloat("clockSize", s.clockSize).putFloat("iconSize", s.iconSize).putFloat("corner", s.corner)
            .putInt("columns", s.columns).putBoolean("labels", s.labels).putBoolean("calendar", s.calendar)
            .putBoolean("dockPanel", s.dockPanel).putBoolean("glassIcons", s.glassIcons)
            .putBoolean("animations", s.animations).putBoolean("showFps", s.fps)
            .apply()
    }

    fun layout(): Layout? {
        val raw = prefs.getString("layout", null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            Layout(
                home = json.getJSONArray("home").objects().map {
                    if (it.has("keys")) {
                        Item.Folder(it.getString("id"), it.getString("name"), it.getInt("color"), it.getJSONArray("keys").strings())
                    } else {
                        Item.Shortcut(it.getString("id"))
                    }
                },
                dock = json.getJSONArray("dock").strings()
            )
        }.getOrNull()
    }

    fun save(layout: Layout) {
        val home = JSONArray()
        layout.home.forEach { item ->
            val o = JSONObject().put("id", item.id)
            if (item is Item.Folder) o.put("name", item.name).put("color", item.color).put("keys", JSONArray(item.keys))
            home.put(o)
        }
        val json = JSONObject().put("home", home).put("dock", JSONArray(layout.dock))
        prefs.edit().putString("layout", json.toString()).apply()
    }

    fun hidden(): Set<String> = prefs.getStringSet("hidden", emptySet()).orEmpty().toSet()

    fun saveHidden(keys: Set<String>) = prefs.edit().putStringSet("hidden", keys).apply()

    /** Onceki surumun dock secimi. */
    fun oldDock(): List<String>? = prefs.getString("dock", null)?.split("|")

    private fun JSONArray.objects() = List(length()) { getJSONObject(it) }
    private fun JSONArray.strings() = List(length()) { getString(it) }
}
