package com.prism.glass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.prism.glass.data.Dest
import com.prism.glass.data.Nav
import com.prism.glass.data.Weather
import com.prism.glass.engine.Engine
import com.prism.glass.link.LinkState
import com.prism.glass.notify.AppRoutes
import kotlinx.coroutines.launch

@Composable
fun ExploreScreen(e: Engine, nv: Nv) {
    val notif by e.osNotifCount.collectAsState()
    Screen("Explore", "PRISM Ecosystem", nav = true, trailing = { RoundBtn("tune", { nv.go("quick") }); RoundBtn("notifications", { nv.go("notifications") }, dot = notif > 0) }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WhiteCard(Modifier.weight(1f), onClick = { nv.go("weather") }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { IconCircle("partly_cloudy_day", 40.dp); Ic("north_east", 20.dp, P.Navy) }
                Tx("Weather", T.Title, P.Navy); Tx("4-Day Forecast & Watch Sync", T.BodySm, P.OnSurfaceVariant)
            }
            AccentCard(Modifier.weight(1f), onClick = { nv.go("sports") }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { IconCircle("sports_cricket", 40.dp, P.Navy, P.Accent); Ic("north_east", 20.dp, P.OnAccent) }
                Tx("Sports", T.Title, P.OnAccent); Tx("Live Scores & Teams", T.BodySm, P.OnAccent)
            }
        }
        SectionTitle("Watch Controls & Utilities")
        for ((ic, t, s, r) in listOf(
            Quad("navigation", "Turn-by-Turn Navigation", "Route Overview, Map & Watch Nav Preview", "navhome"),
            Quad("call", "Calls & Voice Assistant", "Phone call and voice screens on PRISM OS", "calls"),
            Quad("music_note", "Watch Utilities", "Music, Camera, Alarms, Timer, Find Phone", "utilities"),
            Quad("notifications_active", "Notifications & Apps", "WhatsApp, Calls, DND & History", "notifications"),
            Quad("tune", "Quick Settings Panel", "DND, Brightness, Battery Saver, Vibration", "quick"),
            Quad("wifi", "Onboarding & Pairing Flow", "Setup, Permissions & PRISM OS pairing", "permissions"))) {
            WhiteCard(onClick = { nv.go(r) }, pad = 12.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconCircle(ic, 40.dp); Column { Tx(t, T.Title, P.Navy); Tx(s, T.BodySm, P.OnSurfaceVariant) }
                    }
                    Ic("chevron_right", 20.dp, P.Navy)
                }
            }
        }
    }
}

@Composable
fun WeatherScreen(e: Engine, nv: Nv) {
    val w by e.weather.collectAsState(); val err by e.weatherErr.collectAsState()
    val scope = rememberCoroutineScope()
    var city by remember { mutableStateOf(e.prefs.city) }
    var found by remember { mutableStateOf(listOf<Weather.Place>()) }
    Screen("Weather", "Location & Watch Forecast", { nv.back() }) {
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Ic("location_on", 18.dp, P.Accent); Tx(w?.place ?: "Location Needed", T.Title) }
                Tx("PRISM OS", T.Mono, P.Accent)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Tx(w?.let { temp(e, it.tempC) } ?: "--°C", T.Display); Ic("partly_cloudy_day", 48.dp, P.Accent)
            }
            Tx(w?.cond ?: (err ?: "Grant location or set a preferred city to sync weather to the watch."), T.Body, P.White.copy(alpha = 0.9f))
            Tx(if (w != null) "Sent to PRISM OS automatically every 10 minutes." else "", T.BodySm, P.White.copy(alpha = 0.7f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WhiteCard(Modifier.weight(1f), pad = 12.dp, round = false) { Ic("humidity_percentage", 18.dp, P.LightPrimary); Tx("Humidity", T.BodySm, P.OnSurfaceVariant); Tx(w?.let { "${it.humidity}%" } ?: "--%", T.Title, P.Navy) }
            WhiteCard(Modifier.weight(1f), pad = 12.dp, round = false) { Ic("air", 18.dp, P.LightPrimary); Tx("Wind", T.BodySm, P.OnSurfaceVariant); Tx(w?.let { "${it.windKph} km/h" } ?: "-- km/h", T.Title, P.Navy) }
            WhiteCard(Modifier.weight(1f), pad = 12.dp, round = false) { Ic("wb_sunny", 18.dp, P.LightPrimary); Tx("Sun", T.BodySm, P.OnSurfaceVariant); Tx(w?.sunset ?: "--:--", T.Title, P.Navy) }
        }
        WhiteCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Tx("4-Day Forecast", T.Title, P.Navy); Tx("Daily", T.BodySm, P.OnSurfaceVariant) }
            val names = listOf("Today", "Tomorrow", "Day 3", "Day 4")
            for (i in 0 until 4) {
                val d = w?.days?.getOrNull(i)
                KV(if (d != null && i > 1) d.label else names[i], if (d != null) "H: ${temp(e, d.hi)} / L: ${temp(e, d.lo)}  ${d.cond}" else "H: --° / L: --°", divider = i < 3)
            }
        }
        WhiteCard {
            Tx("Preferred Location", T.Title, P.Navy)
            Tx(if (e.prefs.city.isEmpty()) "No city selected • °C / °F in Profile" else e.prefs.city, T.BodySm, P.OnSurfaceVariant)
            TextBox(city, "Search a city", onChange = { city = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillBtn(
                    text = "Find",
                    onClick = {
                        scope.launch {
                            found = try { Weather.geocode(city) } catch (_: Exception) { emptyList() }
                        }
                    },
                    style = B.Navy
                )
                PillBtn("Refresh", { scope.launch { e.refreshWeather() } }, B.Ghost, icon = "sync")
            }
            found.forEach { p -> Tx("→ " + p.name, T.Body, P.Navy, Modifier.fillMaxWidth().clickable { e.setCity(p.name, p.lat, p.lon); found = emptyList(); city = p.name }.padding(vertical = 8.dp)) }
        }
    }
}

