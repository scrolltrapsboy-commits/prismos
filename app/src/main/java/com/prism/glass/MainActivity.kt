package com.prism.glass

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.prism.glass.engine.Engine
import com.prism.glass.service.WatchService
import com.prism.glass.ui.*
import org.osmdroid.config.Configuration

class MainActivity : ComponentActivity() {
    private val permsLauncher = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) {
        Host.resumeTick.value++
        ensureWatchService()
    }

    private fun ensureWatchService() {
        if (Build.VERSION.SDK_INT >= 31 &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) return
        try {
            val intent = Intent(this, WatchService::class.java)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
        } catch (_: SecurityException) {
            // Keep the UI available if Android denies foreground-service startup.
        } catch (_: IllegalStateException) {
            // Activity is no longer in a foreground state.
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE))
        Configuration.getInstance().userAgentValue = packageName
        Host.requestPerms = { permsLauncher.launch(it) }
        Host.openListenerSettings = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        Host.openBatterySettings = {
            try { startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))) }
            catch (_: Exception) { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
        }
        val engine = PrismApp.engine!!
        if (engine.prefs.host.isNotEmpty() && engine.prefs.code.isNotEmpty()) engine.reconnectSaved()
        ensureWatchService()
        setContent { Root(engine) }
    }

    override fun onResume() {
        super.onResume()
        Host.resumeTick.value++
        ensureWatchService()
    }

    @Composable
    fun Root(e: Engine) {
        val ctx = LocalContext.current
        val fonts = remember { loadFonts(ctx) }
        var stack by remember { mutableStateOf(listOf(if (e.prefs.onboarded) "home" else "splash")) }
        val tabs = listOf("home", "faces", "health", "explore", "settings")
        val cur = stack.last()
        fun go(r: String) { stack = stack + r }
        fun back() { if (stack.size > 1) stack = stack.dropLast(1) }
        fun tab(i: Int) { stack = listOf(tabs[i]) }
        val nv = Nv(::go, ::back, ::tab)
        BackHandler(enabled = stack.size > 1) { back() }
        CompositionLocalProvider(LocalFonts provides fonts) {
            Box(Modifier.fillMaxSize()) {
                when (cur) {
                    "splash" -> SplashScreen(e, nv) { e.prefs.onboarded = true; stack = listOf("permissions") }
                    "permissions" -> PermissionsScreen(e, nv)
                    "pairing" -> PairingScreen(e, nv)
                    "home" -> HomeScreen(e, nv)
                    "health" -> HealthScreen(e, nv)
                    "heart" -> HeartScreen(e, nv)
                    "sleep" -> SleepScreen(e, nv)
                    "activity" -> ActivityScreen(e, nv)
                    "explore" -> ExploreScreen(e, nv)
                    "weather" -> WeatherScreen(e, nv)
                    "sports" -> SportsScreen(e, nv)
                    "navhome" -> NavHomeScreen(e, nv)
                    "routemap" -> RouteMapScreen(e, nv)
                    "activenav" -> ActiveNavScreen(e, nv)
                    "navpreview" -> NavPreviewScreen(e, nv)
                    "calls" -> CallsScreen(e, nv)
                    "utilities" -> UtilitiesScreen(e, nv)
                    "notifications" -> NotificationsScreen(e, nv)
                    "quick" -> QuickSettingsScreen(e, nv)
                    "faces" -> FacesScreen(e, nv)
                    "facedetail" -> FaceDetailScreen(e, nv)
                    "facemgr" -> FaceManagerScreen(e, nv)
                    "studio" -> StudioScreen(e, nv)
                    "device" -> DeviceDashboardScreen(e, nv)
                    "devsettings" -> DeviceSettingsScreen(e, nv)
                    "settings" -> SettingsHubScreen(e, nv)
                    "profile" -> ProfileScreen(e, nv)
                    "audit" -> AuditScreen(e, nv)
                }
                val sel = tabs.indexOf(cur)
                if (sel >= 0) BottomNav(sel, ::tab, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}
