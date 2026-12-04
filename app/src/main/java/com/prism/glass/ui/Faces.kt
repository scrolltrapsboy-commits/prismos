package com.prism.glass.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.prism.glass.engine.Engine
import com.prism.glass.link.LinkState

object FaceSel { var index by mutableStateOf(0) }

private val LAYOUT_NAMES = mapOf("a_classic" to "Classic", "a_minimal" to "Dots", "a_roman" to "Roman", "a_sport" to "Sport", "a_orbit" to "Orbit", "a_chrono" to "Chrono",
    "d_stack" to "Stack", "d_wide" to "Wide", "d_card" to "Card", "d_rings" to "Rings", "d_weather" to "Sky", "d_health" to "Vitals", "h_dial" to "Hybrid", "h_bar" to "Split")

@Composable
private fun FaceImage(f: FaceInfo, modifier: Modifier = Modifier) {
    val img = faceAsset(f.file)
    if (img != null) Image(img, f.name, modifier, contentScale = ContentScale.Fit)
}

@Composable
fun FacesScreen(e: Engine, nv: Nv) {
    val faces = rememberFaces()
    val settings by e.osSettings.collectAsState()
    val active = (settings["face40"] as? Number)?.toInt() ?: e.prefs.activeFace
    var filter by remember { mutableStateOf("All") }
    var pal by remember { mutableStateOf("All") }
    val shown = faces.filter { f ->
        (filter == "All" || (filter == "Sport" && f.layout == "a_sport") || f.kind.equals(filter, true)) && (pal == "All" || f.palette == pal)
    }
    Screen("Watch Faces", "PRISM OS • 40 Faces", nav = true, trailing = { RoundBtn("palette", { nv.go("studio") }) }) {
        AccentCard(onClick = { nv.go("studio") }) {
            Tx("STUDIO", T.Mono, P.OnAccent); Tx("Custom Watch Face Studio", T.Headline, P.OnAccent)
            Tx("Pick any of 14 layouts and 12 palettes and see it on PRISM OS.", T.BodySm, P.OnAccent)
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Tx("Create in Studio", T.Label, P.OnAccent); Ic("arrow_forward", 18.dp, P.OnAccent) }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (k in listOf("All", "Analog", "Digital", "Hybrid", "Sport")) Chip(if (k == "All") "All (${faces.size})" else k, filter == k, { filter = k })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Tx("PRISM OS Palettes", T.Title); Tx("12 themes", T.BodySm, P.White.copy(alpha = 0.8f)) }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (p in listOf("All") + faces.map { it.palette }.distinct()) Chip(cap(p), pal == p, { pal = p })
        }
        shown.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { f ->
                    WhiteCard(Modifier.weight(1f), pad = 10.dp, onClick = { FaceSel.index = f.index; nv.go("facedetail") }) {
                        Box(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(20.dp)).background(P.Navy), contentAlignment = Alignment.Center) { FaceImage(f, Modifier.height(210.dp)) }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column { Tx(f.name, T.Title, P.Navy, maxLines = 1); Tx("${cap(f.kind)} • ${LAYOUT_NAMES[f.layout]}", T.BodySm, P.OnSurfaceVariant) }
                            if (f.index == active) Ic("check_circle", 18.dp, P.Success)
                        }
                    }
                }
                if (row.size == 1) Box(Modifier.weight(1f)) {}
            }
        }
    }
}

@Composable
fun FaceDetailScreen(e: Engine, nv: Nv) {
    val faces = rememberFaces(); val f = faces[FaceSel.index.coerceIn(0, faces.size - 1)]
    val st by e.state.collectAsState(); val settings by e.osSettings.collectAsState()
    val active = (settings["face40"] as? Number)?.toInt() ?: e.prefs.activeFace
    var fav by remember { mutableStateOf(e.prefs.favFaces.split(",").contains(f.index.toString())) }
    val on = st == LinkState.CONNECTED
    Screen(f.name, "410×502 AMOLED Native", { nv.back() }, trailing = {
        RoundBtn(if (fav) "star" else "favorite", {
            val set = e.prefs.favFaces.split(",").filter { it.isNotEmpty() }.toMutableSet()
            if (!set.remove(f.index.toString())) set.add(f.index.toString()); e.prefs.favFaces = set.joinToString(","); fav = set.contains(f.index.toString())
        })
    }) {
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Tx("PRISM OS", T.Mono, P.Accent); Tx(if (on) "Linked" else "Offline", T.Mono, P.White) }
            Box(Modifier.fillMaxWidth().height(380.dp).clip(RoundedCornerShape(24.dp)).background(P.Navy), contentAlignment = Alignment.Center) { FaceImage(f, Modifier.height(370.dp)) }
            Tx("${LAYOUT_NAMES[f.layout]} • ${cap(f.palette)}", T.Headline); Tx("${cap(f.kind)} face rendered by PRISM OS", T.BodySm, P.White.copy(alpha = 0.85f))
        }
        WhiteCard {
            Tx("14 PRISM OS Layouts", T.Title, P.Navy); Tx("6 Analog • 6 Digital • 2 Hybrid", T.BodySm, P.OnSurfaceVariant)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { for ((k, v) in LAYOUT_NAMES) Tx(v, T.BodySm, if (k == f.layout) P.OnAccent else P.Navy, Modifier.clip(CircleShape).background(if (k == f.layout) P.Accent else P.Container).padding(horizontal = 12.dp, vertical = 6.dp)) }
            Tx("12 PRISM OS Palettes • 40 Curated Faces", T.BodySm, P.OnSurfaceVariant)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (p in faces.map { it.palette }.distinct()) Tx(cap(p), T.BodySm, if (p == f.palette) P.OnAccent else P.Navy, Modifier.clip(CircleShape).background(if (p == f.palette) P.Accent else P.Container).padding(horizontal = 12.dp, vertical = 6.dp)) }
        }
        GlassCard {
            Tx("Transfer Status", T.Title); Tx(if (f.index == active) "Selected in PRISM OS simulator" else if (on) "Ready to select in simulator" else "Awaiting PRISM OS simulator connection", T.Body, P.Accent)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillBtn("Customize", { nv.go("studio") }, B.Ghost, icon = "edit", modifier = Modifier.weight(1f))
            PillBtn("Apply to simulator", { e.selectFace(f.index) }, B.Accent, icon = "watch", modifier = Modifier.weight(1f), enabled = on)
        }
    }
}