@Composable
fun SportsScreen(e: Engine, nv: Nv) {
    val matches by e.matches.collectAsState()
    var league by remember { mutableStateOf("All") }
    var follow by remember { mutableStateOf(e.prefs.followMatch) }
    var push by remember { mutableStateOf(e.prefs.pushSports) }
    Screen("Sports Hub", "Live Scores, Teams & Leagues", { nv.back() }) {
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Tx("Live Scores", T.Title); StatusPill(if (matches.isEmpty()) "Feed Idle" else "Live feed", matches.isNotEmpty()) }
            Tx(if (matches.isEmpty()) "No matches loaded. The public score feed may be unreachable; it retries every 20 seconds." else "Tap a match to follow it. Its score goes to PRISM OS automatically.", T.BodySm, P.White.copy(alpha = 0.85f))
        }
        SectionTitle("Favourite Leagues & Teams")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (l in listOf("All", "Cricket", "Football")) Chip(l, league == l, { league = l })
        }
        SectionTitle("Matches")
        val shown = matches.filter { league == "All" || it.league == league }.take(30)
        if (shown.isEmpty()) WhiteCard { Tx("No live fixtures loaded", T.Title, P.Navy); Tx("Connect to the sports feed to view match details.", T.BodySm, P.OnSurfaceVariant) }
        shown.forEach { m ->
            WhiteCard(onClick = { follow = if (follow == m.id) "" else m.id; e.follow(if (follow == m.id) m else null) }, pad = 12.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Tx(m.league + if (m.live) "  • LIVE" else "", T.BodySm, P.OnSurfaceVariant); if (follow == m.id) Ic("star", 18.dp, P.Warning) }
                Tx(m.scoreLine(), T.Title, P.Navy); Tx(m.status, T.BodySm, P.OnSurfaceVariant)
            }
        }
        GlassCard { CheckRow("Push score alerts to PRISM OS", push, { push = it; e.prefs.pushSports = it }, dark = true) }
        Tx("Score data comes from a public ESPN feed whose format I could not verify, so parsing may need a fix.", T.BodySm, P.White.copy(alpha = 0.7f))
    }
}

