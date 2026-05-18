@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.parisara.cycle.ui.screen.map

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.parisara.cycle.domain.model.DangerType
import com.parisara.cycle.domain.model.DangerZone
import com.parisara.cycle.domain.model.LatLng
import com.parisara.cycle.domain.model.PitStop
import com.parisara.cycle.domain.util.Co2Calculator
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourcePolicy
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

// Vivid colours chosen specifically for visibility on CyclOSM's green-heavy
// tile palette. Brand green would camouflage into parks and tree cover.
private val ROUTE_POLYLINE_ARGB = AndroidColor.rgb(0x15, 0x65, 0xC0)   // deep blue
private val MARKER_PIT_ARGB = AndroidColor.rgb(0x2E, 0x7D, 0x32)       // brand green
private val MARKER_DANGER_ARGB = AndroidColor.rgb(0xE5, 0x39, 0x35)    // warning red

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MapScreen(viewModel: MapViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pitStops by viewModel.pitStopsFlow.collectAsStateWithLifecycle()
    val dangerZones by viewModel.dangerZonesFlow.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    val permissions = rememberMultiplePermissionsState(
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
    )

    LaunchedEffect(permissions.allPermissionsGranted) {
        if (permissions.allPermissionsGranted) viewModel.onPermissionGranted()
        else permissions.launchMultiplePermissionRequest()
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    var showDangerDialog by remember { mutableStateOf(false) }
    var pendingDangerLocation by remember { mutableStateOf<LatLng?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        CycleMapView(
            modifier = Modifier.fillMaxSize(),
            center = state.userLocation ?: state.center,
            routePoints = state.routePoints,
            pitStops = pitStops,
            dangerZones = dangerZones,
            myLocationEnabled = permissions.allPermissionsGranted,
            onLongPress = { latLng ->
                pendingDangerLocation = latLng
                showDangerDialog = true
            },
        )

        if (state.isTracking) {
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Live Ride",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        StatCell("Distance", Co2Calculator.formatDistance(state.distanceMeters))
                        StatCell("CO₂ saved", Co2Calculator.formatGrams(state.co2Grams))
                        StatCell("Points", "${state.routePoints.size}")
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FloatingActionButton(
                onClick = {
                    val loc = state.userLocation
                    if (loc != null) {
                        pendingDangerLocation = loc
                        showDangerDialog = true
                    }
                },
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ) {
                Icon(Icons.Filled.Warning, contentDescription = "Pin danger zone")
            }
            ExtendedFloatingActionButton(
                onClick = {
                    if (state.isTracking) viewModel.stopRide() else viewModel.startRide()
                },
                containerColor = if (state.isTracking) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
            ) {
                Icon(
                    imageVector = if (state.isTracking) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = null,
                )
                Spacer(Modifier.width(8.dp))
                Text(if (state.isTracking) "Stop" else "Start ride", fontWeight = FontWeight.SemiBold)
            }
        }

        if (!permissions.allPermissionsGranted) {
            Card(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("We need your location", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Parisara-Cycle uses your location to map safe cycling routes, " +
                            "calculate eco-stats, and warn you about reported danger zones.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { permissions.launchMultiplePermissionRequest() }) {
                        Text("Grant location access")
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp),
        )
    }

    if (showDangerDialog) {
        DangerZoneDialog(
            onDismiss = { showDangerDialog = false; pendingDangerLocation = null },
            onConfirm = { type, note ->
                pendingDangerLocation?.let { viewModel.reportDangerZone(it, type, note) }
                showDangerDialog = false
                pendingDangerLocation = null
            },
        )
    }
}

/**
 * osmdroid MapView wrapped for Compose.
 *
 * Tiles come from CyclOSM (https://www.cyclosm.org), an OSM render tuned for
 * cyclists — bike lanes, cycle parking, and surface types are baked in.
 *
 * Marker overlays are tracked via dedicated `mutableListOf` references so we
 * can remove only what we added (avoids platform-type collection ambiguity
 * around `removeAll { predicate }`). Every state change is pushed in via a
 * `LaunchedEffect` keyed on the relevant input — recompositions stay cheap.
 */
@Composable
private fun CycleMapView(
    modifier: Modifier,
    center: LatLng,
    routePoints: List<LatLng>,
    pitStops: List<PitStop>,
    dangerZones: List<DangerZone>,
    myLocationEnabled: Boolean,
    onLongPress: (LatLng) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember {
        MapView(context).apply {
            setTileSource(cyclOsmTileSource())
            setMultiTouchControls(true)
            isHorizontalMapRepetitionEnabled = false
            isVerticalMapRepetitionEnabled = false
            controller.setZoom(15.0)
            controller.setCenter(GeoPoint(center.lat, center.lng))
        }
    }

    val routePolyline = remember {
        Polyline(mapView).apply {
            outlinePaint.color = ROUTE_POLYLINE_ARGB
            outlinePaint.strokeWidth = 14f
            outlinePaint.isAntiAlias = true
        }.also { mapView.overlays.add(it) }
    }

    val locationOverlay = remember {
        MyLocationNewOverlay(GpsMyLocationProvider(context), mapView)
    }

    val pitStopMarkers = remember { mutableListOf<Marker>() }
    val dangerMarkers = remember { mutableListOf<Marker>() }

    LaunchedEffect(Unit) {
        val receiver = object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean = false
            override fun longPressHelper(p: GeoPoint?): Boolean {
                p?.let { onLongPress(LatLng(it.latitude, it.longitude)) }
                return true
            }
        }
        mapView.overlays.add(0, MapEventsOverlay(receiver))
        mapView.invalidate()
    }

    LaunchedEffect(myLocationEnabled) {
        if (myLocationEnabled) {
            if (!mapView.overlays.contains(locationOverlay)) {
                locationOverlay.enableMyLocation()
                mapView.overlays.add(locationOverlay)
            }
        } else {
            locationOverlay.disableMyLocation()
            mapView.overlays.remove(locationOverlay)
        }
        mapView.invalidate()
    }

    LaunchedEffect(center.lat, center.lng) {
        mapView.controller.animateTo(GeoPoint(center.lat, center.lng))
    }

    LaunchedEffect(routePoints) {
        routePolyline.setPoints(routePoints.map { GeoPoint(it.lat, it.lng) })
        mapView.invalidate()
    }

    LaunchedEffect(pitStops) {
        pitStopMarkers.forEach { mapView.overlays.remove(it) }
        pitStopMarkers.clear()
        pitStops.forEach { stop ->
            val m = Marker(mapView).apply {
                position = GeoPoint(stop.location.lat, stop.location.lng)
                title = stop.name
                snippet = stop.note.ifBlank { stop.type.name.replace('_', ' ') }
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon = circleMarker(context, MARKER_PIT_ARGB)
            }
            mapView.overlays.add(m)
            pitStopMarkers.add(m)
        }
        mapView.invalidate()
    }

    LaunchedEffect(dangerZones) {
        dangerMarkers.forEach { mapView.overlays.remove(it) }
        dangerMarkers.clear()
        dangerZones.forEach { zone ->
            val m = Marker(mapView).apply {
                position = GeoPoint(zone.location.lat, zone.location.lng)
                title = zone.type.name.replace('_', ' ')
                snippet = zone.note.ifBlank { "Reported by a fellow cyclist" }
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon = circleMarker(context, MARKER_DANGER_ARGB)
            }
            mapView.overlays.add(m)
            dangerMarkers.add(m)
        }
        mapView.invalidate()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

private fun cyclOsmTileSource(): XYTileSource = XYTileSource(
    "CyclOSM",
    0, 20, 256, ".png",
    arrayOf(
        "https://a.tile-cyclosm.openstreetmap.fr/cyclosm/",
        "https://b.tile-cyclosm.openstreetmap.fr/cyclosm/",
        "https://c.tile-cyclosm.openstreetmap.fr/cyclosm/",
    ),
    "© OpenStreetMap contributors · CyclOSM",
    TileSourcePolicy(
        2,
        TileSourcePolicy.FLAG_NO_BULK or
            TileSourcePolicy.FLAG_NO_PREVENTIVE or
            TileSourcePolicy.FLAG_USER_AGENT_MEANINGFUL or
            TileSourcePolicy.FLAG_USER_AGENT_NORMALIZED,
    ),
)

/** Flat-coloured circle marker drawn at runtime — no drawable XML needed. */
private fun circleMarker(
    context: Context,
    @androidx.annotation.ColorInt color: Int,
    sizeDp: Int = 22,
): Drawable {
    val px = (sizeDp * context.resources.displayMetrics.density).toInt()
    val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }
    val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = AndroidColor.WHITE
        style = Paint.Style.STROKE
        strokeWidth = px / 8f
    }
    val r = px / 2f
    canvas.drawCircle(r, r, r - ring.strokeWidth / 2, fill)
    canvas.drawCircle(r, r, r - ring.strokeWidth / 2, ring)
    return BitmapDrawable(context.resources, bmp)
}

@Composable
private fun StatCell(label: String, value: String) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun DangerZoneDialog(
    onDismiss: () -> Unit,
    onConfirm: (DangerType, String) -> Unit,
) {
    var note by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(DangerType.POTHOLE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pin a danger zone") },
        text = {
            Column {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DangerType.entries.forEach { type ->
                        FilterChip(
                            selected = selected == type,
                            onClick = { selected = type },
                            label = {
                                Text(
                                    type.name
                                        .replace('_', ' ')
                                        .lowercase()
                                        .replaceFirstChar { it.titlecase() },
                                )
                            },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selected, note) }) { Text("Report") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
