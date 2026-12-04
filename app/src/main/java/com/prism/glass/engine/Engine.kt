package com.prism.glass.engine

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.util.Base64
import com.prism.glass.data.Dest
import com.prism.glass.data.Match
import com.prism.glass.data.Nav
import com.prism.glass.data.Route
import com.prism.glass.data.Sports
import com.prism.glass.data.Weather
import com.prism.glass.data.WeatherNow
import com.prism.glass.link.LinkState
import com.prism.glass.link.Msg
import com.prism.glass.link.PrismLink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Calendar

class NavState(val dest: Dest, val route: Route, val stepIndex: Int, val remainingM: Double, val remainingS: Double, val done: Boolean)

/** Owns the PRISM OS link and every automatic feed (weather, scores, steps, navigation, notifications). */
@SuppressLint("MissingPermission")
class Engine(private val app: Context) {
    val prefs = Prefs(app)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val link = PrismLink()

    val state = MutableStateFlow(LinkState.IDLE)
    val detail = MutableStateFlow("Not connected")
    val frame = MutableStateFlow<Bitmap?>(null)
    val osScreen = MutableStateFlow("")
    val osSettings = MutableStateFlow<Map<String, Any>>(emptyMap())
    val osMetrics = MutableStateFlow<List<String>>(emptyList())
    val osNotifCount = MutableStateFlow(0)
    val lastSync = MutableStateFlow<Long?>(null)
    val steps = MutableStateFlow<Int?>(null)
    val weather = MutableStateFlow<WeatherNow?>(null)
    val weatherErr = MutableStateFlow<String?>(null)
    val matches = MutableStateFlow<List<Match>>(emptyList())
    val nav = MutableStateFlow<NavState?>(null)
    val navErr = MutableStateFlow<String?>(null)
    val picked = MutableStateFlow<Dest?>(null)
    val preview = MutableStateFlow<Route?>(null)
    val previewBusy = MutableStateFlow(false)
    val log = MutableStateFlow<List<String>>(emptyList())
    val notifHistory = MutableStateFlow<List<Triple<String, String, String>>>(emptyList())

    private var feeds: Job? = null
    private var retry = 0
    private var wantLink = false
    private var lastSportsKey = ""
    private var lastNavPush = 0L
    private var stepSensor: SensorEventListener? = null
    private var frameWatchers = 0
    private var frameJob: Job? = null

    private fun note(s: String) { log.value = (listOf(s) + log.value).take(60) }

    // ------------------------------------------------------------------ connection
    fun connect(host: String, port: Int, code: String) {
        prefs.host = host; prefs.port = port; prefs.code = code
        wantLink = true
        attempt()
    }

    fun reconnectSaved() {
        if (prefs.host.isNotEmpty() && prefs.code.isNotEmpty() && state.value != LinkState.CONNECTED) connect(prefs.host, prefs.port, prefs.code)
    }

    private fun attempt() {
        state.value = LinkState.CONNECTING; detail.value = "Connecting to ${prefs.host}:${prefs.port}"
        scope.launch {
            try {
                val hello = link.open(prefs.host, prefs.port, prefs.code)
                retry = 0
                state.value = LinkState.CONNECTED; detail.value = "Connected to ${hello.optString("note", "PRISM OS")}"
                note("link open")
                onOpen()
            } catch (e: Exception) {
                note("link failed: ${e.message}")
                handleDrop(e.message ?: "connection failed")
            }
        }
    }

    private fun handleDrop(why: String) {
        link.close()
        feeds?.cancel()
        if (!wantLink) { state.value = LinkState.IDLE; detail.value = "Disconnected"; return }
        if (retry >= 6) { state.value = LinkState.FAILED; detail.value = "Could not reach PRISM OS: $why"; return }
        val d = minOf(30000L, 1000L shl retry); retry++
        state.value = LinkState.CONNECTING; detail.value = "Reconnecting in ${d / 1000}s"
        scope.launch { delay(d); if (wantLink) attempt() }
    }

