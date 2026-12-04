package com.prism.glass.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import com.prism.glass.engine.Engine
import com.prism.glass.link.LinkState

@Composable
fun TextBox(value: String, hint: String, onChange: (String) -> Unit, number: Boolean = false, modifier: Modifier = Modifier) {
    val f = LocalFonts.current
    Box(modifier.fillMaxWidth().clip(CircleShape).background(P.White.copy(alpha = 0.92f)).padding(horizontal = 18.dp, vertical = 12.dp)) {
        if (value.isEmpty()) Tx(hint, T.Body, P.OnSurfaceVariant)
        BasicTextField(value, onChange, singleLine = true, textStyle = TextStyle(color = P.Navy, fontFamily = f.body),
            cursorBrush = SolidColor(P.Navy), keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text), modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun faceAsset(file: String): androidx.compose.ui.graphics.ImageBitmap? {
    val ctx = LocalContext.current
    return remember(file) {
        try {
            android.graphics.BitmapFactory.decodeStream(ctx.assets.open(file))?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}

// ---------------------------------------------------------------- Splash / Welcome
@Composable
fun SplashScreen(e: Engine, nv: Nv, done: () -> Unit) {
    var page by remember { mutableStateOf(0) }
    val st by e.state.collectAsState()
    val hl = listOf(
        Triple("Your Watch.", "Your Style. Your Control.", "Built exclusively for PRISM OS. Link your phone, customize 40 watch faces, and track your day."),
        Triple("Live data.", "Weather, scores, maps.", "Weather, sports scores and turn-by-turn navigation reach PRISM OS automatically, no taps needed."),
        Triple("Full control.", "Brightness and more.", "Tap the live watch screen, change brightness, quick settings and alarms from your phone.")
    )
    val h = hl[page]
    val img = faceAsset("faces/face_03.png")
    Screen("PRISM CONNECT", "PRISM OS") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconCircle("watch", 40.dp, P.Accent, P.OnAccent)
                Column { Tx("PRISM CONNECT", T.Title); Tx("PRISM OS link", T.Mono, P.Accent) }
            }
            Tx("Skip", T.Label, P.White, Modifier.clip(CircleShape).background(P.Navy.copy(alpha = 0.35f)).clickable { done() }.padding(horizontal = 12.dp, vertical = 6.dp))
        }
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Tx("PRISM OS ECOSYSTEM", T.Mono, P.Accent); Tx("0${page + 1} / 03", T.Mono, P.White)
            }
            Box(Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(24.dp)).background(P.SlateTop.copy(alpha = 0.4f)), contentAlignment = Alignment.Center) {
                if (img != null) Image(img, "Watch face", Modifier.height(210.dp), contentScale = ContentScale.Fit)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Tx("PRISM OS simulator", T.Body); MonoTag("410×502")
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { Tx(h.first, T.Display); Tx(h.second, T.Display, P.Accent) }
        Tx(h.third, T.Body, P.White.copy(alpha = 0.9f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Next highlight", false, { page = (page + 1) % 3 }, "arrow_forward")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WhiteCard(Modifier.weight(1f), pad = 12.dp) { IconCircle("palette"); Tx("40 Faces", T.Title, P.Navy); Tx("14 layouts", T.BodySm, P.OnSurfaceVariant) }
            WhiteCard(Modifier.weight(1f), pad = 12.dp) { IconCircle("wifi"); Tx("PRISM link", T.Title, P.Navy); Tx("Wi-Fi", T.BodySm, P.OnSurfaceVariant) }
            WhiteCard(Modifier.weight(1f), pad = 12.dp) { IconCircle("favorite"); Tx("Health", T.Title, P.Navy); Tx("Steps, HR, SpO2", T.BodySm, P.OnSurfaceVariant) }
        }
        PillBtn("Get Started", { done() }, B.Accent, modifier = Modifier.fillMaxWidth(), trailingIcon = "arrow_forward")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Tx("Already paired? ", T.BodySm, P.White.copy(alpha = 0.85f))
            Tx(if (st == LinkState.CONNECTED) "Connected" else "Reconnect", T.BodySm, P.Accent, Modifier.clip(CircleShape).clickable { e.reconnectSaved(); done() }.padding(4.dp))
        }
        if (e.prefs.host.isNotEmpty()) PillBtn("Reconnect ${e.prefs.host}", { e.reconnectSaved(); done() }, B.Ghost, modifier = Modifier.fillMaxWidth())
    }
}

// ---------------------------------------------------------------- Permissions
private fun granted(ctx: Context, p: String) = ctx.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

