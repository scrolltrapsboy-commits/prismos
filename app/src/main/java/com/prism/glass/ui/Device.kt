package com.prism.glass.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.prism.glass.engine.Engine
import com.prism.glass.link.LinkState

@Composable
fun DeviceDashboardScreen(e: Engine, nv: Nv) {
    val st by e.state.collectAsState(); val det by e.detail.collectAsState(); val sync by e.lastSync.collectAsState()
    val bat by e.osSettings.collectAsState(); val log by e.log.collectAsState()
    val on = st == LinkState.CONNECTED
    val watchStatus by com.prism.glass.link.WatchBle.status.collectAsState()
    val watchMessage by com.prism.glass.link.WatchBle.message.collectAsState()
    val watchBattery by com.prism.glass.link.WatchBle.battery.collectAsState()
    Screen("PRISM OS", "Simulator • ${e.prefs.host.ifEmpty { "not paired" }}", { nv.back() }, trailing = { RoundBtn("tune", { nv.go("devsettings") }) }) {
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Tx("PHYSICAL BOAT WATCH", T.Mono, P.Accent)
                StatusPill(if (watchStatus == com.prism.glass.link.WatchBle.Status.GATT_READY) "BLE connected" else "Not connected", watchStatus == com.prism.glass.link.WatchBle.Status.GATT_READY)
            }
            Tx(watchMessage, T.BodySm, P.White.copy(alpha = 0.9f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Tx("Battery", T.Label, P.White)
                Tx(watchBattery?.let { "$it%" } ?: "--", T.Title, P.Accent)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillBtn("Find Watch", { com.prism.glass.link.WatchBle.findWatch() }, B.Accent, modifier = Modifier.weight(1f), enabled = watchStatus == com.prism.glass.link.WatchBle.Status.GATT_READY)
                PillBtn("Test Vibration", { com.prism.glass.link.WatchBle.vibrate() }, B.Ghost, modifier = Modifier.weight(1f), enabled = watchStatus == com.prism.glass.link.WatchBle.Status.GATT_READY)
            }
            PillBtn("Pair Physical Watch", { nv.go("pairing") }, B.Ghost, modifier = Modifier.fillMaxWidth())
        }
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { StatusPill(if (on) "PRISM link up" else "Awaiting link", on); Tx("410×502", T.Mono, P.Accent) }
            WatchPreview(e, 420.dp, interactive = true)
            Tx(det, T.BodySm, P.White.copy(alpha = 0.85f)); Tx("Tap and swipe the preview to use the OS.", T.BodySm, P.White.copy(alpha = 0.7f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WhiteCard(Modifier.weight(1f), pad = 12.dp) { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Ic("light_mode", 18.dp, P.LightPrimary); Tx("Brightness", T.BodySm, P.OnSurfaceVariant) }; Tx(bat["brightness"]?.let { "$it %" } ?: "-- %", T.Headline, P.Navy) }
            WhiteCard(Modifier.weight(1f), pad = 12.dp) { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Ic("sync", 18.dp, P.LightPrimary); Tx("Last Sync", T.BodySm, P.OnSurfaceVariant) }; Tx(ago(sync), T.Title, P.Navy) }
        }
        SectionTitle("Device Controls")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WhiteCard(Modifier.weight(1f), onClick = { nv.go("pairing") }, pad = 12.dp, round = false) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { IconCircle("bluetooth_searching"); Column { Tx("Find Watch", T.Label, P.Navy); Tx("Bluetooth", T.BodySm, P.OnSurfaceVariant) } } }
                WhiteCard(Modifier.weight(1f), onClick = { nv.go("quick") }, pad = 12.dp, round = false) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { IconCircle("flashlight_on"); Column { Tx("Quick Settings", T.Label, P.Navy); Tx("Controls", T.BodySm, P.OnSurfaceVariant) } } }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WhiteCard(Modifier.weight(1f), onClick = { nv.tab(1) }, pad = 12.dp, round = false) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { IconCircle("watch"); Column { Tx("Watch Faces", T.Label, P.Navy); Tx("40 designs", T.BodySm, P.OnSurfaceVariant) } } }
                WhiteCard(Modifier.weight(1f), onClick = { nv.go("audit") }, pad = 12.dp, round = false) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { IconCircle("system_update"); Column { Tx("OS Info", T.Label, P.Navy); Tx("Capabilities", T.BodySm, P.OnSurfaceVariant) } } }
            }
        }
        GlassCard {
            Tx("Connection History", T.Title)
            if (log.isEmpty()) Tx("Session awaited", T.BodySm, P.White.copy(alpha = 0.8f))
            log.take(12).forEach { Tx(it, T.Mono, P.White.copy(alpha = 0.9f)) }
        }
        PillBtn(if (on) "Disconnect" else "Pair / Reconnect", { if (on) e.disconnect() else nv.go("pairing") }, B.Ghost, modifier = Modifier.fillMaxWidth())
    }
}