    fun disconnect() {
        wantLink = false; feeds?.cancel(); link.close()
        state.value = LinkState.IDLE; detail.value = "Disconnected"
    }

    private suspend fun onOpen() {
        val c = Calendar.getInstance()
        val off = c.timeZone.getOffset(c.timeInMillis) / 60000
        send(Msg.time(System.currentTimeMillis(), off))
        // push any steps/weather/sports/nav we already have immediately, then start the automatic loops
        steps.value?.let { pushSteps(it) }
        weather.value?.let { pushWeather(it) }
        startFeeds()
        send(Msg.frame())
    }

    // ------------------------------------------------------------------ sending
    suspend fun send(m: JSONObject): JSONObject? {
        return try {
            val r = link.call(m)
            if (r.optBoolean("ok")) {
                r.optJSONObject("state")?.let { applyState(it) }
                val png = r.optString("png", "")
                if (png.isNotEmpty()) {
                    // PNG decoding can be expensive; keep it off the UI thread so
                    // incoming simulator frames never stall Compose input/animations.
                    val decoded = withContext(Dispatchers.Default) {
                        val bytes = Base64.decode(png, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    }
                    decoded?.let { frame.value = it }
                }
                lastSync.value = System.currentTimeMillis()
            } else note("${m.optString("op")}: ${r.optString("error")}")
            r
        } catch (e: Exception) {
            if (state.value == LinkState.CONNECTED) { note("link lost: ${e.message}"); handleDrop(e.message ?: "lost") }
            null
        }
    }

    fun fire(m: JSONObject) { scope.launch { send(m) } }

    private fun applyState(s: JSONObject) {
        osScreen.value = s.optString("screen")
        osNotifCount.value = s.optInt("notifications")
        val ms = s.optJSONArray("metrics")
        val l = ArrayList<String>()
        if (ms != null) for (i in 0 until ms.length()) l.add(ms.getString(i))
        osMetrics.value = l
        val st = s.optJSONObject("settings")
        if (st != null) {
            val m = HashMap<String, Any>()
            for (k in st.keys()) m[k] = st.get(k)
            osSettings.value = m
        }
    }

    // ------------------------------------------------------------------ OS settings (brightness etc.)
    fun setSetting(key: String, value: Any) {
        osSettings.value = osSettings.value + (key to value)
        fire(Msg.setting(key, value))
    }

    fun settingInt(key: String, d: Int): Int = (osSettings.value[key] as? Number)?.toInt() ?: d
    fun settingBool(key: String, d: Boolean): Boolean = (osSettings.value[key] as? Boolean) ?: d

    fun selectFace(index: Int) { prefs.activeFace = index; setSetting("face40", index) }
    fun go(screen: String) = fire(Msg.goto(screen))
    fun tap(x: Int, y: Int) = fire(Msg.tap(x, y))
    fun swipe(d: String) = fire(Msg.swipe(d))
    fun osBack() = fire(Msg.back())

    /** Keeps the preview frame fresh while a screen that shows it is visible. */
    fun watchFrames(on: Boolean) {
        frameWatchers = maxOf(0, frameWatchers + if (on) 1 else -1)
        if (frameWatchers > 0 && frameJob == null) {
            frameJob = scope.launch {
                while (frameWatchers > 0) {
                    if (state.value == LinkState.CONNECTED) send(Msg.frame())
                    delay(1000)
                }
                frameJob = null
            }
        }
    }

    // ------------------------------------------------------------------ notifications
    fun mirrorPhone(app: String, title: String, body: String) {
        notifHistory.value = (listOf(Triple(app, title, body)) + notifHistory.value).take(50)
        if (prefs.mirrorPhone && state.value == LinkState.CONNECTED) fire(Msg.notify(app, if (prefs.showPreviews) title else app, if (prefs.showPreviews) body else ""))
    }

    fun testNotification() = fire(Msg.notify("PRISM CONNECT", "Test", "Hello from your phone"))

    // ------------------------------------------------------------------ automatic feeds
    private fun startFeeds() {
        feeds?.cancel()
        feeds = scope.launch {
            launch { weatherLoop() }
            launch { sportsLoop() }
            launch { startStepSensor() }
        }
    }

    private suspend fun pushWeather(w: WeatherNow) {
        val t = { c: Int -> if (prefs.fahrenheit) Math.round(c * 9.0 / 5 + 32).toInt() else c }
        send(Msg.weather(t(w.tempC), w.cond, t(w.hi), t(w.lo), w.humidity, w.windKph, w.pressure, w.sunrise, w.sunset,
            w.days.map { Triple(it.label, t(it.hi), t(it.lo)) }))
    }

    fun pushWeatherAgain() { weather.value?.let { w -> scope.launch { pushWeather(w) } } }

    private suspend fun weatherLoop() {
        while (true) { refreshWeather(); delay(10 * 60_000L) }
    }

    suspend fun refreshWeather() {
        try {
            val lat: Double; val lon: Double; val place: String
            val loc = lastKnown()
            if (loc != null) { lat = loc.latitude; lon = loc.longitude; place = prefs.city.ifEmpty { "Here" } }
            else if (prefs.city.isNotEmpty() && (prefs.cityLat != 0.0 || prefs.cityLon != 0.0)) { lat = prefs.cityLat; lon = prefs.cityLon; place = prefs.city }
            else { weatherErr.value = "Grant location or set a preferred city"; return }
            val w = Weather.fetch(lat, lon, place)
            weather.value = w; weatherErr.value = null
            if (state.value == LinkState.CONNECTED) pushWeather(w)
        } catch (e: Exception) {
            weatherErr.value = "Weather unavailable (${e.message})"
        }
    }

    fun setCity(name: String, lat: Double, lon: Double) {
        prefs.city = name; prefs.cityLat = lat; prefs.cityLon = lon
        scope.launch { refreshWeather() }
    }

    private suspend fun sportsLoop() {
        while (true) {
            try {
                val all = Sports.fetchAll()
                matches.value = all
                if (prefs.pushSports) {
                    val f = prefs.followMatch
                    val m = all.firstOrNull { it.id == f } ?: all.firstOrNull { it.live }
                    val key = m?.let { it.scoreLine() + it.status }.orEmpty()
                    if (key != lastSportsKey) {
                        lastSportsKey = key
                        if (m != null) send(Msg.sports(m.a, m.sa, m.b, m.sb, m.status)) else send(Msg.metric("sports", null))
                    }
                }
            } catch (_: Exception) {}
            delay(20_000L)
        }
    }

    fun follow(m: Match?) { prefs.followMatch = m?.id ?: ""; lastSportsKey = "" }

    fun setStepGoal(goal: Int) {
        prefs.stepGoal = goal.coerceIn(1000, 50000)
        scope.launch { pushSteps(steps.value ?: 0) }
    }

    private suspend fun pushSteps(n: Int) {
        send(Msg.steps(n, prefs.stepGoal, Math.round(n * 0.0007 * 10) / 10.0, Math.round(n * 0.04).toInt()))
    }

    private fun startStepSensor() {
        val sm = app.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: run { note("no step counter on this phone"); return }
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val day = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                if (prefs.stepBaseDay != day || e.values[0] < prefs.stepBase) { prefs.stepBaseDay = day; prefs.stepBase = e.values[0] }
                val n = (e.values[0] - prefs.stepBase).toInt()
                if (steps.value != n) { steps.value = n; if (state.value == LinkState.CONNECTED) scope.launch { pushSteps(n) } }
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        stepSensor = l
        try { sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_NORMAL) } catch (_: Exception) {}
    }