@Composable
fun PermissionsScreen(e: Engine, nv: Nv) {
    val ctx = LocalContext.current
    val tick = Host.resumeTick.value
    val listener = remember(tick) { androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName) }
    val loc = remember(tick) { granted(ctx, Manifest.permission.ACCESS_FINE_LOCATION) }
    val act = remember(tick) { Build.VERSION.SDK_INT < 29 || granted(ctx, Manifest.permission.ACTIVITY_RECOGNITION) }
    val post = remember(tick) { Build.VERSION.SDK_INT < 33 || granted(ctx, Manifest.permission.POST_NOTIFICATIONS) }
    val bg = remember(tick) { (ctx.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(ctx.packageName) }
    data class Perm(val icon: String, val title: String, val desc: String, val ok: Boolean, val act: () -> Unit)
    val list = listOf(
        Perm("notifications_active", "Notification Listener", "Mirror calls, WhatsApp & app alerts to PRISM OS.", listener) { Host.openListenerSettings() },
        Perm("location_on", "Location Access", "Local weather and turn-by-turn navigation.", loc) { Host.requestPerms(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) },
        Perm("directions_walk", "Activity Recognition", "Count your steps for the watch face and Steps screen.", act) { Host.requestPerms(arrayOf(Manifest.permission.ACTIVITY_RECOGNITION)) },
        Perm("notifications", "Show Notifications", "Lets the keep-alive service show its status.", post) { Host.requestPerms(arrayOf(Manifest.permission.POST_NOTIFICATIONS)) },
        Perm("battery_saver", "Background Activity", "Keep the PRISM link alive when the screen is off.", bg) { Host.openBatterySettings() }
    )
    val n = list.count { it.ok }
    Screen("System Permissions", "Android Companion Access", { nv.back() }) {
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Tx("Required for PRISM OS", T.Title); MonoTag("$n / 5 Granted")
            }
            Tx("PRISM CONNECT needs these permissions to sync weather, count steps, forward notifications and keep the link running. Data goes only to your own PRISM OS PC and the public weather, score and map services.", T.Body, P.White.copy(alpha = 0.9f))
        }
        list.forEach { p ->
            WhiteCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconCircle(p.icon, 40.dp)
                    Column(Modifier.weight(1f)) { Tx(p.title, T.Title, P.Navy); Tx(p.desc, T.BodySm, P.OnSurfaceVariant) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Tx(if (p.ok) "Granted" else "Not granted", T.BodySm, if (p.ok) P.Success else P.Warning)
                    if (!p.ok) PillBtn("Allow", p.act, B.Navy)
                }
            }
        }
        PillBtn("Grant All Permissions", {
            Host.requestPerms(buildList {
                add(Manifest.permission.ACCESS_FINE_LOCATION); add(Manifest.permission.ACCESS_COARSE_LOCATION)
                if (Build.VERSION.SDK_INT >= 29) add(Manifest.permission.ACTIVITY_RECOGNITION)
                if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
            }.toTypedArray())
        }, B.Accent, modifier = Modifier.fillMaxWidth())
        PillBtn("Continue to Device Discovery", { nv.go("pairing") }, B.Ghost, modifier = Modifier.fillMaxWidth(), trailingIcon = "arrow_forward")
    }
}