@Composable
fun NavHomeScreen(e: Engine, nv: Nv) {
    val scope = rememberCoroutineScope()
    val picked by e.picked.collectAsState(); val err by e.navErr.collectAsState()
    var q by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(listOf<Dest>()) }
    var busy by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var rev by remember { mutableStateOf(0) }
    Screen("Navigation", "Phone GPS → PRISM OS", { nv.back() }, trailing = { Tx("Watch View", T.Label, P.Accent, Modifier.clickable { nv.go("navpreview") }) }) {
        GlassCard {
            Tx("Search a destination", T.Title)
            TextBox(q, "Search a place or address", onChange = { q = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillBtn(
                    text = if (busy) "Searching…" else "Search",
                    onClick = {
                        busy = true
                        searched = true
                        scope.launch {
                            results = try { Nav.search(q) } catch (_: Exception) { emptyList() }
                            busy = false
                        }
                    },
                    style = B.Accent,
                    icon = "search",
                    enabled = q.isNotEmpty() && !busy
                )
                PillBtn("Pick on map", { nv.go("routemap") }, B.Ghost, icon = "map")
            }
            results.forEach { d ->
                Tx(
                    "→ " + d.name.take(80),
                    T.Body,
                    P.White,
                    Modifier.fillMaxWidth().clickable { e.pick(d); nv.go("routemap") }.padding(vertical = 8.dp)
                )
            }
            if (searched && !busy && results.isEmpty()) Tx("No places found.", T.BodySm, P.White.copy(alpha = 0.8f))
            err?.let { Tx(it, T.BodySm, P.ErrorContainer) }
        }
        SectionTitle("Saved Places")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((ic, lab) in listOf("home" to "Home", "work" to "Work")) {
                val saved = if (rev >= 0 && lab == "Home") e.prefs.home else if (rev >= 0) e.prefs.work else ""
                WhiteCard(Modifier.weight(1f), pad = 12.dp, onClick = {
                    if (saved.isNotEmpty()) { val p = saved.split("|"); e.pick(Dest(p[0], p[1].toDouble(), p[2].toDouble())); nv.go("routemap") }
                    else picked?.let { d -> val v = "${d.name}|${d.lat}|${d.lon}"; if (lab == "Home") e.prefs.home = v else e.prefs.work = v; rev++ }
                }) {
                    IconCircle(ic); Tx(lab, T.Title, P.Navy); Tx(if (saved.isNotEmpty()) saved.split("|")[0].take(24) else if (picked != null) "Save current pick" else "Set address", T.BodySm, P.OnSurfaceVariant)
                }
            }
        }
        picked?.let { d -> GlassCard { Tx("Selected", T.BodySm, P.White.copy(alpha = 0.8f)); Tx(d.name.take(100), T.Body); PillBtn("View Route & Map", { nv.go("routemap") }, B.Accent, trailingIcon = "arrow_forward") } }
        GlassCard { Tx("How it reaches the watch", T.Title); Tx("Once you start, turn arrows, distance, street, remaining distance and ETA are sent to the PRISM OS Navigate screen on every GPS update, with no taps.", T.BodySm, P.White.copy(alpha = 0.85f)) }
    }
}

@Composable
fun RouteMapScreen(e: Engine, nv: Nv) {
    val picked by e.picked.collectAsState(); val route by e.preview.collectAsState(); val busy by e.previewBusy.collectAsState()
    val err by e.navErr.collectAsState(); val st by e.state.collectAsState()
    val me = e.lastKnown()
    Screen("Route Overview & Map", "Destination & Alternatives", { nv.back() }, trailing = { Tx("OSM", T.Mono, P.Accent) }) {
        RouteMap(me?.latitude ?: 20.0, me?.longitude ?: 78.0, picked, route, 300.dp, onTap = { e.pick(it) })
        Tx("Tap the map to drop a destination pin.", T.BodySm, P.White.copy(alpha = 0.85f))
        WhiteCard {
            Tx("Selected Destination", T.Title, P.Navy)
            Tx(picked?.name?.take(120) ?: "Awaiting a destination", T.BodySm, P.OnSurfaceVariant)
            if (busy) Tx("Calculating route…", T.Body, P.OnSurfaceVariant)
            err?.let { Tx(it, T.BodySm, P.Error) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column { Tx(route?.let { Nav.fmtDist(it.meters) } ?: "-- km", T.Headline, P.Navy); Tx("Fastest Route", T.BodySm, P.OnSurfaceVariant) }
                Column(horizontalAlignment = Alignment.End) { Tx(route?.let { Nav.fmtEta(it.seconds) } ?: "-- min", T.Headline, P.Navy); Tx("Driving", T.BodySm, P.OnSurfaceVariant) }
            }
        }
        PillBtn("Open Active Turn-by-Turn", { picked?.let { e.startNav(it); nv.go("activenav") } }, B.Accent, icon = "navigation", modifier = Modifier.fillMaxWidth(), enabled = picked != null && st == LinkState.CONNECTED)
        if (st != LinkState.CONNECTED) Tx("Connect to PRISM OS to start guidance on the watch.", T.BodySm, P.White.copy(alpha = 0.85f))
    }
}

