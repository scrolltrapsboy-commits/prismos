package com.prism.glass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.prism.glass.engine.Engine
import com.prism.glass.link.LinkState
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(e: Engine, nv: Nv) {
    val st by e.state.collectAsState(); val steps by e.steps.collectAsState(); val w by e.weather.collectAsState()
    val metrics by e.osMetrics.collectAsState(); val sync by e.lastSync.collectAsState(); val notif by e.osNotifCount.collectAsState()
    val settings by e.osSettings.collectAsState()
    val physicalStatus by com.prism.glass.link.WatchBle.status.collectAsState()
    val physicalMessage by com.prism.glass.link.WatchBle.message.collectAsState()
    val physicalOn = physicalStatus == com.prism.glass.link.WatchBle.Status.GATT_READY
    val faces = rememberFaces()
    val scope = rememberCoroutineScope()
    val on = st == LinkState.CONNECTED
    val faceIdx = (settings["face40"] as? Number)?.toInt() ?: -1
    val faceName = if (faceIdx in faces.indices) faces[faceIdx].name else "Stock layout"
    val goal = e.prefs.stepGoal
    val pct = if (steps != null) (steps!! * 100 / goal).coerceAtMost(999) else null
    Screen("", nav = true) {
        // greeting header
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(P.Navy.copy(alpha = 0.5f)), contentAlignment = Alignment.Center) { Tx(e.prefs.userName.take(1).uppercase(), T.Title) }
                Column { Tx("Hello,", T.BodySm, P.White.copy(alpha = 0.9f)); Tx(e.prefs.userName, T.Title) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundBtn("search", { nv.go("faces") }, 44.dp)
                RoundBtn("notifications", { nv.go("notifications") }, 44.dp, dot = notif > 0)
            }
        }
        // Physical BLE and the Wi-Fi OS simulator are separate connections.
        GlassCard(pad = 14.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Tx("PHYSICAL BOAT WATCH", T.Mono, P.Accent)
                    Tx(if (physicalOn) "Ultima Prism connected" else "Ultima Prism not connected", T.Title)
                    Tx(physicalMessage, T.BodySm, P.White.copy(alpha = 0.82f), maxLines = 2)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(if (physicalOn) "BLE READY" else "OFFLINE", physicalOn)
                    PillBtn(if (physicalOn) "Device" else "Connect", { if (physicalOn) nv.go("device") else nv.go("pairing") }, B.Accent)
                }
            }
        }
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StatusPill(if (on) "CONNECTED • PRISM LINK" else "NOT CONNECTED", on)
                RoundBtn("wifi", { nv.go("device") }, 36.dp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Tx("Your PRISM,\nready to move", T.Display); MonoTag("410×502")
            }
            Box { WatchPreview(e, 260.dp, interactive = false)
                Row(Modifier.align(Alignment.BottomCenter).padding(12.dp).fillMaxWidth().clip(CircleShape).background(P.Navy.copy(alpha = 0.8f)).padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { Ic("watch", 16.dp, P.Accent); Tx("Simulator: $faceName", T.BodySm) }
                    Tx(settings["brightness"]?.let { "$it%" } ?: "--", T.Mono, P.Accent)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) { Tx("Device", T.BodySm, P.White.copy(alpha = 0.8f)); Tx(e.prefs.host.ifEmpty { "--" }, T.Mono) }
                Column(Modifier.weight(1f)) { Tx("System", T.BodySm, P.White.copy(alpha = 0.8f)); Tx("PRISM OS sim", T.Mono) }
                Column(Modifier.weight(1f)) { Tx("Last sync", T.BodySm, P.White.copy(alpha = 0.8f)); Tx(ago(sync), T.BodySm) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WhiteCard(Modifier.weight(1f), onClick = { nv.go("activity") }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconCircle("directions_walk"); Tx(pct?.let { "$it% goal" } ?: "-- goal", T.BodySm, P.OnSurfaceVariant)
                }
                Tx("Today's Steps", T.BodySm, P.OnSurfaceVariant); Tx(num(steps), T.Headline, P.Navy)
                Tx(steps?.let { "~${Math.round(it * 0.7) / 1000.0} km • ~${Math.round(it * 0.04)} kcal" } ?: "Allow activity access", T.BodySm, P.OnSurfaceVariant)
            }
            AccentCard(Modifier.weight(1f), onClick = { nv.go("quick") }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { Tx("Brightness", T.BodySm, P.OnAccent); Tx(settings["brightness"]?.let { "$it%" } ?: "--", T.Headline, P.OnAccent) }
                    Box(Modifier.size(32.dp).clip(CircleShape).background(P.Navy), contentAlignment = Alignment.Center) { Ic("north_east", 16.dp, P.Accent) }
                }
                Tx("Watch screen", T.BodySm, P.OnAccent)
                val lv = ((settings["brightness"] as? Number)?.toInt() ?: 0) / 13
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 0 until 8) Box(Modifier.width(6.dp).height(16.dp).clip(CircleShape).background(if (i < lv) P.Navy else P.Navy.copy(alpha = 0.25f)))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((ic, lab, key, go) in listOf(Quad("favorite", "HR", "heart_rate", "heart"), Quad("air", "SpO2", "spo2", "heart"), Quad("bedtime", "Sleep", "sleep", "sleep"))) {
                WhiteCard(Modifier.weight(1f), onClick = { nv.go(go) }, pad = 12.dp, round = false) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Ic(ic, 18.dp, P.LightPrimary); Tx(lab, T.BodySm, P.OnSurfaceVariant) }
                    Tx(if (key in metrics) "Sample" else "--", T.Title, P.Navy)
                    Tx(if (key in metrics) "on watch" else "no sensor", T.BodySm, P.OnSurfaceVariant)
                }
            }
        }
        WhiteCard(pad = 16.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconCircle("partly_cloudy_day", 40.dp)
                    Column {
                        Tx(w?.let { "${temp(e, it.tempC)} • ${it.place}" } ?: "Weather loading", T.Title, P.Navy)
                        Tx(w?.let { "H: ${temp(e, it.hi)} L: ${temp(e, it.lo)} • ${it.cond}" } ?: "Set a city or allow location", T.BodySm, P.OnSurfaceVariant)
                    }
                }
                PillBtn("Sync", { scope.launch { e.refreshWeather() } }, B.Navy, icon = "sync")
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Tx("Categories", T.Title)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tx("Navigation →", T.BodySm, P.OnAccent, Modifier.clip(CircleShape).background(P.Accent).clickable { nv.go("navhome") }.padding(horizontal = 8.dp, vertical = 2.dp))
                Tx("Watch Faces →", T.BodySm, P.Accent, Modifier.clickable { nv.tab(1) })
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Watch", true, { nv.tab(1) }, "watch"); Chip("Health", false, { nv.tab(2) }, "favorite"); Chip("Weather", false, { nv.go("weather") }, "wb_sunny")
            Chip("Sports", false, { nv.go("sports") }, "sports_cricket"); Chip("Notifications", false, { nv.go("notifications") }, "chat_bubble")
        }
        WhiteCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Tx("${(pct ?: 0).coerceAtMost(100)}%", T.Headline, P.Navy); Tx("weekly activity goal", T.BodySm, P.OnSurfaceVariant) }
            Tx("Open Watch Face Studio →", T.Label, P.LightPrimary, Modifier.clickable { nv.go("studio") })
        }
    }
}

data class Quad(val a: String, val b: String, val c: String, val d: String)

fun temp(e: Engine, c: Int): String = if (e.prefs.fahrenheit) "${Math.round(c * 9.0 / 5 + 32)}°F" else "$c°C"
