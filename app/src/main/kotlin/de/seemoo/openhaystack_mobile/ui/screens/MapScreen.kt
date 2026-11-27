package de.seemoo.openhaystack_mobile.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import de.seemoo.openhaystack_mobile.model.Beacon
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon

@Composable
fun MapScreen(
    beacons: List<Beacon>,
    onBeaconClick: (Beacon) -> Unit
) {
    val beaconsWithLoc = beacons.filter { it.lastLocation != null }

    val defaultCenter = if (beaconsWithLoc.isNotEmpty()) {
        val loc = beaconsWithLoc.first().lastLocation!!
        GeoPoint(loc.latitude, loc.longitude)
    } else {
        GeoPoint(50.0, 8.5) // Default sample coordinates
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                MapView(context).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(13.0)
                    controller.setCenter(defaultCenter)
                }
            },
            update = { mapView ->
                mapView.overlays.clear()

                for (beacon in beaconsWithLoc) {
                    val loc = beacon.lastLocation ?: continue
                    val point = GeoPoint(loc.latitude, loc.longitude)

                    // Accuracy Circle Overlay
                    val circlePoints = Polygon.pointsAsCircle(point, loc.accuracy)
                    val polygon = Polygon(mapView)
                    polygon.points = circlePoints

                    val colorInt = beacon.colorValue.toInt()
                    val fillColor = AndroidColor.argb(
                        50,
                        AndroidColor.red(colorInt),
                        AndroidColor.green(colorInt),
                        AndroidColor.blue(colorInt)
                    )
                    polygon.fillColor = fillColor
                    polygon.strokeColor = colorInt
                    polygon.strokeWidth = 3f
                    mapView.overlays.add(polygon)

                    // Beacon Marker Overlay
                    val marker = Marker(mapView)
                    marker.position = point
                    marker.title = beacon.name
                    marker.snippet = "Accuracy: ±${loc.accuracy.toInt()}m"
                    marker.setOnMarkerClickListener { _, _ ->
                        onBeaconClick(beacon)
                        true
                    }
                    mapView.overlays.add(marker)
                }

                mapView.invalidate()
            }
        )

        if (beaconsWithLoc.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .align(Alignment.TopCenter),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Text(
                    text = "No location reports yet. Tap \"Fetch Locations\" on the beacons dashboard to query Apple Find My network.",
                    modifier = Modifier.padding(16.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
