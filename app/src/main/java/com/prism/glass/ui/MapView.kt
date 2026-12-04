package com.prism.glass.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.prism.glass.data.Dest
import com.prism.glass.data.Route
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

/** OpenStreetMap view: shows the destination pin and route line; tapping the map picks a destination. */
@Composable
fun RouteMap(startLat: Double, startLon: Double, dest: Dest?, route: Route?, height: Dp = 280.dp, onTap: ((Dest) -> Unit)? = null) {
    AndroidView(
        modifier = Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(24.dp)),
        factory = { ctx ->
            MapView(ctx).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(14.0)
                controller.setCenter(GeoPoint(startLat, startLon))
            }
        },
        update = { mv ->
            mv.overlays.clear()
            if (onTap != null) {
                mv.overlays.add(MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                        onTap(Dest(String.format("Pinned place (%.4f, %.4f)", p.latitude, p.longitude), p.latitude, p.longitude)); return true
                    }
                    override fun longPressHelper(p: GeoPoint): Boolean = false
                }))
            }
            if (route != null) {
                val line = Polyline(mv)
                line.setPoints(route.points.map { GeoPoint(it.first, it.second) })
                line.outlinePaint.color = 0xFF121826.toInt(); line.outlinePaint.strokeWidth = 12f
                mv.overlays.add(line)
            }
            if (dest != null) {
                val m = Marker(mv); m.position = GeoPoint(dest.lat, dest.lon); m.title = dest.name.take(40)
                mv.overlays.add(m)
                if (route != null && route.points.size > 1) {
                    val box = org.osmdroid.util.BoundingBox.fromGeoPoints(route.points.map { GeoPoint(it.first, it.second) })
                    mv.post { mv.zoomToBoundingBox(box.increaseByScale(1.3f), false) }
                } else mv.controller.setCenter(GeoPoint(dest.lat, dest.lon))
            }
            mv.invalidate()
        },
        onRelease = { it.onDetach() }
    )
}
