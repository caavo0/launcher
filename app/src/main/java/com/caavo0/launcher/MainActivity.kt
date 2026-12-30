package com.caavo0.launcher

import android.app.KeyguardManager
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings.ACTION_HOME_SETTINGS
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var store: Store
    private lateinit var state: LauncherState
    private var packageVersion by mutableIntStateOf(0)

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            packageVersion++
        }
    }

    // Gizli uygulamalar telefonun ekran kilidiyle korunur.
    private val unlock = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == RESULT_OK) state.showHidden = true
    }

    private fun openHidden() {
        val keyguard = getSystemService(KeyguardManager::class.java)
        @Suppress("DEPRECATION")
        val intent = if (keyguard.isDeviceSecure) keyguard.createConfirmDeviceCredentialIntent("Gizli uygulamalar", null) else null
        if (intent != null) unlock.launch(intent) else state.showHidden = true
    }

    override fun onStop() {
        super.onStop()
        if (state.showHidden) {
            state.showHidden = false
            state.menu = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        store = Store(this)
        state = LauncherState(store)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, packageReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                LaunchedEffect(packageVersion) {
                    val apps = withContext(Dispatchers.IO) { loadApps(this@MainActivity) }
                    state.loaded(apps) { defaultLayout(this@MainActivity, apps, store.oldDock()) }
                }
                LaunchedEffect(state.settings.wallpaper) {
                    val flag = WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER
                    if (state.settings.wallpaper == WALLPAPER_SYSTEM) window.addFlags(flag) else window.clearFlags(flag)
                }
                LauncherRoot(state, ::askDefault, ::openHidden)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        state.isDefault = packageManager.resolveActivity(home, 0)?.activityInfo?.packageName == packageName
    }

    override fun onDestroy() {
        unregisterReceiver(packageReceiver)
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        state.closeAll()
    }

    private fun askDefault() {
        if (!state.isDefault && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roles = getSystemService(Context.ROLE_SERVICE) as RoleManager
            if (roles.isRoleAvailable(RoleManager.ROLE_HOME)) {
                @Suppress("DEPRECATION")
                startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_HOME), 1)
                return
            }
        }
        startActivity(Intent(ACTION_HOME_SETTINGS))
    }
}