@Composable
fun ActiveNavScreen(e: Engine, nv: Nv) {
    val n by e.nav.collectAsState(); val err by e.navErr.collectAsState()
    val step = n?.route?.steps?.getOrNull((n?.stepIndex ?: 0) + 1)
    val status = when { n == null -> "Paused"; n!!.done -> "Arrived"; else -> "Active" }
    Screen("Active Navigation", "Turn-by-Turn Guidance", { nv.back() }, trailing = { Tx("Watch Preview", T.Label, P.Accent, Modifier.clickable { nv.go("navpreview") }) }) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (s in listOf("Active", "Reroute", "Paused", "Arrived")) Chip(s, s == status, {}) }
        GlassCard(pad = 24.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                IconCircle(when (Nav.turnOf(step?.text.orEmpty())) { "left" -> "turn_left"; "right" -> "turn_right"; "uturn" -> "u_turn_left"; else -> "straight" }, 64.dp, P.Accent, P.OnAccent)
                Column {
                    Tx(if (n != null) (step?.text ?: "Arrive") else "-- m", T.Display)
                    Tx(step?.street?.ifEmpty { "ahead" } ?: err ?: "Awaiting live GPS route step", T.Body, P.White.copy(alpha = 0.9f))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WhiteCard(Modifier.weight(1f), pad = 12.dp, round = false) { Tx("Remaining", T.BodySm, P.OnSurfaceVariant); Tx(n?.let { Nav.fmtDist(it.remainingM) } ?: "-- km", T.Title, P.Navy) }
            WhiteCard(Modifier.weight(1f), pad = 12.dp, round = false) { Tx("ETA", T.BodySm, P.OnSurfaceVariant); Tx(n?.let { Nav.fmtEta(it.remainingS) } ?: "--:--", T.Title, P.Navy) }
        }
        GlassCard(onClick = { nv.go("navpreview") }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column { Tx("PRISM OS Mirroring", T.Title, P.White); Tx("Inspect 410×502 watch navigation layout", T.BodySm, P.White.copy(alpha = 0.85f)) }
                Tx("Open", T.Label, P.Accent)
            }
        }
        PillBtn("Stop navigation", { e.stopNav(); nv.back() }, B.Error, modifier = Modifier.fillMaxWidth(), enabled = n != null)
    }
}