@Composable
fun FaceManagerScreen(e: Engine, nv: Nv) {
    val faces = rememberFaces(); val st by e.state.collectAsState(); val settings by e.osSettings.collectAsState()
    val active = (settings["face40"] as? Number)?.toInt() ?: e.prefs.activeFace
    var slots by remember { mutableStateOf(e.prefs.flagSlots()) }
    var tab by remember { mutableStateOf("Downloaded") }
    val favs = e.prefs.favFaces.split(",").mapNotNull { it.toIntOrNull() }
    Screen("Face Manager", "Saved, Favourites & Creations", { nv.back() }, trailing = { PillBtn("+ New Face", { nv.go("studio") }, B.Accent) }) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (k in listOf("Downloaded", "Favourites", "My Creations")) Chip(k, tab == k, { tab = k }) }
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Tx("PRISM OS Slots", T.Title); MonoTag("${slots.size} / 3") }
            Tx("${slots.size} of 3 stored face slots used (kept on this phone).", T.BodySm, P.White.copy(alpha = 0.85f))
        }
        val list = when (tab) { "Favourites" -> favs; "My Creations" -> emptyList(); else -> slots }
        if (list.isEmpty()) WhiteCard { Tx(if (tab == "My Creations") "No creations yet. Studio picks are saved from Face Studio." else "Nothing here yet. Open a face and save it.", T.Body, P.OnSurfaceVariant) }
        list.forEach { idx ->
            val f = faces[idx]
            WhiteCard(pad = 12.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(84.dp).clip(RoundedCornerShape(16.dp)).background(P.Navy), contentAlignment = Alignment.Center) { FaceImage(f, Modifier.size(80.dp)) }
                    Column(Modifier.weight(1f)) { Tx(f.name, T.Title, P.Navy); Tx("410×502 • ${cap(f.kind)}", T.BodySm, P.OnSurfaceVariant) }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PillBtn(if (idx == active) "Applied" else "Apply", { e.selectFace(idx) }, B.Navy, enabled = st == LinkState.CONNECTED && idx != active)
                        if (tab == "Downloaded") Tx("Remove", T.BodySm, P.Error, Modifier.clickable { slots = slots - idx; e.prefs.saveSlots(slots) })
                    }
                }
            }
        }
    }
}

@Composable
fun StudioScreen(e: Engine, nv: Nv) {
    val faces = rememberFaces(); val st by e.state.collectAsState()
    val layouts = faces.map { it.layout }.distinct(); val pals = faces.map { it.palette }.distinct()
    var lay by remember { mutableStateOf(faces[FaceSel.index].layout) }
    var pal by remember { mutableStateOf(faces[FaceSel.index].palette) }
    val match = faces.firstOrNull { it.layout == lay && it.palette == pal }
    var slots by remember { mutableStateOf(e.prefs.flagSlots()) }
    Screen("Watch Face Studio", "PRISM OS • LIVE", { nv.back() }, trailing = { Tx("410×502 Native", T.Mono, P.Accent) }) {
        GlassCard {
            Box(Modifier.fillMaxWidth().height(380.dp).clip(RoundedCornerShape(24.dp)).background(P.Navy), contentAlignment = Alignment.Center) {
                if (match != null) FaceImage(match, Modifier.height(370.dp)) else Tx("This layout and palette pair is not one of the 40 curated faces.", T.Body, P.White.copy(alpha = 0.85f), Modifier.padding(24.dp))
            }
            Tx("Target: 410×502 AMOLED Native", T.Mono, P.Accent)
        }
        WhiteCard {
            Tx("Clock Layout", T.Title, P.Navy)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (l in layouts) Chip(LAYOUT_NAMES[l] ?: l, lay == l, { lay = l }) }
            Tx("Background & Accent", T.Title, P.Navy)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (p in pals) Chip(cap(p), pal == p, { pal = p }) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillBtn("Save to slot", { match?.let { if (!slots.contains(it.index)) { slots = (slots + it.index).takeLast(3); e.prefs.saveSlots(slots) } } }, B.Ghost, icon = "bookmark", modifier = Modifier.weight(1f), enabled = match != null)
            PillBtn("Apply to simulator", { match?.let { e.selectFace(it.index) } }, B.Accent, trailingIcon = "arrow_forward", modifier = Modifier.weight(1f), enabled = match != null && st == LinkState.CONNECTED)
        }
    }
}