    /** Labelled sample HR / SpO2 / sleep: the phone has no such sensors, so these are demo values on the watch screens. */
    fun loadSampleHealth(on: Boolean) = fire(if (on) Msg.sampleHealth() else Msg.clearSample())

    // ------------------------------------------------------------------ navigation
    private var navJob: Job? = null
    private var locListener: LocationListener? = null

    fun lastKnown(): Location? = try {
        val lm = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
    } catch (_: SecurityException) { null }

    fun startNav(dest: Dest) {
        stopNav()
        navErr.value = null
        navJob = scope.launch {
            val me = lastKnown()
            if (me == null) { navErr.value = "No GPS fix yet. Turn on location and try again."; return@launch }
            val r = try { Nav.route(me.latitude, me.longitude, dest.lat, dest.lon) } catch (e: Exception) { navErr.value = "Route failed (${e.message})"; return@launch }
            nav.value = NavState(dest, r, 0, r.meters, r.seconds, false)
            send(Msg.goto("navigation"))
            pushNav(r, 0, r.meters, r.seconds, r.steps.getOrNull(1)?.let { Nav.dist(me.latitude, me.longitude, it.lat, it.lon) } ?: r.meters)
            val lm = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val l = object : LocationListener {
                override fun onLocationChanged(loc: Location) { onFix(loc) }
                @Deprecated("Deprecated in Java") override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
                override fun onProviderEnabled(p: String) {}
                override fun onProviderDisabled(p: String) {}
            }
            locListener = l
            try {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 3f, l)
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2000L, 8f, l)
            } catch (_: Exception) { navErr.value = "Location unavailable" }
        }
    }

    private suspend fun pushNav(r: Route, idx: Int, toEnd: Double, remS: Double, toNext: Double) {
        val st = r.steps.getOrNull(idx + 1) ?: r.steps.lastOrNull()
        send(Msg.navigation(Nav.turnOf(st?.text.orEmpty()), Nav.fmtDist(toNext), st?.street?.ifEmpty { st.text } ?: "", Nav.fmtDist(toEnd), Nav.fmtEta(remS)))
    }

    private fun onFix(loc: Location) {
        val s = nav.value ?: return
        val steps = s.route.steps
        var idx = s.stepIndex
        while (idx < steps.size - 1 && Nav.dist(loc.latitude, loc.longitude, steps[idx + 1].lat, steps[idx + 1].lon) < 25) idx++
        val next = steps.getOrNull(minOf(idx + 1, steps.size - 1)) ?: return
        val toNext = Nav.dist(loc.latitude, loc.longitude, next.lat, next.lon)
        val toEnd = Nav.dist(loc.latitude, loc.longitude, s.dest.lat, s.dest.lon)
        val remS = if (s.route.meters > 0) s.route.seconds * (toEnd / s.route.meters) else 0.0
        val done = toEnd < 30
        nav.value = NavState(s.dest, s.route, idx, toEnd, remS, done)
        val now = System.currentTimeMillis()
        if (now - lastNavPush < 1000 && !done) return
        lastNavPush = now
        scope.launch {
            if (done) { send(Msg.navigation("straight", "0 m", "Arrived", "0 m", "0 min")); send(Msg.toast("You have arrived")); stopNav(true) }
            else pushNav(s.route, idx, toEnd, remS, toNext)
        }
    }

    /** Chooses a destination and previews the route from the current position. */
    fun pick(d: Dest?) {
        picked.value = d; preview.value = null; navErr.value = null
        if (d == null) return
        val me = lastKnown() ?: run { navErr.value = "No GPS fix yet. Turn on location to preview the route."; return }
        previewBusy.value = true
        scope.launch {
            try { preview.value = Nav.route(me.latitude, me.longitude, d.lat, d.lon) } catch (ex: Exception) { navErr.value = "Route failed (${ex.message})" }
            previewBusy.value = false
        }
    }

    fun stopNav(keep: Boolean = false) {
        navJob?.cancel()
        val lm = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        try { locListener?.let { lm.removeUpdates(it) } } catch (_: Exception) {}
        locListener = null
        if (!keep) { nav.value = null; fire(Msg.metric("navigation", null)) }
    }
}
