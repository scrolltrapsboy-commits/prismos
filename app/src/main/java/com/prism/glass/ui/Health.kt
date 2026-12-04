package com.prism.glass.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.prism.glass.engine.Engine
import com.prism.glass.link.LinkState

@Composable
private fun SampleCard(e: Engine) {
    val metrics by e.osMetrics.collectAsState(); val st by e.state.collectAsState()
    val loaded = "heart_rate" in metrics
    GlassCard {
        Tx("Sensor data", T.Title)
        Tx("A phone has no heart-rate, SpO2 or sleep sensor, and PRISM OS runs as a simulator, so these screens stay empty until real readings exist. You can show labelled SAMPLE data on the OS screens to check the layouts.", T.BodySm, P.White.copy(alpha = 0.85f))
        PillBtn(if (loaded) "Remove sample data" else "Show sample data on PRISM OS", { e.loadSampleHealth(!loaded) }, if (loaded) B.Ghost else B.Accent, enabled = st == LinkState.CONNECTED)
    }
}

@Composable
fun HealthScreen(e: Engine, nv: Nv) {
    val st by e.state.collectAsState(); val steps by e.steps.collectAsState(); val metrics by e.osMetrics.collectAsState()
    val on = st == LinkState.CONNECTED
    var editGoal by remember { mutableStateOf(false) }
    var goalText by remember { mutableStateOf(e.prefs.stepGoal.toString()) }
    Screen("Health & Fitness", "PRISM OS telemetry", nav = true, trailing = { RoundBtn("wifi", { nv.go("device") }); RoundBtn("notifications", { nv.go("notifications") }) }) {
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column { Tx(if (on) "PRISM OS linked" else "Awaiting PRISM OS", T.Title); Tx(if (on) "Steps come from this phone. Other vitals show once real data exists." else "Pair with PRISM OS to push steps to the watch.", T.BodySm, P.White.copy(alpha = 0.85f)) }
            }
            if (!on) PillBtn("Connect", { nv.go("pairing") }, B.Accent)
        }
        WhiteCard(onClick = { nv.go("activity") }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { IconCircle("directions_walk"); Ic("north_east", 20.dp, P.Navy) }
            Tx("Steps & Workouts", T.Title, P.Navy); Tx("${num(steps)} / ${e.prefs.stepGoal / 1000}k", T.Headline, P.Navy); Tx("Goal • Distance • kcal", T.BodySm, P.OnSurfaceVariant)
        }
        WhiteCard(onClick = { nv.go("heart") }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { IconCircle("favorite"); Ic("north_east", 20.dp, P.Navy) }
            Tx("Heart Rate & SpO2", T.Title, P.Navy); Tx(if ("heart_rate" in metrics) "Sample data" else "-- bpm", T.Headline, P.Navy); Tx("Tap for live & history", T.BodySm, P.OnSurfaceVariant)
        }
        WhiteCard(onClick = { nv.go("sleep") }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { IconCircle("bedtime"); Tx("--h --m →", T.Label, P.LightPrimary) }
            Tx("Sleep & Stages", T.Title, P.Navy); Tx("Deep, Light, REM & Weekly Analysis", T.BodySm, P.OnSurfaceVariant)
        }
        SampleCard(e)
        WhiteCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Tx("Personal Goals", T.Title, P.Navy); Tx("Edit →", T.Label, P.LightPrimary, Modifier.clickable { goalText = e.prefs.stepGoal.toString(); editGoal = true }.padding(8.dp)) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Tx(num(e.prefs.stepGoal), T.Headline, P.Navy); Tx("Steps", T.BodySm, P.OnSurfaceVariant) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Tx("450", T.Headline, P.Navy); Tx("Active kcal", T.BodySm, P.OnSurfaceVariant) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Tx("8h 00m", T.Headline, P.Navy); Tx("Sleep", T.BodySm, P.OnSurfaceVariant) }
            }
        }
    }
    if (editGoal) {
        AlertDialog(
            onDismissRequest = { editGoal = false },
            title = { Text("Daily step goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose a goal between 1,000 and 50,000 steps.")
                    androidx.compose.material3.OutlinedTextField(value = goalText, onValueChange = { goalText = it.filter(Char::isDigit).take(5) }, singleLine = true, label = { Text("Steps") })
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(5000, 8000, 10000, 12000).forEach { value ->
                            TextButton(onClick = { goalText = value.toString() }) { Text("${value / 1000}k") }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { goalText.toIntOrNull()?.takeIf { it in 1000..50000 }?.let { e.setStepGoal(it) }; editGoal = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editGoal = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun HeartScreen(e: Engine, nv: Nv) {
    val metrics by e.osMetrics.collectAsState()
    val s = "heart_rate" in metrics
    Screen("Heart Rate & SpO2", "PRISM OS", { nv.back() }) {
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Ic("favorite", 20.dp, P.Accent); Tx("HEART RATE", T.Mono, P.Accent) }
                Tx(if (s) "Sample data" else "No sensor", T.BodySm)
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Tx(if (s) "72" else "--", T.Display); Tx("bpm", T.Title, P.White.copy(alpha = 0.8f)) }
            Tx(if (s) "Labelled sample values are showing on the PRISM OS Heart rate screen." else "PRISM OS has no optical sensor in the simulator, so no live readings exist.", T.BodySm, P.White.copy(alpha = 0.85f))
        }
        WhiteCard { Tx("Heart Rate History", T.Title, P.Navy); Tx("24h Range", T.BodySm, P.OnSurfaceVariant); Tx(if (s) "Sample series on the watch screen." else "No heart-rate history yet.", T.Body, P.OnSurfaceVariant) }
        WhiteCard { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Ic("air", 20.dp, P.LightPrimary); Tx("Blood Oxygen (SpO2)", T.Title, P.Navy) }
            Tx(if (s) "98%" else "-- %", T.Headline, P.Navy); Tx("On-demand & overnight spot checks need a real sensor.", T.BodySm, P.OnSurfaceVariant) }
        SampleCard(e)
    }
}

@Composable
fun SleepScreen(e: Engine, nv: Nv) {
    val metrics by e.osMetrics.collectAsState()
    val s = "sleep" in metrics
    Screen("Sleep Analysis", "Stages & Weekly Trends", { nv.back() }) {
        GlassCard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Ic("bedtime", 20.dp, P.Accent); Tx("SLEEP OVERVIEW", T.Mono, P.Accent) }
            Tx("Last Night", T.BodySm, P.White.copy(alpha = 0.85f)); Tx(if (s) "7h 12m (sample)" else "--h --m", T.Display)
            Tx(if (s) "Labelled sample data is showing on the PRISM OS Sleep screen." else "Sleep stage logs are unavailable: no sleep sensor feeds PRISM OS.", T.BodySm, P.White.copy(alpha = 0.85f))
        }
        WhiteCard {
            Tx("Sleep Stages", T.Title, P.Navy)
            KV("Deep Sleep", if (s) "1h 36m" else "--m"); KV("Light Sleep", if (s) "4h 40m" else "--m"); KV("REM", "--m"); KV("Awake", if (s) "56m" else "--m", divider = false)
        }
        WhiteCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Tx("Weekly Sleep Analysis", T.Title, P.Navy); Tx("7 Days", T.BodySm, P.OnSurfaceVariant) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { for (d in "MTWTFSS") Tx("$d", T.BodySm, P.OnSurfaceVariant) }
        }
        SampleCard(e)
    }
}