private fun cycle(cur: Int, opts: List<Int>): Int = opts[(opts.indexOf(opts.minByOrNull { Math.abs(it - cur) }) + 1) % opts.size]

@Composable
fun DeviceSettingsScreen(e: Engine, nv: Nv) {
    val s by e.osSettings.collectAsState()
    fun b(k: String, d: Boolean) = (s[k] as? Boolean) ?: d
    fun n(k: String, d: Int) = (s[k] as? Number)?.toInt() ?: d
    Screen("Device Settings", "PRISM OS", { nv.back() }) {
        WhiteCard {
            Tx("Display & Gestures", T.Title, P.Navy)
            KV("Screen Timeout", "${n("screen_sleep", 15)}s", valueMono = true, onClick = { e.setSetting("screen_sleep", cycle(n("screen_sleep", 15), listOf(5, 10, 15, 30, 60))) })
            KV("Always-On Display", "Not supported yet")
            CheckRow("Raise-to-Wake Gesture", b("wake_gesture", true), { e.setSetting("wake_gesture", it) })
        }
        WhiteCard {
            Tx("System & Launcher", T.Title, P.Navy)
            KV("Time Format", if (b("h24", true)) "24-Hour" else "12-Hour", valueMono = true, onClick = { e.setSetting("h24", !b("h24", true)) })
            KV("Launcher Layout", if (b("app_view_list", false)) "List View" else "Grid View", onClick = { e.setSetting("app_view_list", !b("app_view_list", false)) })
            KV("Vibration Intensity", when { n("vib_strength", 50) <= 25 -> "Low"; n("vib_strength", 50) <= 50 -> "Medium"; else -> "High" }, onClick = { e.setSetting("vib_strength", cycle(n("vib_strength", 50), listOf(25, 50, 100))) })
            CheckRow("Bedtime Mode", b("bedtime", false), { e.setSetting("bedtime", it) })
        }
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Tx("System Information", T.Title); MonoTag("sim v1") }
            Tx("PRISM OS simulator build • PRISM link. It is not installed on the physical boAt watch, and firmware flashing stays disabled until a verified, signed update path exists.", T.BodySm, P.White.copy(alpha = 0.85f))
        }
        WhiteCard {
            Tx("Reset & Recovery", T.Title, P.Error)
            Tx("Forget this PC pairing, or reset PRISM OS settings from the OS Recovery screen.", T.BodySm, P.OnSurfaceVariant)
            PillBtn("Forget PC", { e.disconnect(); e.prefs.host = ""; e.prefs.code = ""; nv.go("pairing") }, B.Error, modifier = Modifier.fillMaxWidth())
            PillBtn("Open Recovery on PRISM OS", { e.go("recovery") }, B.Ghost, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun SettingsHubScreen(e: Engine, nv: Nv) {
    val st by e.state.collectAsState()
    Screen("Settings", "PRISM OS link", nav = true, trailing = { RoundBtn("watch", { nv.go("device") }); RoundBtn("notifications", { nv.go("notifications") }) }) {
        for ((ic, t, s, r) in listOf(
            Quad("watch", "Device Settings", "Display, Vibration, Launcher, System & Reset", "devsettings"),
            Quad("person", "Profile & App Settings", "Units, Theme, Privacy, Support & About", "profile"),
            Quad("fact_check", "PRISM OS Audit & Diagnostics", "Screens, apps & what is real", "audit"),
            Quad("wifi", "Pair / Reconnect PRISM OS", if (st == LinkState.CONNECTED) "Connected to ${e.prefs.host}" else "Not connected", "pairing"))) {
            WhiteCard(onClick = { nv.go(r) }, pad = 12.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { IconCircle(ic, 40.dp); Column { Tx(t, T.Title, P.Navy); Tx(s, T.BodySm, P.OnSurfaceVariant) } }
                    Ic("chevron_right", 20.dp, P.Navy)
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(e: Engine, nv: Nv) {
    var name by remember { mutableStateOf(e.prefs.userName) }
    var f by remember { mutableStateOf(e.prefs.fahrenheit) }
    val s by e.osSettings.collectAsState()
    val theme = (s["theme"] as? Number)?.toInt() ?: 1
    Screen("Profile & App", "Preferences, Units & Privacy", { nv.back() }) {
        WhiteCard {
            Tx("Your name", T.Title, P.Navy)
            TextBox(name, "Name", onChange = {
                name = it.take(24)
                e.prefs.userName = name.ifEmpty { "PRISM user" }
            })
        }
        WhiteCard {
            Tx("Units & Appearance", T.Title, P.Navy)
            KV("Temperature", if (f) "°F (Fahrenheit)" else "°C (Celsius)", divider = true, onClick = { f = !f; e.prefs.fahrenheit = f; e.pushWeatherAgain() })
            KV("App Theme", "Slate Glass (Default)")
            KV("Watch Theme (PRISM OS)", if (theme == 1) "Meadow" else "Pearl", onClick = { e.setSetting("theme", if (theme == 1) 0 else 1) }, divider = false)
        }
        WhiteCard {
            Tx("Android Permissions", T.Title, P.Navy)
            KV("Open permission list", "›", onClick = { nv.go("permissions") })
            KV("Privacy Policy", "Local-first link", divider = true)
            KV("About PRISM CONNECT", "v1.0.0", divider = false)
        }
    }
}

@Composable
fun AuditScreen(e: Engine, nv: Nv) {
    Screen("PRISM OS Source Audit", "46 Screens • 40 Faces", { nv.back() }, trailing = { MonoTag("46") }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WhiteCard(Modifier.weight(1f), pad = 12.dp, round = false) { Tx("46", T.Headline, P.Navy); Tx("OS Screens", T.BodySm, P.OnSurfaceVariant) }
            WhiteCard(Modifier.weight(1f), pad = 12.dp, round = false) { Tx("22", T.Headline, P.Navy); Tx("Launcher Apps", T.BodySm, P.OnSurfaceVariant) }
            WhiteCard(Modifier.weight(1f), pad = 12.dp, round = false) { Tx("40/14/12", T.Headline, P.Navy); Tx("Faces/Lay/Pal", T.BodySm, P.OnSurfaceVariant) }
        }
        SectionTitle("What is real")
        GlassCard { Tx("1. Implemented in the PRISM OS simulator", T.Title, P.Accent); Tx("All screens, 40 faces, brightness and settings, alarms, stopwatch, timer, notifications, quick settings, weather, sports and navigation screens. They run on your PC and are driven from this app.", T.BodySm, P.White.copy(alpha = 0.9f)) }
        GlassCard { Tx("2. Fed by this phone", T.Title, P.Accent); Tx("Time, weather (Open-Meteo), followed score (ESPN feed, unverified format), turn-by-turn from GPS + OSRM, phone notifications, steps from the step counter.", T.BodySm, P.White.copy(alpha = 0.9f)) }
        GlassCard { Tx("3. Sample or empty", T.Title, P.Accent); Tx("Heart rate, SpO2 and sleep: no sensor exists, so the OS shows an honest empty card, or labelled SAMPLE data if you ask for it.", T.BodySm, P.White.copy(alpha = 0.9f)) }
        GlassCard { Tx("4. Not on the real watch", T.Title, P.Accent); Tx("PRISM OS is not installed on the physical boAt Ultima Prism. Firmware flashing is blocked, so nothing here touches the real watch.", T.BodySm, P.White.copy(alpha = 0.9f)) }
    }
}