@Composable
fun NavPreviewScreen(e: Engine, nv: Nv) {
    val n by e.nav.collectAsState()
    androidx.compose.runtime.LaunchedEffect(Unit) { e.go("navigation") }
    Screen("Watch Nav Preview", "PRISM OS d_nav • 410×502", { nv.back() }) {
        WatchPreview(e, 460.dp, interactive = true)
        GlassCard {
            Tx("Remaining: ${n?.let { Nav.fmtDist(it.remainingM) } ?: "-- km"}", T.Title)
            Tx("This is the live PRISM OS Navigate screen. You can tap and swipe it here.", T.BodySm, P.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
fun CallsScreen(e: Engine, nv: Nv) {
    val st by e.state.collectAsState()
    Screen("Calls & Voice Assistant", "PRISM OS: call • voice", { nv.back() }) {
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Tx("Phone Calls", T.Title); StatusPill("Alerts only", false) }
            Tx("Incoming-call alerts are mirrored to PRISM OS through Notification access. Calling audio and contact sync need Bluetooth HFP, which the PRISM link does not provide.", T.BodySm, P.White.copy(alpha = 0.85f))
        }
        WhiteCard { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { IconCircle("contacts"); Tx("0 Synced Contacts", T.Title, P.Navy) } }
        WhiteCard { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { IconCircle("call_received"); Tx("No Recent Calls", T.Title, P.Navy) } }
        WhiteCard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { IconCircle("mic"); Column { Tx("Voice Assistant Bridge", T.Title, P.Navy); Tx("Not available over the PRISM link", T.BodySm, P.OnSurfaceVariant) } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillBtn("Open Call screen", { e.go("call") }, B.Navy, enabled = st == LinkState.CONNECTED)
            PillBtn("Open Voice screen", { e.go("voice") }, B.Ghost, enabled = st == LinkState.CONNECTED)
        }
    }
}

private fun hm(min: Int) = String.format("%02d:%02d", min / 60, min % 60)

@Composable
fun UtilitiesScreen(e: Engine, nv: Nv) {
    val st by e.state.collectAsState(); val s by e.osSettings.collectAsState()
    val on = st == LinkState.CONNECTED
    Screen("Watch Utilities", "PRISM OS Remote Tools", { nv.back() }, trailing = { RoundBtn("tune", { nv.go("quick") }) }) {
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Tx("Music Controller", T.Title); Tx("PRISM OS music screen", T.BodySm, P.White.copy(alpha = 0.8f)) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                RoundBtn("skip_previous", { e.fire(com.prism.glass.link.Msg.music("prev")) }, 48.dp)
                RoundBtn("play_arrow", { e.fire(com.prism.glass.link.Msg.music("play")) }, 56.dp)
                RoundBtn("skip_next", { e.fire(com.prism.glass.link.Msg.music("next")) }, 48.dp)
            }
            Tx("The OS shows sample tracks; it has no real phone media bridge.", T.BodySm, P.White.copy(alpha = 0.7f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WhiteCard(Modifier.weight(1f), onClick = { if (on) e.go("camera") }, pad = 12.dp) { IconCircle("photo_camera"); Tx("Camera Shutter", T.Title, P.Navy); Tx("Open OS screen", T.BodySm, P.OnSurfaceVariant) }
            WhiteCard(Modifier.weight(1f), onClick = { if (on) e.fire(com.prism.glass.link.Msg.toast("Find watch: here!")) }, pad = 12.dp) { IconCircle("phonelink_ring"); Tx("Find Watch", T.Title, P.Navy); Tx("Show alert on OS", T.BodySm, P.OnSurfaceVariant) }
        }
        WhiteCard {
            Tx("Alarms & Reminders", T.Title, P.Navy)
            for (i in 0 until 3) {
                val mins = (s["alarm${i}_min"] as? Number)?.toInt() ?: 390
                val onA = (s["alarm${i}_on"] as? Boolean) ?: false
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Tx("Alarm ${i + 1}  ${hm(mins)}", T.Body, P.Navy)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Tx("−15", T.Label, P.LightPrimary, Modifier.clickable { e.setSetting("alarm${i}_min", (mins + 1425) % 1440) }.padding(6.dp))
                        Tx("+15", T.Label, P.LightPrimary, Modifier.clickable { e.setSetting("alarm${i}_min", (mins + 15) % 1440) }.padding(6.dp))
                        androidx.compose.material3.Checkbox(onA, { e.setSetting("alarm${i}_on", it) })
                    }
                }
            }
        }
        SectionTitle("More Watch Tools")
        for (row in listOf(listOf(Quad("timer", "Timer", "", "timer"), Quad("pace", "Stopwatch", "", "stopwatch"), Quad("air", "Breathing", "", "breath")),
            listOf(Quad("flashlight_on", "Flashlight", "", "flashlight"), Quad("navigation", "Navigation", "", "navigation"), Quad("event_note", "Reminders", "", "reminders")))) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (q in row) WhiteCard(Modifier.weight(1f), onClick = { if (on) e.go(q.d) }, pad = 12.dp, round = false) { IconCircle(q.a); Tx(q.b, T.Label, P.Navy) }
            }
        }
    }
}

@Composable
fun NotificationsScreen(e: Engine, nv: Nv) {
    val tick = Host.resumeTick.value
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val listener = remember(tick) { androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName) }
    val hist by e.notifHistory.collectAsState(); val s by e.osSettings.collectAsState()
    var prev by remember { mutableStateOf(e.prefs.showPreviews) }
    var mirror by remember { mutableStateOf(e.prefs.mirrorPhone) }
    Screen("Notifications", "Centre, History & App Alerts", { nv.back() }, trailing = { Tx("Permissions", T.Label, P.Accent, Modifier.clickable { nv.go("permissions") }) }) {
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Tx("Notification History", T.Title); StatusPill(if (listener) "Listener On" else "Listener Idle", listener) }
            Tx(if (listener) "New phone notifications are sent to PRISM OS as they arrive." else "Grant Android Notification Listener access to mirror alerts to PRISM OS.", T.BodySm, P.White.copy(alpha = 0.85f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!listener) PillBtn("Grant access", { Host.openListenerSettings() }, B.Accent)
                PillBtn("Send test", { e.testNotification() }, B.Ghost)
            }
        }
        WhiteCard {
            Tx("Application Alerts", T.Title, P.Navy)
            val apps = AppRoutes.APPS.distinctBy { it.label }
            apps.forEach { a ->
                var on by remember { mutableStateOf(e.prefs.appOn(a.pkg)) }
                CheckRow(a.label, on, { on = it; e.prefs.setAppOn(a.pkg, it) })
            }
            var other by remember { mutableStateOf(e.prefs.appOn("*other")) }
            CheckRow("Other apps", other, { other = it; e.prefs.setAppOn("*other", it) })
        }
        WhiteCard {
            Tx("Delivery Preferences", T.Title, P.Navy)
            CheckRow("Mirror phone alerts to PRISM OS", mirror, { mirror = it; e.prefs.mirrorPhone = it })
            CheckRow("Show Message Previews", prev, { prev = it; e.prefs.showPreviews = it })
            CheckRow("Vibrate on Watch Alert", (s["vibrate"] as? Boolean) ?: true, { e.setSetting("vibrate", it) })
            CheckRow("Do Not Disturb on Watch", (s["dnd"] as? Boolean) ?: false, { e.setSetting("dnd", it) })
        }
        if (hist.isNotEmpty()) {
            SectionTitle("Recent")
            hist.take(15).forEach { (a, t, b) -> WhiteCard(pad = 12.dp) { Tx(a, T.BodySm, P.OnSurfaceVariant); Tx(t, T.Title, P.Navy); if (b.isNotEmpty()) Tx(b.take(120), T.BodySm, P.OnSurfaceVariant) } }
        }
    }
}