// ---------------------------------------------------------------- BLE watch + optional simulator pairing
@Composable
fun PairingScreen(e: Engine, nv: Nv) {
    val ctx = LocalContext.current
    val st by e.state.collectAsState()
    val det by e.detail.collectAsState()
    val bleStatus by com.prism.glass.link.WatchBle.status.collectAsState()
    val bleMessage by com.prism.glass.link.WatchBle.message.collectAsState()
    val devices by com.prism.glass.link.WatchBle.devices.collectAsState()
    val services by com.prism.glass.link.WatchBle.services.collectAsState()
    var host by remember { mutableStateOf(e.prefs.host) }
    var port by remember { mutableStateOf(e.prefs.port.toString()) }
    var code by remember { mutableStateOf(e.prefs.code) }
    var scanAfterPermission by remember { mutableStateOf(false) }
    val permissionTick = Host.resumeTick.value

    LaunchedEffect(permissionTick) {
        if (scanAfterPermission) {
            val needed = if (Build.VERSION.SDK_INT >= 31) listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT) else listOf(Manifest.permission.ACCESS_FINE_LOCATION)
            if (needed.all { ctx.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) {
                scanAfterPermission = false
                com.prism.glass.link.WatchBle.startScan(ctx)
            } else scanAfterPermission = false
        }
    }

    fun scanForWatch() {
        val needed = if (Build.VERSION.SDK_INT >= 31) {
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        val missing = needed.filter { ctx.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) {
            scanAfterPermission = true
            Host.requestPerms(missing.toTypedArray())
        } else com.prism.glass.link.WatchBle.startScan(ctx)
    }

    Screen("Device Discovery", "Bluetooth watch • PRISM OS simulator", { nv.back() }) {
        GlassCard(pad = 20.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconCircle("bluetooth_searching", 48.dp, P.Accent, P.OnAccent)
                Column(Modifier.weight(1f)) {
                    Tx("Find your boAt watch", T.Headline)
                    Tx("Ultima Prism • WA37V1", T.BodySm, P.White.copy(alpha = 0.85f))
                }
                StatusPill(
                    when (bleStatus) {
                        com.prism.glass.link.WatchBle.Status.GATT_READY -> "GATT"
                        com.prism.glass.link.WatchBle.Status.CONNECTING, com.prism.glass.link.WatchBle.Status.DISCOVERING, com.prism.glass.link.WatchBle.Status.AUTHENTICATING -> "LINKING"
                        com.prism.glass.link.WatchBle.Status.SCANNING -> "SCANNING"
                        else -> "BLE"
                    },
                    bleStatus == com.prism.glass.link.WatchBle.Status.GATT_READY
                )
            }
            Tx(bleMessage, T.BodySm, P.White.copy(alpha = 0.9f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillBtn(
                    if (bleStatus == com.prism.glass.link.WatchBle.Status.SCANNING) "Scanning…" else "Scan Bluetooth",
                    { scanForWatch() }, B.Accent, icon = "bluetooth_searching",
                    modifier = Modifier.weight(1f),
                    enabled = bleStatus != com.prism.glass.link.WatchBle.Status.SCANNING &&
                        bleStatus != com.prism.glass.link.WatchBle.Status.CONNECTING &&
                        bleStatus != com.prism.glass.link.WatchBle.Status.DISCOVERING &&
                        bleStatus != com.prism.glass.link.WatchBle.Status.AUTHENTICATING
                )
                PillBtn("Disconnect", { com.prism.glass.link.WatchBle.close() }, B.Ghost)
            }
            Tx("Keep the watch awake and nearby. Disconnect it from the boAt app on other phones before testing.", T.BodySm, P.White.copy(alpha = 0.75f))
        }
        if (devices.isNotEmpty()) {
            SectionTitle("Nearby watch devices")
            devices.forEach { d ->
                WhiteCard(onClick = {
                    if (Build.VERSION.SDK_INT >= 31 && ctx.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                        Host.requestPerms(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
                    } else com.prism.glass.link.WatchBle.connect(ctx, d)
                }, pad = 14.dp) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Tx(d.name, T.Title, P.Navy)
                            Tx(d.address, T.Mono, P.OnSurfaceVariant)
                        }
                        Tx("${d.rssi} dBm", T.Mono, P.LightPrimary)
                    }
                    Tx(if (bleStatus == com.prism.glass.link.WatchBle.Status.GATT_READY) "Connected and handshake acknowledged" else "Tap to connect over Bluetooth LE", T.BodySm, P.OnSurfaceVariant)
                }
            }
        }
        if (services.isNotEmpty()) {
            WhiteCard {
                Tx("Discovered GATT services", T.Title, P.Navy)
                services.forEach { Tx(it, T.Mono, P.OnSurfaceVariant) }
            }
        }
        GlassCard {
            Tx("Important protocol status", T.Title)
            Tx("PRISM CONNECT enables the watch notification channel, synchronises the phone time, and waits for the WA37V1 phone-registration acknowledgement. Battery and firmware details appear when the watch replies.", T.BodySm, P.White.copy(alpha = 0.9f))
        }
        SectionTitle("PRISM OS simulator (optional)")
        Tx("This is a separate Wi-Fi connection to the PC simulator. It does not pair with the physical watch.", T.BodySm, P.White.copy(alpha = 0.8f))
        WhiteCard {
            Tx("PC address", T.Title, P.Navy)
            TextBox(host, "e.g. 192.168.1.20", onChange = { host = it.trim() })
            Tx("Port", T.Title, P.Navy)
            TextBox(port, "8765", { port = it.filter(Char::isDigit).take(5) }, number = true)
            Tx("Pairing code", T.Title, P.Navy)
            TextBox(code, "6 characters", onChange = { code = it.trim() })
            Tx(det, T.BodySm, P.OnSurfaceVariant)
            PillBtn(
                if (st == LinkState.CONNECTING) "Connecting…" else "Connect simulator",
                { e.connect(host, port.toIntOrNull() ?: 8765, code) },
                B.Navy, modifier = Modifier.fillMaxWidth(),
                enabled = host.isNotEmpty() && code.isNotEmpty() && st != LinkState.CONNECTING
            )
            if (st == LinkState.CONNECTED) PillBtn("Open simulator dashboard", { nv.tab(0) }, B.Accent, modifier = Modifier.fillMaxWidth())
        }
    }
}
