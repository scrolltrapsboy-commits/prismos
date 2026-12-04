package com.prism.glass.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.prism.glass.engine.Engine
import com.prism.glass.link.LinkState
import org.json.JSONArray

/** One of the 40 PRISM OS faces as listed in faces.json. */
class FaceInfo(val index: Int, val id: Int, val name: String, val kind: String, val layout: String, val palette: String, val file: String)

@Composable
fun rememberFaces(): List<FaceInfo> {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    return remember {
        val arr = JSONArray(ctx.assets.open("faces.json").bufferedReader().use { it.readText() })
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            FaceInfo(i, o.getInt("id"), o.getString("name"), o.getString("kind"), o.getString("layout"), o.getString("palette"), o.getString("file"))
        }
    }
}

fun cap(s: String) = s.replaceFirstChar { it.uppercase() }

fun ago(ms: Long?): String {
    if (ms == null) return "Not synced"
    val s = (System.currentTimeMillis() - ms) / 1000
    return when { s < 10 -> "just now"; s < 60 -> "$s s ago"; s < 3600 -> "${s / 60} min ago"; else -> "${s / 3600} h ago" }
}

fun num(n: Int?): String = if (n == null) "--" else String.format("%,d", n)

/** Live PRISM OS screen (410x502). With [interactive] taps and swipes go straight to the OS. */
@Composable
fun WatchPreview(e: Engine, height: Dp = 300.dp, interactive: Boolean = false, modifier: Modifier = Modifier) {
    val fr by e.frame.collectAsState()
    val st by e.state.collectAsState()
    DisposableEffect(Unit) { e.watchFrames(true); onDispose { e.watchFrames(false) } }
    var size by remember { mutableStateOf(androidx.compose.ui.unit.IntSize(1, 1)) }
    val ph = faceAsset("faces/face_01.png")
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(24.dp)).background(P.SlateTop.copy(alpha = 0.4f)), contentAlignment = Alignment.Center) {
        val shown = if (st == LinkState.CONNECTED) fr?.asImageBitmap() else null
        val img = shown ?: ph
        if (img != null) {
            var m = Modifier.height(height - 16.dp).aspectRatio(410f / 502f).clip(RoundedCornerShape(20.dp)).onSizeChanged { size = it }
            if (interactive && shown != null) {
                m = m.pointerInput(Unit) { detectTapGestures { o -> e.tap((o.x / size.width * 410).toInt(), (o.y / size.height * 502).toInt()) } }
                    .pointerInput(Unit) {
                        var dx = 0f; var dy = 0f
                        detectDragGestures(onDragStart = { dx = 0f; dy = 0f }, onDragEnd = {
                            if (Math.abs(dx) > 60 || Math.abs(dy) > 60) {
                                e.swipe(if (Math.abs(dx) > Math.abs(dy)) (if (dx > 0) "right" else "left") else (if (dy > 0) "down" else "up"))
                            }
                        }) { _, d -> dx += d.x; dy += d.y }
                    }
            }
            Image(img, "PRISM OS screen", m, contentScale = ContentScale.Fit)
        }
    }
}
