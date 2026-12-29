package com.caavo0.launcher

import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var drawerOpen by mutableStateOf(false)
    private var packageVersion by mutableIntStateOf(0)

    // Liste yalnizca uygulama yuklenip silinince yeniden okunur.
    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            packageVersion++
        }
    }
    private var isDefault by mutableStateOf(false)
    private var apps by mutableStateOf(emptyList<App>())
    private var favorites by mutableStateOf(emptyList<String>())
    private var showFps by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showFps = loadFpsVisible(this)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, packageReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Ink, surface = Ink)) {
                LaunchedEffect(packageVersion) {
                    val loaded = withContext(Dispatchers.IO) { loadApps(this@MainActivity) }
                    apps = loaded
                    favorites = loadFavorites(this@MainActivity, loaded)
                }
                BackHandler { drawerOpen = false }

                Surface(color = Ink) {
                    Box {
                        if (drawerOpen) {
                            Drawer(
                                apps = apps,
                                favorites = favorites,
                                onLaunch = { drawerOpen = false; launchApp(this@MainActivity, it) },
                                onToggleFavorite = ::toggleFavorite
                            )
                        } else {
                            Home(
                                favorites = favorites.mapNotNull { key -> apps.firstOrNull { it.key == key } },
                                showSetDefault = !isDefault,
                                onSetDefault = ::askDefault,
                                onLaunch = { launchApp(this@MainActivity, it) },
                                onOpenDrawer = { drawerOpen = true },
                                onToggleFps = {
                                    showFps = !showFps
                                    saveFpsVisible(this@MainActivity, showFps)
                                }
                            )
                        }
                        if (showFps) FpsCounter(Modifier.statusBarsPadding().padding(start = 8.dp))
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isDefault = isDefaultLauncher()
    }

    override fun onDestroy() {
        unregisterReceiver(packageReceiver)
        super.onDestroy()
    }

    // Ana ekran tusuna basilinca cekmeceyi kapat.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        drawerOpen = false
    }

    private fun toggleFavorite(app: App) {
        val message = when {
            app.key in favorites -> { favorites = favorites - app.key; "Ana ekrandan kaldırıldı" }
            favorites.size >= MAX_FAVORITES -> "Ana ekran dolu, önce birini kaldır"
            else -> { favorites = favorites + app.key; "Ana ekrana eklendi" }
        }
        saveFavorites(this, favorites)
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun isDefaultLauncher(): Boolean {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return packageManager.resolveActivity(home, 0)?.activityInfo?.packageName == packageName
    }

    private fun askDefault() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roles = getSystemService(Context.ROLE_SERVICE) as RoleManager
            if (roles.isRoleAvailable(RoleManager.ROLE_HOME)) {
                @Suppress("DEPRECATION")
                startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_HOME), 1)
                return
            }
        }
        startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
    }
}