@Composable
fun ActivityScreen(e: Engine, nv: Nv) {
    val steps by e.steps.collectAsState(); val st by e.state.collectAsState()
    val on = st == LinkState.CONNECTED
    Screen("Activity & Workouts", "Steps, Goals & Exercise Modes", { nv.back() }, trailing = { Tx("Goal: ${e.prefs.stepGoal / 1000}k", T.Mono, P.Accent) }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WhiteCard(Modifier.weight(1f), pad = 12.dp, round = false) { Tx("Steps", T.BodySm, P.OnSurfaceVariant); Tx(num(steps), T.Title, P.Navy) }
            WhiteCard(Modifier.weight(1f), pad = 12.dp, round = false) { Tx("Distance", T.BodySm, P.OnSurfaceVariant); Tx(steps?.let { "~${Math.round(it * 0.7) / 1000.0} km" } ?: "-- km", T.Title, P.Navy) }
            WhiteCard(Modifier.weight(1f), pad = 12.dp, round = false) { Tx("Calories", T.BodySm, P.OnSurfaceVariant); Tx(steps?.let { "~${Math.round(it * 0.04)} kcal" } ?: "-- kcal", T.Title, P.Navy) }
        }
        Tx("Steps come from your phone's step counter; distance and calories are estimates.", T.BodySm, P.White.copy(alpha = 0.85f))
        SectionTitle("Exercise Modes")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((ic, lab) in listOf("directions_run" to "Run", "directions_bike" to "Cycle", "fitness_center" to "Strength")) {
                WhiteCard(Modifier.weight(1f), onClick = { if (on) e.go("activities") }, pad = 12.dp) { IconCircle(ic); Tx(lab, T.Title, P.Navy); Tx("Start on Watch", T.BodySm, P.OnSurfaceVariant) }
            }
        }
        SectionTitle("Workout & Activity History")
        WhiteCard { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Ic("history", 20.dp, P.LightPrimary); Tx("No synced workouts yet", T.Title, P.Navy) }
            Tx("Start a workout on PRISM OS; its records stay on the OS screen.", T.BodySm, P.OnSurfaceVariant) }
        PillBtn("Open Records on PRISM OS", { e.go("activity_records") }, B.Navy, enabled = on)
    }
}