@Composable
fun QuickSettingsScreen(e: Engine, nv: Nv) {
    val s by e.osSettings.collectAsState(); val st by e.state.collectAsState()
    val on = st == LinkState.CONNECTED
    var flash by remember { mutableStateOf(false) }
    var bri by remember { mutableStateOf(0f) }
    val cur = (s["brightness"] as? Number)?.toFloat() ?: 70f
    Screen("Quick Settings", "PRISM OS Tiles", { nv.back() }, trailing = { RoundBtn("settings", { nv.go("devsettings") }) }) {
        val tiles = listOf(
            Triple("wifi", "PRISM Link", on) to (if (on) "Connected" else "Offline"),
            Triple("do_not_disturb_on", "Do Not Disturb", (s["dnd"] as? Boolean) ?: false) to (if ((s["dnd"] as? Boolean) == true) "On" else "Off"),
            Triple("battery_saver", "Battery Saver", (s["battery_saver"] as? Boolean) ?: false) to (if ((s["battery_saver"] as? Boolean) == true) "On" else "Off"),
            Triple("vibration", "Vibration", (s["vibrate"] as? Boolean) ?: true) to (if ((s["vibrate"] as? Boolean) == false) "Off" else "On"),
            Triple("flashlight_on", "Flashlight", flash) to "AMOLED White",
            Triple("screen_lock_portrait", "Raise to Wake", (s["wake_gesture"] as? Boolean) ?: true) to (if ((s["wake_gesture"] as? Boolean) == false) "Disabled" else "Enabled"))
        val acts = listOf<() -> Unit>(
            { if (on) e.disconnect() else e.reconnectSaved() },
            { e.setSetting("dnd", !((s["dnd"] as? Boolean) ?: false)) },
            { e.setSetting("battery_saver", !((s["battery_saver"] as? Boolean) ?: false)) },
            { e.setSetting("vibrate", !((s["vibrate"] as? Boolean) ?: true)) },
            { flash = !flash; e.fire(com.prism.glass.link.Msg.flash(flash)); if (flash) e.go("flashlight") },
            { e.setSetting("wake_gesture", !((s["wake_gesture"] as? Boolean) ?: true)) })
        for (r in 0 until 3) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in 0 until 2) {
                    val i = r * 2 + c; val (t, sub) = tiles[i]; val (ic, name, active) = t
                    val body: @Composable () -> Unit = {
                        Ic(ic, 22.dp, P.Navy); Tx(name, T.Title, P.Navy); Tx(sub, T.BodySm, P.Navy.copy(alpha = 0.8f))
                    }
                    if (active) AccentCard(Modifier.weight(1f), onClick = acts[i]) { body() } else WhiteCard(Modifier.weight(1f), onClick = acts[i]) { body() }
                }
            }
        }
        WhiteCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Tx("Display Brightness", T.Title, P.Navy); Tx("${(if (bri > 0f) bri else cur).toInt()}%", T.Mono, P.LightPrimary) }
            NavySlider(if (bri > 0f) bri else cur, 5f..100f, { bri = it }, { e.setSetting("brightness", bri.toInt()); bri = 0f })
            if (!on) Tx("Connect to PRISM OS to apply.", T.BodySm, P.OnSurfaceVariant)
        }
    }
}
